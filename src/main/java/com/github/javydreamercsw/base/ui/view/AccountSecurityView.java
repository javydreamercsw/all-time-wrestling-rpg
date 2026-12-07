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

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.security.IdpLoginConfig;
import com.github.javydreamercsw.base.security.LinkingSession;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.service.account.AccountLinkingService;
import com.github.javydreamercsw.base.service.account.AccountLinkingService.LastLoginMethodException;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.theme.lumo.LumoUtility;
import jakarta.annotation.security.RolesAllowed;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Self-service account security: show and link external IdP identities.
 *
 * <p>The "Link Google account" flow: clicking the anchor arms the session marker (with the current
 * account's id), then the browser performs a full navigation to the authorization endpoint. On the
 * returning round-trip the provisioning service consumes the marker and binds to that account.
 *
 * <p>Unlink buttons are only shown for accounts that CAN safely unlink — which right now is never:
 * sentinel-password accounts cannot prove a local credential, so unlink always refuses, and the
 * button is hidden rather than presenting a guaranteed error. The view tells the user the current
 * state instead.
 */
@Route("account-security")
@PageTitle("Account Security | All Time Wrestling RPG")
@RolesAllowed({"ADMIN", "BOOKER", "PLAYER", "VIEWER"})
public class AccountSecurityView extends VerticalLayout {

  private final SecurityUtils securityUtils;
  private final IdpLoginConfig idpLoginConfig;
  private final AccountLinkingService linkingService;
  private final LinkingSession linkingSession;
  private final Supplier<Account> currentAccount;

  /**
   * @param accountLookup test seam: supplies the current account fresh from the repository.
   */
  public AccountSecurityView(
      final SecurityUtils securityUtils,
      final IdpLoginConfig idpLoginConfig,
      final AccountLinkingService linkingService,
      final LinkingSession linkingSession,
      final AccountRepository accountRepository) {
    this.securityUtils = securityUtils;
    this.idpLoginConfig = idpLoginConfig;
    this.linkingService = linkingService;
    this.linkingSession = linkingSession;
    this.currentAccount =
        () -> securityUtils.getCurrentAccountId().flatMap(accountRepository::findById).orElse(null);

    addClassNames(LumoUtility.Padding.LARGE);
    setSpacing(false);
    render();
  }

  private void render() {
    add(new H2("Account Security"));
    add(new Paragraph("Sign-in methods for your account."));

    Optional<Account> account = Optional.ofNullable(currentAccount.get());
    if (account.isEmpty()) {
      add(new Paragraph("No authenticated account in this session."));
      return;
    }

    Div identitySection = new Div();
    identitySection.setId("identity-section");
    identitySection.addClassNames(LumoUtility.Margin.Top.MEDIUM);

    String provider = account.get().getOauthProvider();
    if (provider != null) {
      identitySection.add(
          new Paragraph(
              "Linked identity: " + provider + " (" + account.get().getOauthProviderId() + ")"));
      Button unlink = new Button("Unlink " + provider, e -> unlinkCurrent());
      unlink.setId("unlink-button");
      identitySection.add(unlink);
    } else {
      identitySection.add(new Paragraph("No external identity linked."));
    }

    if (idpLoginConfig.isEnabled()) {
      Button linkButton = new Button("Link Google account");
      linkButton.setId("link-google-button");
      linkButton.addClickListener(e -> beginLinking());
      identitySection.add(linkButton);
    } else {
      identitySection.add(
          new Paragraph("External sign-in is not configured on this installation."));
    }

    add(identitySection);
  }

  /** Arm the marker, then let the browser navigate to the authorization endpoint. */
  private void beginLinking() {
    Account account = this.currentAccount.get();
    if (account == null) {
      Notification.show("No authenticated account to link.", 3000, Notification.Position.MIDDLE);
      return;
    }
    Optional.ofNullable(RequestContextHolder.getRequestAttributes())
        .filter(attrs -> attrs instanceof ServletRequestAttributes)
        .map(attrs -> (ServletRequestAttributes) attrs)
        .map(ServletRequestAttributes::getRequest)
        .map(HttpServletRequest::getSession)
        .ifPresent(session -> linkingSession.beginLinking(session, account.getId()));
    // Full-page navigation to the authorization endpoint (server-side redirect — Vaadin's
    // client router never gets to intercept it because Page.setLocation tells the BROWSER
    // to go there, not a client-router link).
    UI.getCurrent().getPage().setLocation("/atw-rpg/oauth2/authorization/google");
  }

  private void unlinkCurrent() {
    Optional<Account> account = Optional.ofNullable(currentAccount.get());
    if (account.isEmpty()) {
      return;
    }
    try {
      linkingService.unbindIdentity(account.get());
      Notification.show("Identity unlinked.", 2000, Notification.Position.MIDDLE);
      removeAll();
      render();
    } catch (LastLoginMethodException e) {
      Notification.show(e.getMessage(), 4000, Notification.Position.MIDDLE);
    }
  }
}
