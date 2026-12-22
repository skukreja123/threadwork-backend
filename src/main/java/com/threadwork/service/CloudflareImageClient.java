package com.threadwork.service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.threadwork.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
/**
 * Draws a picture with Cloudflare Workers AI (FLUX.1 schnell by default).
 * The account ID and API token come from the environment (CF_ACCOUNT_ID, CF_API_TOKEN), never from code.
 */
@Slf4j @Component
public class CloudflareImageClient {
  private final String accountId, token, model;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private final ObjectMapper json = new ObjectMapper();
  public CloudflareImageClient(@Value("${app.cf-account-id:}") String accountId,
                               @Value("${app.cf-api-token:}") String token,
                               @Value("${app.cf-image-model:@cf/black-forest-labs/flux-1-schnell}") String model) {
    this.accountId = accountId.trim();
    this.token = token.trim();
    this.model = model.trim();
  }
  public boolean configured() { return !accountId.isEmpty() && !token.isEmpty(); }
  /** Returns the picture as JPEG bytes. */
  public byte[] draw(String prompt) {
    try {
      String body = json.writeValueAsString(Map.of("prompt", prompt, "steps", 6));
      HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.cloudflare.com/client/v4/accounts/" + accountId + "/ai/run/" + model))
          .timeout(Duration.ofSeconds(60))
          .header("Authorization", "Bearer " + token)
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(body))
          .build();
      HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
      if (res.statusCode() == 401 || res.statusCode() == 403) {
        log.error("Cloudflare refused the key ({}): {}", res.statusCode(), cut(res.body()));
        throw new ApiException(HttpStatus.BAD_GATEWAY, "The AI picture service rejected our key. The shop owner needs to check CF_ACCOUNT_ID and CF_API_TOKEN.");
      }
      if (res.statusCode() == 429) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI picture service is busy or today's free limit is used up. Try again later.");
      JsonNode root = json.readTree(res.body());
      JsonNode image = root.path("result").path("image");
      if (image.isMissingNode()) image = root.path("image");
      if (res.statusCode() >= 400 || !image.isTextual()) {
        log.error("Cloudflare AI answered {}: {}", res.statusCode(), cut(res.body()));
        throw new ApiException(HttpStatus.BAD_GATEWAY, "The AI picture service could not draw that. Try a different description.");
      }
      return Base64.getDecoder().decode(image.asText());
    } catch (ApiException e) {
      throw e;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI picture took too long. Try again.");
    } catch (Exception e) {
      log.error("Cloudflare AI call failed", e);
      throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI picture service isn't answering. Try again in a minute.");
    }
  }
  private static String cut(String s) { return s == null ? "" : s.length() > 300 ? s.substring(0, 300) + "…" : s; }
}
