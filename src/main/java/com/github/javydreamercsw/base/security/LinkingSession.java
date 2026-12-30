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

import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Session-scoped marker for the account-linking flow (design §2.3).
 *
 * <p>Set by the link-initiation endpoint while the user is locally authenticated; consumed once by
 * the OAuth2 callback. The marker carries the LINKING ACCOUNT's id, captured at initiation from the
 * then-valid authentication — during the callback round-trip Spring's OAuth2 login machinery owns
 * the SecurityContext (handshake principal), so the context is NOT a reliable source for "who
 * wanted to link". The captured id is.
 *
 * <p>The marker is the re-authentication contract: a bind only executes inside a freshly-completed
 * OAuth2 round-trip started from THIS session by an authenticated user. A hijacked IdP session
 * elsewhere cannot produce one — its callback carries no marker and routes to normal login
 * (provision-or-match), never a bind. Spring's opaque {@code state} parameter stays
 * framework-managed; the marker never rides it.
 */
@Component
public class LinkingSession {

  public static final String MARKER_ATTRIBUTE = "atw.idp.linking";

  /**
   * Arm the marker with the linking account's id — captured from the authenticated session at
   * link-initiation. The HTTP session is shared between Spring Security and Vaadin's wrapped
   * session, so the marker set here by the UI is visible to the callback handler's servlet-session
   * lookup on the same request cycle.
   */
  public void beginLinking(final HttpSession session, final Long accountId) {
    session.setAttribute(MARKER_ATTRIBUTE, accountId);
  }

  /**
   * Consume the marker (one-shot): returns the linking account's id when this callback is a linking
   * callback, empty otherwise. Null-safe — outside a request scope there is no session and no
   * linking.
   */
  public Optional<Long> consumeIfLinking(final HttpSession session) {
    if (session == null) {
      return Optional.empty();
    }
    Object marker = session.getAttribute(MARKER_ATTRIBUTE);
    session.removeAttribute(MARKER_ATTRIBUTE);
    return marker instanceof Long id ? Optional.of(id) : Optional.empty();
  }
}
