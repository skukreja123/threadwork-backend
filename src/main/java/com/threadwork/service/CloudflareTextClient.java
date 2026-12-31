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
import java.util.List;
import java.util.Map;
/**
 * Asks a Cloudflare Workers AI text model (Llama 3.3 70B by default) for a short answer.
 * Same account and key as the pictures (CF_ACCOUNT_ID, CF_API_TOKEN); the model can be changed with CF_TEXT_MODEL.
 */
@Slf4j @Component
public class CloudflareTextClient {
  private final String accountId, token, model;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private final ObjectMapper json = new ObjectMapper();
  public CloudflareTextClient(@Value("${app.cf-account-id:}") String accountId,
                              @Value("${app.cf-api-token:}") String token,
                              @Value("${app.cf-text-model:@cf/meta/llama-3.3-70b-instruct-fp8-fast}") String model) {
    this.accountId = accountId.trim();
    this.token = token.trim();
    this.model = model.trim();
  }
  public boolean configured() { return !accountId.isEmpty() && !token.isEmpty(); }
  /** The model's reply to one system and one user message, as text. */
  public String ask(String system, String user) {
    try {
      String body = json.writeValueAsString(Map.of(
          "messages", List.of(Map.of("role", "system", "content", system), Map.of("role", "user", "content", user)),
          "max_tokens", 400, "temperature", 0.2));
      HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.cloudflare.com/client/v4/accounts/" + accountId + "/ai/run/" + model))
          .timeout(Duration.ofSeconds(30))
          .header("Authorization", "Bearer " + token)
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(body))
          .build();
      HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
      if (res.statusCode() == 401 || res.statusCode() == 403) {
        log.error("Cloudflare refused the key ({}): {}", res.statusCode(), cut(res.body()));
        throw new ApiException(HttpStatus.BAD_GATEWAY, "The translator rejected our key. The shop owner needs to check CF_ACCOUNT_ID and CF_API_TOKEN.");
      }
      if (res.statusCode() == 429) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The translator is busy right now. Try again in a minute.");
      JsonNode r = json.readTree(res.body()).path("result").path("response");
      if (res.statusCode() >= 400 || r.isMissingNode() || r.isNull()) {
        log.error("Cloudflare AI answered {}: {}", res.statusCode(), cut(res.body()));
        throw new ApiException(HttpStatus.BAD_GATEWAY, "The translator couldn't answer. Try again.");
      }
      return r.isTextual() ? r.asText() : r.toString(); // some models hand back JSON as an object
    } catch (ApiException e) {
      throw e;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The translator took too long. Try again.");
    } catch (Exception e) {
      log.error("Cloudflare AI text call failed", e);
      throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The translator isn't answering. Try again in a minute.");
    }
  }
  private static String cut(String s) { return s == null ? "" : s.length() > 300 ? s.substring(0, 300) + "…" : s; }
}
