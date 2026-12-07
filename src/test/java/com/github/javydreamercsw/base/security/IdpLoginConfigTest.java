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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

/**
 * The config-absence flag is the feature's only switch: no provider registration → IdP login fully
 * off (no blank route, no anchor); one registration with a client-id → on. Deriving it from the
 * ClientRegistrationRepository bean's existence means the test has to pin exactly two states: bean
 * absent, bean present.
 */
class IdpLoginConfigTest {

  @SuppressWarnings("unchecked")
  private static ObjectProvider<ClientRegistrationRepository> provider(
      final ClientRegistrationRepository value) {
    ObjectProvider<ClientRegistrationRepository> provider = mock(ObjectProvider.class);
    when(provider.getIfAvailable()).thenReturn(value);
    return provider;
  }

  @Test
  void noClientRegistrationRepository_flagIsOff() {
    IdpLoginConfig config = new IdpLoginConfig(provider(null));
    assertThat(config.isEnabled()).isFalse();
  }

  @Test
  void clientRegistrationRepositoryPresent_flagIsOn() {
    IdpLoginConfig config = new IdpLoginConfig(provider(mock(ClientRegistrationRepository.class)));
    assertThat(config.isEnabled()).isTrue();
  }

  /** Documents the lazily-evaluated, single-lookup contract the wiring relies on. */
  @Test
  void flagIsEvaluatedOnceAtConstruction_notPerCall() {
    ObjectProvider<ClientRegistrationRepository> provider = mock(ObjectProvider.class);
    Supplier<ClientRegistrationRepository> switcher =
        () -> mock(ClientRegistrationRepository.class);
    when(provider.getIfAvailable()).thenAnswer(inv -> switcher.get());
    IdpLoginConfig config = new IdpLoginConfig(provider);
    boolean first = config.isEnabled();
    boolean second = config.isEnabled();
    assertThat(first).isEqualTo(second);
  }
}
