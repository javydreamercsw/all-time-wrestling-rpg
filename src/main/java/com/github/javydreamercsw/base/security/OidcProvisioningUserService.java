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

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.domain.account.Role;
import com.github.javydreamercsw.base.domain.account.RoleName;
import com.github.javydreamercsw.base.domain.account.RoleRepository;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads (or provisions) the local {@link Account} behind an OAuth2/OIDC login.
 *
 * <p>Policy (accepted design, decisions D1–D3):
 *
 * <ul>
 *   <li><b>Match</b> existing accounts by {@code (oauth_provider, oauth_provider_id)} ONLY — an IdP
 *       email never selects an account. Unverified-email account takeover is thereby structurally
 *       impossible on the login path.
 *   <li><b>Auto-provision</b> unseen identities as VIEWER (read-only; promotion is a manual admin
 *       step in AccountListView). Email verification status gates nothing here — provisioning by
 *       design does not use the email as an identity selector.
 *   <li><b>Password</b> column stays non-nullable: IdP-only accounts carry a random sentinel BCrypt
 *       hash that no plaintext can match. If a phase-2 linking flow later needs a real local
 *       credential, that flow (ATW-0sfw) is what grants it.
 *   <li><b>Email</b> is a contact address, not an identity: on absence or collision with an
 *       existing account's email, a synthetic {@code <provider>-<subject>@users.atw.local} is
 *       stored instead (non-routable by convention) — never overwriting or failing.
 *   <li><b>Username</b> derives from the IdP's preferred_username / email local-part with a numeric
 *       suffix loop on collision.
 * </ul>
 */
@Service
@Slf4j
public class OidcProvisioningUserService extends OidcUserService {

  /** Namespace for synthetic contact emails; non-routable by project convention. */
  static final String SYNTHETIC_EMAIL_NAMESPACE = "users.atw.local";

  private final AccountRepository accountRepository;
  private final RoleRepository roleRepository;
  private final PasswordEncoder passwordEncoder;

  public OidcProvisioningUserService(
      final AccountRepository accountRepository,
      final RoleRepository roleRepository,
      final PasswordEncoder passwordEncoder) {
    this.accountRepository = accountRepository;
    this.roleRepository = roleRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  @Transactional
  public OidcUser loadUser(final OidcUserRequest userRequest) throws OAuth2AuthenticationException {
    OidcUser idpUser = super.loadUser(userRequest);
    String registrationId = userRequest.getClientRegistration().getRegistrationId();
    Account account = loadOrProvision(registrationId, idpUser);
    // Re-wrap the library user: keep the IdP-validated idToken/userInfo (token handling
    // stays Spring's) and append the provisioned account's role to the IdP authorities.
    Set<GrantedAuthority> authorities = new HashSet<>(idpUser.getAuthorities());
    account
        .getRoles()
        .forEach(
            role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName().name())));
    return new DefaultOidcUser(
        authorities, idpUser.getIdToken(), idpUser.getUserInfo(), "accountId:" + account.getId());
  }

  /**
   * Match-or-provision core, shared by the OIDC and plain-OAuth2 paths.
   *
   * @param registrationId the client registration id (e.g. "google") — stored as the provider
   * @param idpUser the IdP-asserted principal
   * @return the local account bound to this IdP identity, created on first sight
   */
  @Transactional
  public Account loadOrProvision(final String registrationId, final OAuth2User idpUser) {
    String subject = idpUser.getName();
    return accountRepository
        .findByOauthProviderAndOauthProviderId(registrationId, subject)
        .orElseGet(() -> provisionAccount(registrationId, subject, idpUser));
  }

  private Account provisionAccount(
      final String registrationId, final String subject, final OAuth2User idpUser) {
    String emailClaim = idpUser.<String>getAttribute("email");
    String username = deriveUsername(idpUser, emailClaim);
    String contactEmail = deriveContactEmail(registrationId, subject, emailClaim);

    Account account =
        new Account(
            username,
            // Sentinel hash: no plaintext matches it; the account cannot be password-logged-in.
            passwordEncoder.encode(UUID.randomUUID().toString()),
            contactEmail);
    account.setOauthProvider(registrationId);
    account.setOauthProviderId(subject);

    Role viewerRole =
        roleRepository
            .findByName(RoleName.VIEWER)
            .orElseThrow(() -> new IllegalStateException("VIEWER role missing from database"));
    account.setRoles(new HashSet<>(Set.of(viewerRole)));
    Account saved = accountRepository.save(account);
    log.info(
        "[AUDIT] IdP-provisioned account: username={} provider={} role={}",
        username,
        registrationId,
        RoleName.VIEWER);
    return saved;
  }

  private String deriveUsername(final OAuth2User idpUser, final String emailClaim) {
    String base =
        firstNonBlank(
            idpUser.getAttribute("preferred_username"),
            emailClaim != null && emailClaim.contains("@")
                ? emailClaim.substring(0, emailClaim.indexOf('@'))
                : null,
            "idpuser");
    String candidate = base;
    int suffix = 0;
    while (accountRepository.findByUsername(candidate).isPresent()) {
      suffix++;
      candidate = base + suffix;
    }
    return candidate;
  }

  private String deriveContactEmail(
      final String registrationId, final String subject, final String emailClaim) {
    if (emailClaim != null && !emailClaim.isBlank()) {
      // Collision → synthetic, never overwrite or fail the login.
      if (accountRepository.findByEmail(emailClaim).isEmpty()) {
        return emailClaim;
      }
      log.info(
          "[AUDIT] IdP email claim collides with an existing account; storing synthetic"
              + " contact email instead: provider={} subject={}",
          registrationId,
          subject);
    }
    return registrationId + "-" + subject + "@" + SYNTHETIC_EMAIL_NAMESPACE;
  }

  private static String firstNonBlank(final String... candidates) {
    for (String candidate : candidates) {
      if (candidate != null && !candidate.isBlank()) {
        return candidate;
      }
    }
    return "idpuser";
  }
}
