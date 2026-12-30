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

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Component;

/**
 * External IdP login availability, derived purely from configuration presence.
 *
 * <p>The OAuth2 login feature has no dedicated on/off property: it is ON exactly when Boot's OAuth2
 * client autoconfiguration produced a {@link ClientRegistrationRepository} — which happens only
 * when at least one provider registration carries a {@code client-id} (e.g. {@code
 * spring.security.oauth2.client.registration.google.client-id}). A fresh install without any client
 * ids therefore runs with IdP login entirely off, and there is no redundant flag property to drift
 * out of sync with the provider registrations.
 *
 * <p>Consumers gate on this rather than registering half-wired routes: {@link SecurityConfig} skips
 * the IdP login-route wiring when off (never a blank IdP route), and the login view (phase 1c)
 * hides the provider anchor.
 */
@Component
public class IdpLoginConfig {

  private final boolean idpLoginEnabled;

  public IdpLoginConfig(
      final ObjectProvider<ClientRegistrationRepository> clientRegistrationRepository) {
    this.idpLoginEnabled = clientRegistrationRepository.getIfAvailable() != null;
  }

  /** True when at least one provider registration is configured (feature ON). */
  public boolean isEnabled() {
    return idpLoginEnabled;
  }
}
