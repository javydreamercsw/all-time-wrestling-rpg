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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.domain.account.Role;
import com.github.javydreamercsw.base.domain.account.RoleName;
import com.github.javydreamercsw.base.domain.account.RoleRepository;
import com.github.javydreamercsw.base.service.account.AccountLinkingService;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

/**
 * Pins the provisioning policy: identity = (provider, subject) ONLY; VIEWER on auto-provision;
 * sentinel password; email as contact address with synthetic fallback; username collision
 * suffixing.
 */
class OidcProvisioningUserServiceTest {

  private AccountRepository accountRepository;
  private RoleRepository roleRepository;
  private PasswordEncoder passwordEncoder;
  private LinkingSession linkingSession;
  private AccountLinkingService linkingService;
  private OidcProvisioningUserService service;

  @BeforeEach
  void setup() {
    accountRepository = mock(AccountRepository.class);
    roleRepository = mock(RoleRepository.class);
    passwordEncoder = mock(PasswordEncoder.class);
    linkingSession = mock(LinkingSession.class);
    linkingService = mock(AccountLinkingService.class);
    when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$sentinelhash");
    Role viewerRole = new Role(RoleName.VIEWER, "VIEWER");
    when(roleRepository.findByName(RoleName.VIEWER)).thenReturn(Optional.of(viewerRole));
    when(accountRepository.findByUsername(anyString())).thenReturn(Optional.empty());
    when(accountRepository.findByEmail(anyString())).thenReturn(Optional.empty());
    service =
        new OidcProvisioningUserService(
            accountRepository, roleRepository, passwordEncoder, linkingSession, linkingService);
  }

  private OAuth2User idpUser(Map<String, Object> claims) {
    return new DefaultOAuth2User(
        Set.of(), claims, claims.containsKey("sub") ? "sub" : "preferred_username");
  }

  @Test
  @DisplayName("Existing (provider, subject) binding matches — no new account")
  void existingBindingMatches() {
    Account existing = new Account("known", "$2a$hash", "known@example.com");
    existing.setOauthProvider("google");
    existing.setOauthProviderId("sub-42");
    when(accountRepository.findByOauthProviderAndOauthProviderId("google", "sub-42"))
        .thenReturn(Optional.of(existing));

    Account result =
        service.loadOrProvision("google", idpUser(Map.of("sub", "sub-42", "email", "x@y.z")));

    assertThat(result).isSameAs(existing);
    verify(accountRepository).findByOauthProviderAndOauthProviderId("google", "sub-42");
  }

  @Test
  @DisplayName("First sight auto-provisions VIEWER with sentinel password")
  void firstSightProvisionsViewerWithSentinelPassword() {
    Account saved = new Account();
    when(accountRepository.save(ArgumentMatchers.<Account>any()))
        .thenAnswer(inv -> inv.getArgument(0));

    Account result =
        service.loadOrProvision(
            "google", idpUser(Map.of("sub", "new-sub", "email", "new@example.com")));

    assertThat(result.getOauthProvider()).isEqualTo("google");
    assertThat(result.getOauthProviderId()).isEqualTo("new-sub");
    assertThat(result.getRoles())
        .extracting(role -> role.getName())
        .containsExactly(RoleName.VIEWER);
    assertThat(result.getPassword()).isEqualTo("$2a$10$sentinelhash");
    assertThat(result.getEmail()).isEqualTo("new@example.com");
  }

  @Test
  @DisplayName("Missing email claim stores synthetic non-routable contact email")
  void missingEmailGetsSyntheticContactEmail() {
    when(accountRepository.save(ArgumentMatchers.<Account>any()))
        .thenAnswer(inv -> inv.getArgument(0));

    Account result = service.loadOrProvision("google", idpUser(Map.of("sub", "sub-no-email")));

    assertThat(result.getEmail())
        .isEqualTo("google-sub-no-email@" + OidcProvisioningUserService.SYNTHETIC_EMAIL_NAMESPACE);
  }

  @Test
  @DisplayName("Colliding email claim never overwrites the existing account's email")
  void collidingEmailGetsSyntheticContactEmail() {
    when(accountRepository.findByEmail("taken@example.com")).thenReturn(Optional.of(new Account()));
    when(accountRepository.save(ArgumentMatchers.<Account>any()))
        .thenAnswer(inv -> inv.getArgument(0));

    Account result =
        service.loadOrProvision(
            "google", idpUser(Map.of("sub", "sub-collide", "email", "taken@example.com")));

    assertThat(result.getEmail())
        .isEqualTo("google-sub-collide@" + OidcProvisioningUserService.SYNTHETIC_EMAIL_NAMESPACE);
  }

  @Test
  @DisplayName("Username collision appends a numeric suffix, counting up until free")
  void usernameCollisionGetsSuffix() {
    // "stan" and "stan1" both exist — the loop must reach "stan2".
    when(accountRepository.findByUsername("stan")).thenReturn(Optional.of(new Account()));
    when(accountRepository.findByUsername("stan1")).thenReturn(Optional.of(new Account()));
    when(accountRepository.save(ArgumentMatchers.<Account>any()))
        .thenAnswer(inv -> inv.getArgument(0));

    Account result =
        service.loadOrProvision(
            "google", idpUser(Map.of("sub", "sub-u", "preferred_username", "stan")));

    assertThat(result.getUsername()).isEqualTo("stan2");
  }

  @Test
  @DisplayName("loadUser yields a principal that is both CustomUserDetails and OidcUser")
  void loadUserPrincipalIsBothModels() throws Exception {
    // Regression: the first re-wrap passed "accountId:N" as DefaultOidcUser's
    // userNameAttributeName — a claim NAME — so Spring's null-assert on the claim blew up
    // post-consent ("Attribute value for 'accountId:5' cannot be null"). The fixed
    // principal is an OidcAccountUserDetails: SecurityUtils resolves it as
    // CustomUserDetails (account id/username work) while Spring's OAuth2 machinery keeps
    // its OidcUser contract with the IdP-validated token untouched.
    Account existing = new Account("bound", "$2a$hash", "bound@example.com");
    existing.setId(7L);
    Role viewerRole = new Role(RoleName.VIEWER, "VIEWER");
    existing.setRoles(new HashSet<>(Set.of(viewerRole)));
    existing.setOauthProvider("google");
    existing.setOauthProviderId("sub-both");
    when(accountRepository.findByOauthProviderAndOauthProviderId("google", "sub-both"))
        .thenReturn(Optional.of(existing));

    OidcIdToken idToken =
        new OidcIdToken(
            "token-value",
            Instant.now(),
            Instant.now().plusSeconds(60),
            Map.of("sub", "sub-both", "email", "bound@example.com"));
    HttpServer userInfoServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    userInfoServer.createContext(
        "/userinfo",
        exchange -> {
          byte[] body =
              "{\"sub\":\"sub-both\",\"email\":\"bound@example.com\"}"
                  .getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().set("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, body.length);
          exchange.getResponseBody().write(body);
          exchange.close();
        });
    userInfoServer.start();
    try {
      ClientRegistration registration =
          ClientRegistration.withRegistrationId("google")
              .clientId("client-id")
              .clientSecret("client-secret")
              .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
              .redirectUri("http://localhost/login/oauth2/code/google")
              .scope("openid", "profile", "email")
              .authorizationUri("http://localhost/oauth/authorize")
              .tokenUri("http://localhost/oauth/token")
              .userInfoUri(
                  "http://127.0.0.1:" + userInfoServer.getAddress().getPort() + "/userinfo")
              .userNameAttributeName("sub")
              .clientName("Google")
              .build();
      OAuth2AccessToken accessToken =
          new OAuth2AccessToken(
              OAuth2AccessToken.TokenType.BEARER,
              "access-token",
              Instant.now(),
              Instant.now().plusSeconds(60));
      OidcUserRequest request = new OidcUserRequest(registration, accessToken, idToken);

      // Only Spring's HTTP transport is bounded to loopback; production loadUser performs the
      // actual provisioning and dual-interface re-wrap under test.
      OidcUser principal = service.loadUser(request);

      assertThat(principal).isInstanceOf(OidcAccountUserDetails.class);
      OidcAccountUserDetails details = (OidcAccountUserDetails) principal;
      assertThat(details.getId()).isEqualTo(7L);
      assertThat(details.getUsername()).isEqualTo("bound");
      assertThat(principal.getClaims()).containsEntry("sub", "sub-both");
      assertThat(principal.getIdToken().getTokenValue()).isEqualTo("token-value");
      // Authorities merge: the account's ROLE_VIEWER plus the IdP-granted OIDC_USER.
      assertThat(principal.getAuthorities())
          .extracting(GrantedAuthority::getAuthority)
          .contains("ROLE_VIEWER", "OIDC_USER");
    } finally {
      userInfoServer.stop(0);
    }
  }
}
