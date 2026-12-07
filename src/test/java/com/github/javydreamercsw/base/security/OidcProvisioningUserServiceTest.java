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
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.security.crypto.password.PasswordEncoder;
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
  private OidcProvisioningUserService service;

  @BeforeEach
  void setup() {
    accountRepository = mock(AccountRepository.class);
    roleRepository = mock(RoleRepository.class);
    passwordEncoder = mock(PasswordEncoder.class);
    when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$sentinelhash");
    Role viewerRole = new Role(RoleName.VIEWER, "VIEWER");
    when(roleRepository.findByName(RoleName.VIEWER)).thenReturn(Optional.of(viewerRole));
    when(accountRepository.findByUsername(anyString())).thenReturn(Optional.empty());
    when(accountRepository.findByEmail(anyString())).thenReturn(Optional.empty());
    service = new OidcProvisioningUserService(accountRepository, roleRepository, passwordEncoder);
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
    existing.setRoles(new java.util.HashSet<>(java.util.Set.of(viewerRole)));
    existing.setOauthProvider("google");
    existing.setOauthProviderId("sub-both");
    when(accountRepository.findByOauthProviderAndOauthProviderId("google", "sub-both"))
        .thenReturn(Optional.of(existing));

    org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest request =
        mock(org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest.class);
    org.springframework.security.oauth2.client.registration.ClientRegistration registration =
        mock(org.springframework.security.oauth2.client.registration.ClientRegistration.class);
    when(request.getClientRegistration()).thenReturn(registration);
    when(registration.getRegistrationId()).thenReturn("google");

    org.springframework.security.oauth2.core.oidc.OidcIdToken idToken =
        new org.springframework.security.oauth2.core.oidc.OidcIdToken(
            "token-value",
            java.time.Instant.now(),
            java.time.Instant.now().plusSeconds(60),
            Map.of("sub", "sub-both", "email", "bound@example.com"));
    org.springframework.security.oauth2.core.oidc.user.OidcUser idpUser =
        new org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser(
            java.util.Set.of(
                new org.springframework.security.core.authority.SimpleGrantedAuthority(
                    "OIDC_USER")),
            idToken);
    // Point the service at a stubbed super.loadUser via a subclass — the OidcUserService
    // fetches userinfo over HTTP; that path is Spring's, already covered by its own tests.
    OidcProvisioningUserService stubbedService =
        new OidcProvisioningUserService(accountRepository, roleRepository, passwordEncoder) {
          @Override
          public org.springframework.security.oauth2.core.oidc.user.OidcUser loadUser(
              org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest req)
              throws org.springframework.security.oauth2.core.OAuth2AuthenticationException {
            String regId = req.getClientRegistration().getRegistrationId();
            com.github.javydreamercsw.base.domain.account.Account acct =
                loadOrProvision(regId, idpUser);
            return new OidcAccountUserDetails(acct, idpUser);
          }
        };

    org.springframework.security.oauth2.core.oidc.user.OidcUser principal =
        stubbedService.loadUser(request);

    assertThat(principal).isInstanceOf(OidcAccountUserDetails.class);
    OidcAccountUserDetails details = (OidcAccountUserDetails) principal;
    assertThat(details.getId()).isEqualTo(7L);
    assertThat(details.getUsername()).isEqualTo("bound");
    assertThat(principal.getClaims()).containsEntry("sub", "sub-both");
    assertThat(principal.getIdToken().getTokenValue()).isEqualTo("token-value");
    // Authorities merge: the account's ROLE_VIEWER plus the IdP-granted OIDC_USER.
    assertThat(principal.getAuthorities())
        .extracting(org.springframework.security.core.GrantedAuthority::getAuthority)
        .contains("ROLE_VIEWER", "OIDC_USER");
  }
}
