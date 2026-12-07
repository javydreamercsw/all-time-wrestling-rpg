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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.service.account.AccountLinkingService.LastLoginMethodException;
import com.github.javydreamercsw.base.service.account.AccountLinkingService.LinkConflictException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pins the linking contract: bind rejects identities owned by another account (no silent
 * rebind/merge), unbind refuses while IdP-bound accounts cannot prove a local credential (sentinel
 * hashes are indistinguishable), and synthetic contact emails upgrade to the IdP's real address on
 * link.
 */
class AccountLinkingServiceTest {

  private AccountRepository accountRepository;
  private AccountLinkingService service;

  @BeforeEach
  void setup() {
    accountRepository = mock(AccountRepository.class);
    when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    service = new AccountLinkingService(accountRepository);
  }

  private Account account(final Long id, final String email) {
    Account a = new Account("user" + id, "$2a$hash", email);
    a.setId(id);
    return a;
  }

  @Test
  @DisplayName("Bind stores the identity on the linking account")
  void bindStoresIdentity() {
    Account linking = account(5L, "old@example.com");

    Account result = service.bindIdentity(linking, "google", "sub-77", "real@gmail.com");

    assertThat(result.getOauthProvider()).isEqualTo("google");
    assertThat(result.getOauthProviderId()).isEqualTo("sub-77");
  }

  @Test
  @DisplayName("Bind refuses an identity already bound to a DIFFERENT account")
  void bindRejectsIdentityOwnedByAnotherAccount() {
    when(accountRepository.findByOauthProviderAndOauthProviderId("google", "sub-taken"))
        .thenReturn(Optional.of(account(9L, "other@example.com")));

    assertThatThrownBy(() ->
            service.bindIdentity(account(5L, "mine@example.com"), "google", "sub-taken", null))
        .isInstanceOf(LinkConflictException.class)
        .hasMessageContaining("already linked to a different account");
  }

  @Test
  @DisplayName("Bind accepts re-binding the SAME account (idempotent re-link)")
  void bindAllowsSameAccountIdentity() {
    Account linking = account(5L, "mine@example.com");
    when(accountRepository.findByOauthProviderAndOauthProviderId("google", "sub-5"))
        .thenReturn(Optional.of(linking));

    Account result = service.bindIdentity(linking, "google", "sub-5", null);

    assertThat(result.getOauthProviderId()).isEqualTo("sub-5");
  }

  @Test
  @DisplayName("Bind upgrades a synthetic contact email to the IdP's real address")
  void bindUpgradesSyntheticEmail() {
    Account linking = account(5L, "google-sub-77@" + "users.atw.local");

    Account result = service.bindIdentity(linking, "google", "sub-77", "real@gmail.com");

    assertThat(result.getEmail()).isEqualTo("real@gmail.com");
  }

  @Test
  @DisplayName("Bind never overwrites a REAL contact email")
  void bindKeepsRealEmail() {
    Account linking = account(5L, "chosen@example.com");

    Account result = service.bindIdentity(linking, "google", "sub-77", "fromgoogle@gmail.com");

    assertThat(result.getEmail()).isEqualTo("chosen@example.com");
  }

  @Test
  @DisplayName("Unbind always refuses while sentinel hashes are indistinguishable")
  void unbindRefusesUntilCredentialOriginMarkerExists() {
    Account linking = account(5L, "x@users.atw.local");
    linking.setOauthProvider("google");
    linking.setOauthProviderId("sub-77");

    assertThatThrownBy(() -> service.unbindIdentity(linking))
        .isInstanceOf(LastLoginMethodException.class)
        .hasMessageContaining("no password set");
  }

  @Test
  @DisplayName("Unbind is a no-op for accounts with no bound identity")
  void unbindNoopWithoutIdentity() {
    Account plain = account(5L, "plain@example.com");

    assertThat(service.unbindIdentity(plain)).isSameAs(plain);
  }
}
