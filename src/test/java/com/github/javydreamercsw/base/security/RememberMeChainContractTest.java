/*
* Copyright (C) 2026 Software Consulting Dreams LLC
*
* This program is free software: you can redistribute it and/or modify
* it under the terms of the GNU General Public License as published by
* the Free Software Foundation, either version 3 of the License, or
* (at your option) any later version.
*
* This program is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
* GNU General Public License for more details.
*
* You should have received a copy of the GNU General Public License
* along with this program.  If not, see <www.gnu.org>.
*/
package com.github.javydreamercsw.base.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.config.Customizer.withDefaults;

import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.StaticApplicationContext;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractAuthenticationFilterConfigurer;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * Behavioral pin of the production remember-me wiring (beads ATW-vqt6): the chain must issue a
 * {@code remember-me} cookie when the login POST carries {@code remember-me=on}, must NOT issue one
 * when the parameter is absent, and the issued cookie must authenticate later requests without
 * credentials.
 *
 * <p>Like {@link SecurityConfigRuleOrderingTest}, this test builds a bare {@link HttpSecurity} —
 * the {@code test} profile swaps in a permit-all chain, so the production {@code
 * vaadinSecurityFilterChain} bean is untestable in-process. The remember-me settings mirror {@code
 * SecurityConfig.vaadinSecurityFilterChain}: same property defaults and formLogin/rememberMe
 * ordering, with a {@code UserDetailsService} whose {@code getPassword()} returns the stored
 * encoded password (as the production {@code CustomUserDetailsService} does), pinning that the
 * cookie signature is stable across login and auto-login under encoded passwords.
 */
class RememberMeChainContractTest {

  private static final String REMEMBER_ME_KEY = "test-remember-me-key";
  private static final int SEVEN_DAYS_SECONDS = 604800;

  private SecurityFilterChain chain;

  @BeforeEach
  void buildChain() throws Exception {
    chain = buildRememberMeChain();
  }

  /**
   * Bare-HttpSecurity construction shared with {@link SecurityConfigRuleOrderingTest}: the registry
   * resolves its path matchers through the ApplicationContext (from HttpSecurity's shared objects),
   * so a {@link StaticApplicationContext} — bean-free, everything falls back to defaults — is all
   * the construction needs. The shared {@link AuthenticationManagerBuilder} is pre-loaded with the
   * {@code UserDetailsService} so form login and remember-me auto-login share one working {@code
   * DaoAuthenticationProvider}.
   */
  private static SecurityFilterChain buildRememberMeChain() throws Exception {
    ObjectPostProcessor<Object> identity =
        new ObjectPostProcessor<>() {
          @Override
          public <T> T postProcess(T object) {
            return object;
          }
        };
    StaticApplicationContext context = new StaticApplicationContext();
    context.refresh();
    HashMap<Class<?>, Object> sharedObjects = new HashMap<>();
    sharedObjects.put(ApplicationContext.class, context);
    // Mirrors HttpSecurityConfiguration.createSharedObjects: formLogin (and the other
    // authentication configurers) resolve their request matchers through this shared builder —
    // without it a bare HttpSecurity NPEs when the form login filter registers its URL.
    sharedObjects.put(
        PathPatternRequestMatcher.Builder.class, PathPatternRequestMatcher.withDefaults());

    // Encoded-password user ({noop} prefix keeps it verifiable) — mirrors production, where
    // CustomUserDetails.getPassword() returns the BCrypt hash. TokenBasedRememberMeServices
    // signs with this stored value on login and re-signs with the same stored value on
    // auto-login, so the signature must be stable across both.
    UserDetailsService userDetailsService =
        new InMemoryUserDetailsManager(
            User.withUsername("booker").password("{noop}booker123").roles("BOOKER").build());

    AuthenticationManagerBuilder authBuilder = new AuthenticationManagerBuilder(identity);
    authBuilder.userDetailsService(userDetailsService);
    sharedObjects.put(AuthenticationManagerBuilder.class, authBuilder);

    HttpSecurity http = new HttpSecurity(identity, authBuilder, sharedObjects);
    // CSRF stays ENABLED as in production; the /login processing URL is exempted so the
    // harness can drive plain login POSTs without token plumbing. A blanket disable() is
    // flagged by code scanning (java/spring-disabled-csrf-protection) — the scoped
    // ignoringRequestMatchers keeps protection on for every other request, matching the
    // production chain's own exemption style (SecurityConfig#vaadinSecurityFilterChain).
    http.csrf(
        csrf -> csrf.ignoringRequestMatchers(request -> "/login".equals(request.getServletPath())));
    http.anonymous(withDefaults());
    http.exceptionHandling(withDefaults());
    http.formLogin(AbstractAuthenticationFilterConfigurer::permitAll);
    // Explicit UDS mirrors production SecurityConfig, where the rememberMe configurer receives
    // the bean directly — a bare (context-free) builder has no global bean-manager init to
    // discover one from shared objects. (Production chains built through EnableWebSecurity get
    // anonymous + exception-handling defaults for free; a bare HttpSecurity must opt in.)
    http.rememberMe(
        rememberMe ->
            rememberMe
                .key(REMEMBER_ME_KEY)
                .tokenValiditySeconds(SEVEN_DAYS_SECONDS)
                .userDetailsService(userDetailsService));
    // The production chain delegates route access to Vaadin's configurer; here a plain
    // authenticated() rule turns the chain into an observable auto-login oracle: a request
    // carrying a valid remember-me cookie reaches the terminal filter, one without it is
    // redirected to the login page by formLogin's entry point.
    http.authorizeHttpRequests(auth -> auth.anyRequest().authenticated());
    return http.build();
  }

  /** Drives a login POST through the chain and returns the response (cookies inspectable). */
  private MockHttpServletResponse postLogin(String rememberMeParam) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/login");
    request.setServletPath("/login");
    request.setParameter("username", "booker");
    request.setParameter("password", "booker123");
    if (rememberMeParam != null) {
      request.setParameter("remember-me", rememberMeParam);
    }
    MockHttpServletResponse response = new MockHttpServletResponse();
    SecurityContextHolder.clearContext();
    try {
      new FilterChainProxy(chain).doFilter(request, response, new MockFilterChain());
    } finally {
      SecurityContextHolder.clearContext();
    }
    return response;
  }

  @Test
  @DisplayName("Login POST with remember-me=on issues a remember-me cookie valid for 7 days")
  void loginWithRememberMeIssuesCookie() throws Exception {
    MockHttpServletResponse response = postLogin("on");

    assertThat(response.getCookie("remember-me"))
        .as("the remember-me cookie must be set when the parameter arrives")
        .isNotNull();
    assertThat(response.getCookie("remember-me").getMaxAge())
        .as("validity must come from the configured tokenValiditySeconds")
        .isEqualTo(SEVEN_DAYS_SECONDS);
  }

  @Test
  @DisplayName("Login POST without the remember-me parameter issues no remember-me cookie")
  void loginWithoutRememberMeIssuesNoCookie() throws Exception {
    MockHttpServletResponse response = postLogin(null);

    assertThat(response.getCookie("remember-me"))
        .as("no remember-me cookie without the parameter (session-only login)")
        .isNull();
  }

  @Test
  @DisplayName("Issued cookie authenticates a later request without credentials")
  void cookieAuthenticatesLaterRequest() throws Exception {
    MockHttpServletResponse loginResponse = postLogin("on");
    Cookie cookie = loginResponse.getCookie("remember-me");
    assertThat(cookie).isNotNull();

    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/");
    request.setServletPath("/");
    request.setCookies(cookie);
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain terminal = new MockFilterChain();
    SecurityContextHolder.clearContext();
    try {
      new FilterChainProxy(chain).doFilter(request, response, terminal);
    } finally {
      SecurityContextHolder.clearContext();
    }

    assertThat(terminal.getRequest())
        .as(
            "auto-login via the remember-me cookie must let an unauthenticated GET through"
                + " the security chain")
        .isNotNull();
    assertThat(response.getRedirectedUrl())
        .as("no redirect to the login page — the user is authenticated")
        .isNull();
  }

  @Test
  @DisplayName("A request without the cookie is not auto-authenticated")
  void noCookieMeansNoAutoLogin() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/");
    request.setServletPath("/");
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain terminal = new MockFilterChain();
    SecurityContextHolder.clearContext();
    try {
      new FilterChainProxy(chain).doFilter(request, response, terminal);
    } finally {
      SecurityContextHolder.clearContext();
    }

    assertThat(terminal.getRequest())
        .as("unauthenticated request must be stopped by the security chain")
        .isNull();
    assertThat(response.getRedirectedUrl())
        .as("formLogin's entry point redirects to the login page")
        .isNotNull();
  }
}
