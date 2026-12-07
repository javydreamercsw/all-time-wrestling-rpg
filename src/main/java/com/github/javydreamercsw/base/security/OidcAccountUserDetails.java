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
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

/**
 * OAuth2 principal that is simultaneously the app's {@link CustomUserDetails} and an OIDC {@link
 * OidcUser}.
 *
 * <p>The app's security layer ({@code SecurityUtils.getAuthenticatedUser()}) resolves the current
 * account by filtering for {@code CustomUserDetails}; Spring's OAuth2 login machinery requires the
 * principal to be an {@code OidcUser}. Neither alone is enough: a bare {@code OidcUser} would make
 * every {@code SecurityUtils.getCurrentAccountId()} call return empty for IdP users, while a bare
 * {@code CustomUserDetails} would break the OAuth2 authentication provider. This adapter delegates
 * OIDC token/claim access to the library-validated user and derives app identity from the
 * provisioned {@link Account}.
 */
public class OidcAccountUserDetails extends CustomUserDetails implements OidcUser {

  private final OidcUser delegate;

  /** IdP-granted authorities, kept separate so they can merge with the account's roles. */
  @Getter private final Set<GrantedAuthority> idpAuthorities;

  public OidcAccountUserDetails(final Account account, final OidcUser delegate) {
    super(account);
    this.delegate = delegate;
    this.idpAuthorities = Set.copyOf(delegate.getAuthorities());
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    Set<GrantedAuthority> merged = new HashSet<>(super.getAuthorities());
    merged.addAll(idpAuthorities);
    return merged;
  }

  @Override
  public Map<String, Object> getAttributes() {
    return delegate.getAttributes();
  }

  @Override
  public Map<String, Object> getClaims() {
    return delegate.getClaims();
  }

  @Override
  public OidcUserInfo getUserInfo() {
    return delegate.getUserInfo();
  }

  @Override
  public OidcIdToken getIdToken() {
    return delegate.getIdToken();
  }
}
