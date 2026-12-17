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
package com.github.javydreamercsw.base.service.account;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.security.OidcProvisioningUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Binds and unbinds external IdP identities to existing accounts (design §2.3).
 *
 * <p>The binding itself only ever executes INSIDE a freshly-completed OAuth2 round-trip: the
 * callback handler calls {@link #bindIdentity} after Spring Security validated the IdP response and
 * the session carries a linking marker set at link-initiation. That structure is the
 * re-authentication — an attacker with a hijacked IdP session cannot bind without completing a
 * fresh consent for the OWNING provider on this app's redirect URI, and a marker-less callback
 * routes to normal login (never to a bind).
 *
 * <p>Unlinking refuses to leave an account with zero login methods (sentinel-password-only accounts
 * must keep at least one bound provider).
 */
@Service
@Slf4j
public class AccountLinkingService {

  private final AccountRepository accountRepository;

  public AccountLinkingService(final AccountRepository accountRepository) {
    this.accountRepository = accountRepository;
  }

  /**
   * Bind an IdP identity to an account during a linking-mode callback.
   *
   * @param account the authenticated account the identity binds to
   * @param provider the client registration id (e.g. "google")
   * @param providerId the IdP-validated subject
   * @param contactEmail the email claim the identity presented (already collision-resolved by the
   *     provisioning layer's policy when the account had none)
   * @throws LinkConflictException if the identity is already bound to a DIFFERENT account — never
   *     silently rebind or merge
   */
  @Transactional
  public Account bindIdentity(
      final Account account,
      final String provider,
      final String providerId,
      final String contactEmail) {
    accountRepository
        .findByOauthProviderAndOauthProviderId(provider, providerId)
        .ifPresent(existing -> {
          if (!existing.getId().equals(account.getId())) {
            throw new LinkConflictException(
                "This " + provider + " account is already linked to a different account.");
          }
        });

    boolean accountHadNoIdentity = account.getOauthProvider() == null;
    account.setOauthProvider(provider);
    account.setOauthProviderId(providerId);
    // Sentinel-password accounts carry a synthetic contact email; upgrading to the IdP's
    // real (non-colliding) address gives the account a reachable contact point.
    if (contactEmail != null && !contactEmail.isBlank() && isSyntheticEmail(account.getEmail())) {
      account.setEmail(contactEmail);
    }
    Account saved = accountRepository.save(account);
    log.info(
        "[AUDIT] IdP identity linked: account={} provider={} (was-bound={})",
        saved.getUsername(),
        provider,
        !accountHadNoIdentity);
    return saved;
  }

  /**
   * Unbind an IdP identity from an account.
   *
   * @throws LastLoginMethodException always, for now — sentinel hashes are indistinguishable from
   *     user-chosen BCrypt hashes, so no IdP-bound account can prove a working local credential;
   *     unlinking waits for the set-password flow's credential-origin marker
   */
  @Transactional
  public Account unbindIdentity(final Account account) {
    if (account.getOauthProvider() == null) {
      return account;
    }
    // Until the set-password flow introduces a credential-origin marker, sentinel hashes
    // (random UUIDs at provision time) are indistinguishable from real BCrypt hashes, so
    // NO IdP-bound account can prove a working local credential. Unlinking therefore
    // always refuses for now — never leaving an account with zero login methods. The
    // set-password slice relaxes this guard for accounts with user-chosen passwords.
    throw new LastLoginMethodException(
        "This account has no password set; set a password (or link another sign-in method)"
            + " before unlinking this one.");
  }

  private boolean isSyntheticEmail(final String email) {
    return email != null
        && email.endsWith("@" + OidcProvisioningUserService.SYNTHETIC_EMAIL_NAMESPACE);
  }

  /** The IdP identity is already bound to a different account. */
  public static class LinkConflictException extends RuntimeException {
    public LinkConflictException(final String message) {
      super(message);
    }
  }

  /** Unbinding would leave the account with zero login methods. */
  public static class LastLoginMethodException extends RuntimeException {
    public LastLoginMethodException(final String message) {
      super(message);
    }
  }
}
