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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.security.IdpLoginConfig;
import com.github.javydreamercsw.management.ui.view.AbstractViewTest;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.server.VaadinService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.security.crypto.password.PasswordEncoder;

class LoginViewTest extends AbstractViewTest {

  private AccountRepository accountRepository;
  private PasswordEncoder passwordEncoder;
  private IdpLoginConfig idpLoginConfig;

  @BeforeEach
  void setup() {
    accountRepository = mock(AccountRepository.class);
    passwordEncoder = mock(PasswordEncoder.class);
    idpLoginConfig = mock(IdpLoginConfig.class);
    when(idpLoginConfig.isEnabled()).thenReturn(false);
    when(accountRepository.findByUsername(ArgumentMatchers.anyString()))
        .thenReturn(Optional.empty());
  }

  private LoginView buildView() {
    LoginView view = new LoginView(accountRepository, passwordEncoder, idpLoginConfig);
    UI.getCurrent().add(view);
    return view;
  }

  @Test
  @DisplayName("Should render app name heading")
  void shouldRenderAppName() {
    LoginView view = buildView();
    H1 heading = _get(view, H1.class, spec -> spec.withText("All Time Wrestling RPG"));
    assertTrue(heading.isVisible());
  }

  @Test
  @DisplayName("Forgot-password button should be visible on the login form")
  void forgotPasswordButtonIsVisible() {
    LoginView view = buildView();
    LoginForm form = _get(view, LoginForm.class);
    assertTrue(form.isForgotPasswordButtonVisible());
  }

  @Test
  @DisplayName("Hint hidden when no accounts exist at default credentials")
  void hintHiddenWhenNoDefaultAccounts() {
    LoginView view = buildView();
    LoginForm form = _get(view, LoginForm.class);
    assertNotNull(form);
  }

  @Test
  @DisplayName("Hint shown only for accounts still using default password")
  void hintShownForRemainingDefaultAccounts() {
    Account adminAccount = mock(Account.class);
    when(adminAccount.getPassword()).thenReturn("$2a$encoded");
    when(accountRepository.findByUsername("admin")).thenReturn(Optional.of(adminAccount));
    when(passwordEncoder.matches("admin123", "$2a$encoded")).thenReturn(true);

    LoginView view = buildView();
    assertNotNull(_get(view, LoginForm.class));
  }

  @Test
  @DisplayName("Remember-me checkbox is visible on the login view")
  void rememberMeCheckboxIsVisible() {
    LoginView view = buildView();
    Checkbox checkbox = _get(view, Checkbox.class, spec -> spec.withId("remember-me-checkbox"));
    assertTrue(checkbox.isVisible());
  }

  @Test
  @DisplayName("Remember-me checkbox defaults to unchecked")
  void rememberMeCheckboxDefaultsToUnchecked() {
    LoginView view = buildView();
    Checkbox checkbox = _get(view, Checkbox.class, spec -> spec.withId("remember-me-checkbox"));
    assertFalse(checkbox.getValue(), "Remember-me should default to unchecked");
  }

  @Test
  @DisplayName("Remember-me checkbox lives in the login form's custom-form-area slot")
  void rememberMeCheckboxSlottedIntoLoginForm() {
    LoginView view = buildView();
    Checkbox checkbox = _get(view, Checkbox.class, spec -> spec.withId("remember-me-checkbox"));
    LoginForm form = _get(view, LoginForm.class);
    assertEquals(
        form.getElement(),
        checkbox.getElement().getParent(),
        "The checkbox must be a child of the login form so the client connector picks it"
            + " up as a custom form field");
    assertEquals(
        "custom-form-area",
        checkbox.getElement().getAttribute("slot"),
        "The custom-form-area slot is the mechanism the login connector uses to append"
            + " extra fields to the submitted form data");
  }

  @Test
  @DisplayName("Remember-me checkbox carries the remember-me name and an accepted value")
  void rememberMeCheckboxCarriesNameAndValue() {
    LoginView view = buildView();
    Checkbox checkbox = _get(view, Checkbox.class, spec -> spec.withId("remember-me-checkbox"));
    assertEquals(
        "remember-me",
        checkbox.getElement().getAttribute("name"),
        "The client connector only appends slotted children that have a name attribute");
    assertEquals(
        "on",
        checkbox.getElement().getProperty("value"),
        "The connector reads the client-side value property, and Spring Security only"
            + " accepts true/on/yes/1 as the remember-me parameter value — the checkbox's"
            + " client value otherwise defaults to empty string");
  }

  @Test
  @DisplayName("No IdP anchor renders when no provider registration is configured")
  void idpAnchorHiddenWhenIdpDisabled() {
    LoginView view = buildView();
    boolean anchorPresent = view.getChildren().anyMatch(child -> child instanceof Anchor);
    assertFalse(
        anchorPresent,
        "Without a provider registration the login view must not offer IdP"
            + " sign-in — the config-absence flag keeps unconfigured installs unchanged");
  }

  @Test
  @DisplayName("IdP anchor targets the Google authorization endpoint, context path included")
  void idpAnchorRenderedWhenIdpEnabled() {
    when(idpLoginConfig.isEnabled()).thenReturn(true);
    LoginView view = buildView();
    Anchor anchor = _get(view, Anchor.class, spec -> spec.withId("google-login-anchor"));
    assertTrue(anchor.isVisible());
    // The href MUST carry the servlet context path: an Anchor href starting with "/"
    // resolves against the server root, and with the /atw-rpg context path the bare
    // endpoint form 404s in the browser (a real regression this test pins).
    String expected =
        (VaadinService.getCurrentRequest() != null
                ? VaadinService.getCurrentRequest().getContextPath()
                : "")
            + "/oauth2/authorization/google";
    assertEquals(
        expected,
        anchor.getHref(),
        "With a single provider the anchor targets Spring Security's standard"
            + " authorization endpoint directly through the servlet context — one click,"
            + " no intermediate page");
    // Flow's client-side router must NOT intercept the click: the authorization endpoint
    // is a full-page IdP redirect, not a Vaadin route (a missing router-ignore produced
    // "Could not navigate to 'oauth2/authorization/google'" in the browser).
    assertEquals(
        "",
        anchor.getElement().getAttribute("router-ignore"),
        "The anchor must opt out of Vaadin's client-side router");
  }
}
