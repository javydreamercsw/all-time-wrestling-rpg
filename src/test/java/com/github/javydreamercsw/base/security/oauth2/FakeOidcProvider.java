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
package com.github.javydreamercsw.base.security.oauth2;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * A WireMock-style fake OpenID Connect provider — a complete OIDC issuer that Spring Security can
 * log in against, using the REAL protocol path (discovery → JWKS → token exchange → userinfo) with
 * cryptographic signatures that a real client validates.
 *
 * <p>The test generates an RSA keypair; {@link #jwksJson()} publishes the public half at the fake
 * /jwks endpoint (so Spring's OidcIdTokenDecoderFactory verifies our JWT), and {@link
 * #idToken(String, Map)} mints an RS256-signed id_token carrying any claims we choose — subject
 * identity, email, expired/not-yet-valid timestamps for the abuse-path cases.
 *
 * <p>All tokens are signed by the test's own key, so {@link FakeOidcProvider} never needs a real
 * Google account or any production credential to drive the full handshake.
 */
public class FakeOidcProvider extends Dispatcher {

  private final RSAKey rsaKey;
  private final String issuer;
  private final MockWebServer server;

  private String lastNonce;
  private String lastSubject;
  private Map<String, Object> userInfoClaims = Map.of();

  public FakeOidcProvider() throws JOSEException {
    this.rsaKey = new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
    this.server = new MockWebServer();
    // The fixture IS the dispatcher — without this the server accepts connections and
    // answers nothing, hanging any client whose HTTP stack has no read timeout (Spring's
    // RestTemplate default).
    this.server.setDispatcher(this);
    this.issuer = "https://fake-idp.test";
  }

  public MockWebServer server() {
    return server;
  }

  public String issuer() {
    return issuer;
  }

  public void setUserInfo(final Map<String, Object> claims) {
    this.userInfoClaims = claims;
  }

  public void nextSubject(final String subject) {
    this.lastSubject = subject;
  }

  public void nextNonce(final String nonce) {
    this.lastNonce = nonce;
  }

  @Override
  public MockResponse dispatch(final RecordedRequest request) {
    String path = request.getPath();
    if (path == null) {
      return notFound();
    }
    if (path.contains("/.well-known/openid-configuration")) {
      return jsonResponse(discoveryDocument());
    }
    if (path.endsWith("/jwks") || path.endsWith("/rsa-keys")) {
      return jsonResponse(jwksJson());
    }
    if (path.equals("/token") && "POST".equals(request.getMethod())) {
      return jsonResponse(tokenResponse());
    }
    if (path.equals("/userinfo")) {
      return jsonResponse(toJson(userInfoClaims));
    }
    return notFound();
  }

  private String discoveryDocument() {
    return toJson(
        Map.of(
            "issuer",
            issuer,
            "authorization_endpoint",
            issuer + "/oauth2/v2/auth",
            "token_endpoint",
            "http://localhost:" + server.getPort() + "/token",
            "userinfo_endpoint",
            "http://localhost:" + server.getPort() + "/userinfo",
            "jwks_uri",
            "http://localhost:" + server.getPort() + "/jwks",
            "id_token_signing_alg_values_supported",
            List.of("RS256"),
            "scopes_supported",
            List.of("openid", "profile", "email"),
            "claims_supported",
            List.of("sub", "email", "email_verified", "iss", "aud", "exp", "iat", "nonce"),
            "code_challenge_methods_supported",
            List.of("S256")));
  }

  private String jwksJson() {
    Map<String, Object> jwk = rsaKey.toPublicJWK().toJSONObject();
    return "{\"keys\":[" + toJson(jwk) + "]}";
  }

  private String tokenResponse() {
    Instant now = Instant.now();
    String idToken = idToken(lastSubject, lastNonce, now, now.plus(1, ChronoUnit.HOURS), Map.of());
    return toJson(
        Map.of(
            "access_token",
            "fake-access-token",
            "token_type",
            "Bearer",
            "expires_in",
            3600,
            "scope",
            "openid profile email",
            "id_token",
            idToken));
  }

  public String idToken(
      final String subject, final String nonce, final Instant iat, final Instant exp) {
    return idToken(subject, nonce, iat, exp, Map.of());
  }

  /**
   * Mints an RS256 id_token signed with the test's private key. {@code extraClaims} may add claims
   * (e.g. email, preferred_username). An exp in the past or iat in the future makes the token
   * invalid — for the rejection test.
   */
  public String idToken(
      final String subject,
      final String nonce,
      final Instant iat,
      final Instant exp,
      final Map<String, Object> extraClaims) {
    try {
      JWTClaimsSet.Builder builder =
          new JWTClaimsSet.Builder()
              .issuer(issuer)
              .audience("test-client-id")
              .subject(subject)
              .issueTime(Date.from(iat))
              .expirationTime(Date.from(exp))
              .claim("nonce", nonce);
      extraClaims.forEach(builder::claim);
      JWTClaimsSet claims = builder.build();
      JWSHeader header =
          new JWSHeader.Builder(JWSAlgorithm.RS256)
              .keyID(rsaKey.getKeyID())
              .type(JOSEObjectType.JWT)
              .build();
      SignedJWT signed = new SignedJWT(header, claims);
      signed.sign(new RSASSASigner(rsaKey));
      return signed.serialize();
    } catch (JOSEException e) {
      throw new IllegalStateException("Failed to sign test id_token", e);
    }
  }

  private static String toJson(final Map<String, Object> map) {
    StringBuilder sb = new StringBuilder("{");
    map.forEach(
        (k, v) -> sb.append('"').append(k).append("\":").append(valueToJson(v)).append(','));
    if (sb.length() > 1) {
      sb.setLength(sb.length() - 1);
    }
    return sb.append('}').toString();
  }

  private static String valueToJson(final Object v) {
    if (v instanceof String) {
      return '"' + v.toString().replace("\"", "\\\"") + '"';
    }
    if (v instanceof Number || v instanceof Boolean) {
      return v.toString();
    }
    if (v instanceof List) {
      StringBuilder sb = new StringBuilder("[");
      ((List<?>) v).forEach(e -> sb.append(valueToJson(e)).append(','));
      if (sb.length() > 1) {
        sb.setLength(sb.length() - 1);
      }
      return sb.append(']').toString();
    }
    if (v instanceof Map) {
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) v;
      return toJson(m);
    }
    return "null";
  }

  private static MockResponse jsonResponse(final String body) {
    return new MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody(body);
  }

  private static MockResponse notFound() {
    return new MockResponse().setResponseCode(404);
  }

  /** Serializes RSA pub JWK using the class library's own JWK JSON (the mock publishes it). */
  public String publicJwkJson() {
    return jwksJson();
  }
}
