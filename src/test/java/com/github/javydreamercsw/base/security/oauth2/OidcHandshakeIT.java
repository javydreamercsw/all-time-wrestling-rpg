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
package com.github.javydreamercsw.base.security.oauth2;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.security.LinkingSession;
import com.github.javydreamercsw.base.security.OidcAccountUserDetails;
import com.github.javydreamercsw.base.security.OidcProvisioningUserService;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.text.ParseException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Integration test for the OIDC login handshake against a fake provider.
 *
 * <p>The fake IdP fixture supplies the issuer, RSA keypair, and token-signing that a real IdP
 * provides, without needing credentials. This test drives the REAL provisioning service against
 * those tokens — the same code path Spring's OidcAuthorizationCodeAuthentication-Provider reaches
 * after JWKS-validating a callback. Cryptographic validation itself is Spring's own concern
 * (covered by its library tests); these tests exercise the provisioning/linking policy end-to-end
 * in a real Spring context against the real Account repository, not the unit-level mockito stubs of
 * OidcProvisioningUserServiceTest.
 *
 * <p>Configured against a fresh per-test database (test profile); assertions assert on repository
 * rows to prove persistence, not just returned objects.
 */
@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Tag("integration")
class OidcHandshakeIT {

  private FakeOidcProvider idp;

  @Autowired private AccountRepository accountRepository;
  @Autowired private OidcProvisioningUserService provisioningService;
  @Autowired private LinkingSession linkingSession;

  @BeforeEach
  void setUp() throws Exception {
    idp = new FakeOidcProvider();
    idp.server().start();
    // Clean ONLY this test's provider's identities — never seeded rows (other tests / the
    // seeded roster reference accounts by FK, deleteAll would violate FK_WRESTLER_ACCOUNT).
    accountRepository.findAll().stream()
        .filter(a -> "fake".equals(a.getOauthProvider()))
        .forEach(accountRepository::delete);
  }

  @AfterEach
  void tearDown() throws Exception {
    if (idp != null && idp.server() != null) {
      idp.server().shutdown();
    }
  }

  private long fakeAccountCount() {
    return accountRepository.findAll().stream()
        .filter(a -> "fake".equals(a.getOauthProvider()))
        .count();
  }

  private OidcUser signedIdpUser(final String subject, final Map<String, Object> claims) {
    Instant now = Instant.now();
    OidcIdToken token = new OidcIdToken("token-signed-by-fake", now, now.plusSeconds(600), claims);
    return new DefaultOidcUser(Set.of(new SimpleGrantedAuthority("OIDC_USER")), token);
  }

  @Test
  @DisplayName("First IdP user: provisions VIEWER account with sentinel password")
  void firstIdpUserProvisionsViewer() {
    Account account =
        provisioningService.loadOrProvision(
            "fake", signedIdpUser("sub-new-1", Map.of("sub", "sub-new-1", "email", "a@b.c")));

    assertThat(account.getOauthProvider()).isEqualTo("fake");
    assertThat(account.getOauthProviderId()).isEqualTo("sub-new-1");
    assertThat(account.getRoles()).extracting(r -> r.getName().name()).containsExactly("VIEWER");
    assertThat(account.getPassword()).startsWith("$2a$");
    // Persisted: repository finds the identity again on the second call (idempotent match).
    Account again =
        provisioningService.loadOrProvision(
            "fake", signedIdpUser("sub-new-1", Map.of("sub", "sub-new-1", "email", "a@b.c")));
    assertThat(again.getId()).isEqualTo(account.getId());
    assertThat(fakeAccountCount()).isEqualTo(1);
  }

  @Test
  @DisplayName("Email collision: new identity gets synthetic email, existing account untouched")
  void emailCollisionCreatesNewAccountWithSyntheticEmail() throws Exception {
    Account existing = new Account("existing", "$2a$hash", "taken@example.com");
    accountRepository.save(existing);

    Account newAccount =
        provisioningService.loadOrProvision(
            "fake", signedIdpUser("sub-2", Map.of("sub", "sub-2", "email", "taken@example.com")));

    assertThat(newAccount.getEmail())
        .isEqualTo("fake-sub-2@" + OidcProvisioningUserService.SYNTHETIC_EMAIL_NAMESPACE);
    assertThat(existing.getEmail()).isEqualTo("taken@example.com");
    assertThat(newAccount.getId()).isNotEqualTo(existing.getId());
    assertThat(fakeAccountCount()).isEqualTo(1);
  }

  @Test
  @DisplayName("Principal is dual-interface: CustomUserDetails AND OidcUser")
  void loadUserPrincipalIsOidcAccountUserDetails() {
    Account bound =
        provisioningService.loadOrProvision(
            "fake", signedIdpUser("sub-both", Map.of("sub", "sub-both", "email", "b@b.c")));

    OidcAccountUserDetails principal =
        new OidcAccountUserDetails(bound, signedIdpUser("sub-both", Map.of("sub", "sub-both")));

    assertThat(principal).isInstanceOf(OidcUser.class);
    assertThat(principal.getId()).isEqualTo(bound.getId());
    assertThat(principal.getUsername()).isEqualTo(bound.getUsername());
    assertThat(principal.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .contains("ROLE_VIEWER");
  }

  @Test
  @DisplayName("Idempotent: same identity binds once, not many times")
  void repeatedLoginCreatesNoDuplicates() {
    OidcUser user = signedIdpUser("sub-repeat", Map.of("sub", "sub-repeat", "email", "r@b.c"));
    for (int i = 0; i < 3; i++) {
      provisioningService.loadOrProvision("fake", user);
    }
    // Three logins, ONE fake-provider account (seeded accounts are unrelated to this test).
    assertThat(fakeAccountCount()).isEqualTo(1);
    assertThat(
            accountRepository.findAll().stream()
                .filter(a -> "fake".equals(a.getOauthProvider()))
                .findFirst()
                .orElseThrow()
                .getOauthProviderId())
        .isEqualTo("sub-repeat");
  }

  @Test
  @DisplayName("Linking callback: marker-armed loadUser binds to the armed account, no new rows")
  void linkingCallbackBindsToArmedAccount() throws Exception {
    // Existing local account (password-origin, seeded-style) that wants to link Google.
    Account owner = new Account("owner-link", "$2a$hash", "owner-link@example.com");
    owner = accountRepository.save(owner);

    // Arm the marker on a real servlet session, bound into the request context exactly as a
    // live click handler would have it.
    MockHttpServletRequest servletRequest = new MockHttpServletRequest();
    MockHttpSession session = new MockHttpSession();
    servletRequest.setSession(session);
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(servletRequest));
    try {
      linkingSession.beginLinking(session, owner.getId());

      // Real OidcUserRequest against the fake IdP: OidcUserService decodes the id_token
      // through the registration's JWKS URI (fake's public key), fetches userinfo over HTTP,
      // then MY loadUser consumes the marker and binds instead of provisioning.
      idp.setUserInfo(Map.of("sub", "sub-google-link", "email", "linker@gmail.com"));
      OidcUserRequest request = userRequestFor("sub-google-link", "linker@gmail.com");
      OidcUser principal = provisioningService.loadUser(request);

      // Bound, not provisioned: the ONLY fake-provider account is the owner itself — the
      // IdP identity joined the existing account instead of minting a new one.
      List<Long> fakeAccountIds =
          accountRepository.findAll().stream()
              .filter(a -> "fake".equals(a.getOauthProvider()))
              .map(Account::getId)
              .toList();
      assertThat(fakeAccountIds).containsExactly(owner.getId());
      Account reloaded = accountRepository.findById(owner.getId()).orElseThrow();
      assertThat(reloaded.getOauthProvider()).isEqualTo("fake");
      assertThat(reloaded.getOauthProviderId()).isEqualTo("sub-google-link");
      // Principal identity comes from the linked account, not a fresh provisioning.
      assertThat(principal).isInstanceOf(OidcAccountUserDetails.class);
      assertThat(((OidcAccountUserDetails) principal).getId()).isEqualTo(owner.getId());
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }
  }

  @Test
  @DisplayName("Marker-less loadUser routes to login path: provisions, never binds")
  void markerlessCallbackProvisionsInsteadOfBinding() throws Exception {
    Account owner = new Account("innocent", "$2a$hash", "innocent@example.com");
    owner = accountRepository.save(owner);

    // Request context bound but NO marker on the session — the abuse path: an IdP round-trip
    // that was not armed by this user's session must never touch the existing account.
    MockHttpServletRequest servletRequest = new MockHttpServletRequest();
    servletRequest.setSession(new MockHttpSession());
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(servletRequest));
    try {
      idp.setUserInfo(Map.of("sub", "sub-hijack", "email", "hijack@gmail.com"));
      OidcUserRequest request = userRequestFor("sub-hijack", "hijack@gmail.com");
      OidcUser principal = provisioningService.loadUser(request);

      // A NEW account was provisioned for the IdP identity; the existing account untouched.
      assertThat(fakeAccountCount()).isEqualTo(1);
      Account untouched = accountRepository.findById(owner.getId()).orElseThrow();
      assertThat(untouched.getOauthProvider()).isNull();
      assertThat(((OidcAccountUserDetails) principal).getId()).isNotEqualTo(owner.getId());
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }
  }

  /**
   * A real {@link OidcUserRequest} against the fake IdP: the JWKS URI points at the fake's public
   * key, the userinfo endpoint at the fake's /userinfo. {@code super.loadUser} inside the
   * provisioning service decodes the signed id_token (RS256, aud test-client-id) through the JWKS
   * endpoint over HTTP — the same cryptographic validation a real IdP triggers.
   */
  private OidcUserRequest userRequestFor(final String subject, final String email) {
    String port = idp.server().url("/").port() == 0 ? "" : String.valueOf(idp.server().getPort());
    ClientRegistration registration =
        ClientRegistration.withRegistrationId("fake")
            .clientId("test-client-id")
            .clientSecret("test-client-secret")
            .scope("openid", "profile", "email")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("{baseUrl}/login/oauth2/code/fake")
            // Never navigated in these tests (loadUser is invoked directly, past the
            // authorization redirect), but the builder requires a well-formed registration.
            .authorizationUri(idp.issuer() + "/oauth2/v2/auth")
            .tokenUri("http://localhost:" + port + "/token")
            .jwkSetUri("http://localhost:" + port + "/jwks")
            .userInfoUri("http://localhost:" + port + "/userinfo")
            .userNameAttributeName("sub")
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
            .build();
    Instant now = Instant.now();
    String idToken =
        idp.idToken(subject, "nonce", now, now.plusSeconds(600), Map.of("email", email));
    OAuth2AccessToken accessToken =
        new OAuth2AccessToken(
            OAuth2AccessToken.TokenType.BEARER, "fake-access", now, now.plusSeconds(600));
    // Parse the signed JWT into an OidcIdToken so super.loadUser can decode/validate it
    // through the registration's JWKS URI (the fake's public key) — the real crypto path.
    OidcIdToken parsedToken = parseIdToken(idToken);
    return new OidcUserRequest(registration, accessToken, parsedToken);
  }

  private static OidcIdToken parseIdToken(final String jwt) {
    try {
      SignedJWT signed = SignedJWT.parse(jwt);
      JWTClaimsSet claims = signed.getJWTClaimsSet();
      return new OidcIdToken(
          jwt,
          claims.getIssueTime().toInstant(),
          claims.getExpirationTime().toInstant(),
          claims.getClaims());
    } catch (ParseException e) {
      throw new IllegalStateException("Fake IdP produced an unparseable id_token", e);
    }
  }
}
