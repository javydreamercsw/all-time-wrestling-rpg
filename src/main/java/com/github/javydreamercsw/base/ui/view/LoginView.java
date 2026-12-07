/*
* Copyright (C) 2025 Software Consulting Dreams LLC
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
import com.github.javydreamercsw.management.ui.view.account.ForgotPasswordView;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.theme.lumo.LumoUtility;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Login view for the application. */
@Route("login")
@PageTitle("Login | All Time Wrestling RPG")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

  private static final List<String[]> DEFAULT_ACCOUNTS =
      List.of(
          new String[] {"admin", "admin123"},
          new String[] {"booker", "booker123"},
          new String[] {"player", "player123"},
          new String[] {"viewer", "viewer123"});

  private final LoginForm loginForm = new LoginForm();

  private final transient IdpLoginConfig idpLoginConfig;

  public LoginView(
      final AccountRepository accountRepository,
      final PasswordEncoder passwordEncoder,
      final IdpLoginConfig idpLoginConfig) {
    addClassName("login-view");
    setSizeFull();
    setAlignItems(Alignment.CENTER);
    setJustifyContentMode(JustifyContentMode.CENTER);
    this.idpLoginConfig = idpLoginConfig;

    // Create login form with custom i18n (unset properties fall back to component defaults)
    LoginI18n i18n = new LoginI18n();
    i18n.setHeader(new LoginI18n.Header());
    i18n.getHeader().setTitle("All Time Wrestling RPG");
    i18n.getHeader().setDescription("Wrestling Promotion Management System");

    LoginI18n.Form i18nForm = new LoginI18n.Form();
    i18n.setForm(i18nForm);
    i18nForm.setTitle("");
    i18nForm.setUsername("Username");
    i18nForm.setPassword("Password");
    i18nForm.setSubmit("Sign In");
    i18nForm.setForgotPassword("Forgot password?");

    LoginI18n.ErrorMessage i18nError = new LoginI18n.ErrorMessage();
    i18n.setErrorMessage(i18nError);
    i18nError.setTitle("Login Failed");
    i18nError.setMessage(
        """
        Invalid username or password. After 5 failed attempts, your account will be locked for 15\
         minutes.\
        """);
    i18nError.setUsername("Username is required");
    i18nError.setPassword("Password is required");

    List<String> stillDefault = new ArrayList<>();
    for (String[] entry : DEFAULT_ACCOUNTS) {
      accountRepository
          .findByUsername(entry[0])
          .filter(Account::isEnabled)
          .filter(a -> passwordEncoder.matches(entry[1], a.getPassword()))
          .ifPresent(a -> stillDefault.add(entry[0] + "/" + entry[1]));
    }
    if (!stillDefault.isEmpty()) {
      i18n.setAdditionalInformation("Default accounts: " + String.join(", ", stillDefault));
    }

    loginForm.setI18n(i18n);
    loginForm.setId("vaadinLoginFormWrapper");
    loginForm.setAction("login");
    loginForm.setForgotPasswordButtonVisible(true);
    loginForm.addForgotPasswordListener(
        event -> getUI().ifPresent(ui -> ui.navigate(ForgotPasswordView.class)));

    // Create header with logo placeholder
    Div header = createHeader();

    // Remember-me checkbox: slotted into the login form's custom-form-area. The login
    // connector appends named slotted children to the submitted form data at submit time
    // (skipping unchecked checkboxes), so the remember-me parameter reaches the POST
    // synchronously with the credentials — no server round-trip involved.
    Checkbox rememberMeCheckbox = new Checkbox("Remember me for 7 days");
    rememberMeCheckbox.setId("remember-me-checkbox");
    rememberMeCheckbox.addClassNames(LumoUtility.Margin.Top.SMALL);
    rememberMeCheckbox.setValue(false);
    // The connector reads the client-side value property; Spring Security only accepts
    // true/on/yes/1 as the remember-me parameter, and the checkbox's client value defaults
    // to empty string — set it explicitly.
    rememberMeCheckbox.getElement().setProperty("value", "on");
    rememberMeCheckbox.getElement().setAttribute("name", "remember-me");
    rememberMeCheckbox.getElement().setAttribute("slot", "custom-form-area");
    loginForm.getElement().appendChild(rememberMeCheckbox.getElement());

    add(header, loginForm);

    // External IdP sign-in: rendered only when a provider registration is configured
    // (config-absence flag). The anchor targets Spring Security's standard authorization
    // endpoint directly — with a single provider (Google, phase 1) that skips the
    // provider-list intermediate page; when more providers arrive the target becomes the
    // built-in provider-list page instead.
    if (idpLoginConfig.isEnabled()) {
      // An Anchor href starting with "/" resolves against the SERVER ROOT, not the servlet
      // context — with the /atw-rpg context path (Boot dev config and the Tomcat WAR
      // deployment alike) the bare href 404s in the browser at /oauth2/authorization/google.
      // Prefix the context path so the browser reaches the endpoint through the context.
      String contextPath =
          Optional.ofNullable(VaadinService.getCurrentRequest())
              .map(VaadinRequest::getContextPath)
              .orElse("");
      Anchor googleAnchor =
          new Anchor(contextPath + "/oauth2/authorization/google", "Sign in with Google");
      googleAnchor.setId("google-login-anchor");
      // Vaadin Flow's client-side router intercepts same-origin anchor clicks and tries to
      // navigate in-app — the OAuth2 authorization endpoint is a full-page redirect to the
      // IdP, not a Vaadin route, so opt out (same mechanism Flow's Download helper uses).
      googleAnchor.getElement().setAttribute("router-ignore", "");
      googleAnchor.addClassNames(LumoUtility.Margin.Top.SMALL);
      add(googleAnchor);
    }
  }

  private Div createHeader() {
    Div header = new Div();
    header.addClassNames(
        LumoUtility.Display.FLEX,
        LumoUtility.FlexDirection.COLUMN,
        LumoUtility.AlignItems.CENTER,
        LumoUtility.Gap.MEDIUM,
        LumoUtility.Margin.Bottom.LARGE);

    // Application logo
    Image logo = new Image("images/logo.png", "All Time Wrestling RPG Logo");
    logo.setWidth("120px");
    logo.setHeight("120px");
    logo.addClassNames(
        LumoUtility.Margin.Bottom.MEDIUM,
        LumoUtility.BorderRadius.LARGE,
        LumoUtility.BoxShadow.MEDIUM);

    H1 appName = new H1("All Time Wrestling RPG");
    appName.addClassNames(LumoUtility.Margin.NONE, LumoUtility.FontSize.XXLARGE);

    Paragraph tagline = new Paragraph("Manage your wrestling promotion");
    tagline.addClassNames(
        LumoUtility.Margin.NONE, LumoUtility.TextColor.SECONDARY, LumoUtility.FontSize.MEDIUM);

    header.add(logo, appName, tagline);
    return header;
  }

  @Override
  public void beforeEnter(final BeforeEnterEvent event) {
    // Show error message if login failed
    if (event.getLocation().getQueryParameters().getParameters().containsKey("error")) {
      loginForm.setError(true);
    }
  }
}
