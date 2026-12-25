package com.threadwork.security;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.threadwork.exception.ApiException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.LocatorAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.Key;
import java.security.KeyFactory;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Checks a "Sign in with Google" ID token here on the server, the way Google documents it: the signature against
 * Google's published keys, the audience (our client ID), the issuer, the expiry, and that Google verified the email.
 * Google's keys are fetched over HTTPS and kept for an hour. The client ID comes from GOOGLE_CLIENT_ID.
 */
@Slf4j @Component
public class GoogleTokenVerifier {
  public record GoogleUser(String sub, String email, String name) {}
  private static final String CERTS = "https://www.googleapis.com/oauth2/v3/certs";
  private static final Set<String> ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");
  private final String clientId;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private final ObjectMapper json = new ObjectMapper();
  private volatile Map<String, Key> keys = Map.of();
  private volatile Instant keysUntil = Instant.EPOCH;

  public GoogleTokenVerifier(@Value("${app.google-client-id:}") String clientId) { this.clientId = clientId.trim(); }
  public boolean configured() { return !clientId.isEmpty(); }

  public GoogleUser verify(String idToken) {
    if (!configured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google sign-in isn't set up on this server");
    Claims c;
    try {
      c = Jwts.parser()
          .keyLocator(new LocatorAdapter<Key>() {
            @Override protected Key locate(JwsHeader h) { return key(h.getKeyId()); }
          })
          .requireAudience(clientId)
          .clockSkewSeconds(60)
          .build().parseSignedClaims(idToken).getPayload();
    } catch (ApiException e) {
      throw e;
    } catch (Exception e) {
      log.info("Google sign-in refused: {}", e.getMessage());
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Google sign-in didn't go through. Please try again.");
    }
    if (!ISSUERS.contains(c.getIssuer()))
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Google sign-in didn't go through. Please try again.");
    Object verified = c.get("email_verified");
    String email = c.get("email", String.class);
    if (email == null || !(Boolean.TRUE.equals(verified) || "true".equals(verified)))
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Your Google account's email isn't verified yet");
    String name = c.get("name", String.class);
    return new GoogleUser(c.getSubject(), email.trim().toLowerCase(), name == null || name.isBlank() ? email : name.trim());
  }

  private Key key(String kid) {
    Key k = Instant.now().isBefore(keysUntil) ? keys.get(kid) : null;
    if (k == null) { refresh(); k = keys.get(kid); }   // Google rotates its keys: a new kid means fetch again
    if (k == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "Google sign-in didn't go through. Please try again.");
    return k;
  }
  private synchronized void refresh() {
    try {
      HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(CERTS)).timeout(Duration.ofSeconds(10)).build(),
          HttpResponse.BodyHandlers.ofString());
      if (r.statusCode() != 200) throw new IllegalStateException("HTTP " + r.statusCode());
      Map<String, Key> next = new HashMap<>();
      KeyFactory kf = KeyFactory.getInstance("RSA");
      Base64.Decoder b64 = Base64.getUrlDecoder();
      for (JsonNode j : json.readTree(r.body()).path("keys")) {
        if (!"RSA".equals(j.path("kty").asText())) continue;
        BigInteger n = new BigInteger(1, b64.decode(j.path("n").asText())), e = new BigInteger(1, b64.decode(j.path("e").asText()));
        next.put(j.path("kid").asText(), kf.generatePublic(new RSAPublicKeySpec(n, e)));
      }
      keys = Map.copyOf(next);
      keysUntil = Instant.now().plus(Duration.ofHours(1));
    } catch (Exception e) {
      log.warn("Could not fetch Google's sign-in keys: {}", e.getMessage());
      throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google sign-in is unavailable right now. Try again, or use your email.");
    }
  }
}
