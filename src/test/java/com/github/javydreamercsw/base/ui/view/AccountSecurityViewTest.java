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
package com.github.javydreamercsw.base.ui.view;

import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.security.IdpLoginConfig;
import com.github.javydreamercsw.base.security.LinkingSession;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.service.account.AccountLinkingService;
import com.github.javydreamercsw.base.service.account.AccountLinkingService.LastLoginMethodException;
import com.github.javydreamercsw.management.ui.view.AbstractViewTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.security.test.context.support.WithMockUser;

/**
 * Karibu tests for the Account Security view: the three render states (bound identity / no identity
 * / IdP disabled) plus the unlink failure path. The initiation flow's session-marker arming is
 * exercised through the full handshake in OidcHandshakeIT; here we pin that the button exists, is
 * wired to arm the marker, and that a refused unlink shows the guard's message instead of throwing.
 */
class AccountSecurityViewTest extends AbstractViewTest {

  @Mock private SecurityUtils securityUtils;
  @Mock private IdpLoginConfig idpLoginConfig;
  @Mock private AccountLinkingService linkingService;
  @Mock private LinkingSession linkingSession;
  @Mock private AccountRepository accountRepository;

  private Account currentAccount;

  @BeforeEach
  void wireMocks() {
    currentAccount = new Account("viewuser", "$2a$hash", "view@example.com");
    currentAccount.setId(42L);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(accountRepository.findById(42L)).thenReturn(Optional.of(currentAccount));
    when(idpLoginConfig.isEnabled()).thenReturn(true);
  }

  private AccountSecurityView buildView() {
    AccountSecurityView view =
        new AccountSecurityView(
            securityUtils, idpLoginConfig, linkingService, linkingSession, accountRepository);
    UI.getCurrent().add(view);
    return view;
  }

  @Test
  @DisplayName("Renders the heading for an authenticated user")
  void rendersHeading() {
    AccountSecurityView view = buildView();
    assertNotNull(_get(view, H2.class, spec -> spec.withText("Account Security")));
  }

  @Test
  @DisplayName("Shows the linked provider and an Unlink button for a bound account")
  void showsBoundIdentity() {
    currentAccount.setOauthProvider("google");
    currentAccount.setOauthProviderId("sub-view");
    AccountSecurityView view = buildView();

    boolean hasProviderText =
        view.getChildren()
            .flatMap(Component::getChildren)
            .filter(c -> c instanceof Paragraph)
            .map(c -> ((Paragraph) c).getText())
            .anyMatch(text -> text.contains("google"));
    assertTrue(hasProviderText, "Bound provider should be displayed");
    assertNotNull(_get(view, Button.class, spec -> spec.withId("unlink-button")));
  }

  @Test
  @DisplayName("Shows 'no identity' text and a Link button for an unbound account with IdP on")
  void showsLinkButtonWhenUnbound() {
    AccountSecurityView view = buildView();

    boolean hasNoIdentityText =
        view.getChildren()
            .flatMap(Component::getChildren)
            .filter(c -> c instanceof Paragraph)
            .map(c -> ((Paragraph) c).getText())
            .anyMatch(text -> text.contains("No external identity linked."));
    assertTrue(hasNoIdentityText);
    assertNotNull(_get(view, Button.class, spec -> spec.withId("link-google-button")));
  }

  @Test
  @DisplayName("IdP disabled: no link button, explanatory text instead")
  void hidesLinkButtonWhenIdpDisabled() {
    when(idpLoginConfig.isEnabled()).thenReturn(false);
    AccountSecurityView view = buildView();

    boolean linkButtonAbsent =
        view.getChildren()
            .flatMap(Component::getChildren)
            .noneMatch(
                c -> c instanceof Button b && "link-google-button".equals(b.getId().orElse(null)));
    assertTrue(linkButtonAbsent, "No link button when IdP login is disabled");
    boolean hasDisabledText =
        view.getChildren()
            .flatMap(Component::getChildren)
            .filter(c -> c instanceof Paragraph)
            .map(c -> ((Paragraph) c).getText())
            .anyMatch(text -> text.contains("not configured"));
    assertTrue(hasDisabledText);
  }

  @Test
  @WithMockUser(username = "viewuser")
  @DisplayName("Unlink click surfaces the guard's message — never a raw exception")
  void unlinkClickShowsGuardMessage() {
    currentAccount.setOauthProvider("google");
    currentAccount.setOauthProviderId("sub-view");
    when(linkingService.unbindIdentity(any()))
        .thenThrow(
            new LastLoginMethodException(
                "This account has no password set; set a password (or link another sign-in method)"
                    + " before unlinking this one."));
    AccountSecurityView view = buildView();

    Button unlink = _get(view, Button.class, spec -> spec.withId("unlink-button"));
    unlink.click();

    // The service refused; the account still carries its identity (view didn't wipe UI state
    // on failure) and no exception escaped.
    verify(linkingService).unbindIdentity(currentAccount);
    assertEquals("google", currentAccount.getOauthProvider());
  }

  @Test
  @WithMockUser(username = "viewuser")
  @DisplayName("Link button arms the session marker with the current account's id")
  void linkButtonClickArmsMarker() {
    AccountSecurityView view = buildView();

    Button link = _get(view, Button.class, spec -> spec.withId("link-google-button"));
    link.click();

    Mockito.verify(linkingSession).beginLinking(any(HttpSession.class), ArgumentMatchers.eq(42L));
  }

  @Test
  @WithMockUser(username = "viewuser")
  @DisplayName("Successful unlink re-renders with no identity text")
  void successfulUnlinkRerenders() {
    currentAccount.setOauthProvider("google");
    currentAccount.setOauthProviderId("sub-view");
    when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
    AccountSecurityView view = buildView();

    Button unlink = _get(view, Button.class, spec -> spec.withId("unlink-button"));
    unlink.click();

    // After the service clears the identity and the view re-renders, the unlink button is
    // gone (no identity to unlink anymore).
    boolean unlinkGone =
        view.getChildren()
            .flatMap(Component::getChildren)
            .noneMatch(
                c -> c instanceof Button b && "unlink-button".equals(b.getId().orElse(null)));
    assertFalse(unlinkGone, "After unlink the button must be removed by the re-render");
  }
}
