package com.threadwork.service;
import com.threadwork.dto.AiDtos.AiResult;
import com.threadwork.exception.ApiException;
import com.threadwork.model.User;
import com.threadwork.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class AiService {
  private static final Map<String, Integer> LIMITS = Map.of("free", 2, "creator", 30, "studio", Integer.MAX_VALUE);
  /** Asks the model for artwork that prints well: one centred subject on white, which "Remove white background" then clears. */
  private static final String STYLE = ", as a t-shirt print design, one centred subject, bold clean shapes and colours, "
      + "isolated on a plain pure white background, no text, no letters, no shirt, no mockup";
  private final UserRepository users;
  private final CloudflareImageClient images;
  private final FileStorageService files;
  @Value("${app.ai-enabled:false}") private boolean enabled;
  /**
   * Draws one AI picture and counts it against the user's plan. Over the limit answers 402 so the frontend can
   * show the plans. If the drawing fails, the picture is not counted.
   * No database transaction is held open while the picture is drawn, because that can take several seconds.
   */
  public AiResult generate(UUID userId, String prompt) {
    if (!enabled) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI image generation is not connected yet. Upload your own picture for now.");
    if (!images.configured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI pictures are switched on but no Cloudflare key is set. Upload your own picture for now.");
    User u = users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Log in first"));
    int limit = LIMITS.getOrDefault(u.getPlan(), 2);
    if (users.incrementAi(userId, limit) == 0) throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "AI limit reached. Upgrade your plan.");
    String url;
    try {
      url = files.saveBytes(images.draw(prompt.trim() + STYLE), "jpg");
    } catch (RuntimeException e) {
      users.refundAi(userId); // a failed drawing doesn't use up one of the user's pictures
      throw e;
    }
    return new AiResult(url, limit == Integer.MAX_VALUE ? null : Math.max(0, limit - u.getAiUsed() - 1));
  }
}
