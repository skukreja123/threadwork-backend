package com.threadwork.service;
import com.threadwork.dto.AiDtos.AiResult;
import com.threadwork.exception.ApiException;
import com.threadwork.model.User;
import com.threadwork.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class AiService {
  /** Asks the model for artwork that prints well: one centred subject on white, which "Remove white background" then clears. */
  private static final String STYLE = ", as a t-shirt print design, one centred subject, bold clean shapes and colours, "
      + "isolated on a plain pure white background, no text, no letters, no shirt, no mockup";
  private final UserRepository users;
  private final PlanService plans;
  private final CloudflareImageClient images;
  private final FileStorageService files;
  private final AiUsageService usage;
  @Value("${app.ai-enabled:false}") private boolean enabled;
  /**
   * Draws one AI picture and counts it in this month's allowance (free 10, Pro 100; staff and admins: no limit).
   * Over the limit answers 402 so the frontend can offer Pro. If the drawing fails, the picture is not counted.
   * No database transaction is held open while the picture is drawn, because that can take several seconds.
   */
  public AiResult generate(UUID userId, String prompt) {
    if (!enabled) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI image generation is not connected yet. Upload your own picture for now.");
    if (!images.configured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI pictures are switched on but no Cloudflare key is set. Upload your own picture for now.");
    User u = plans.user(userId);
    Integer limit = plans.aiLimit(u);
    String month = PlanService.month();
    int usedBefore = PlanService.aiUsed(u);
    if (users.incrementAi(userId, month, limit == null ? Integer.MAX_VALUE : limit) == 0)
      throw new ApiException(HttpStatus.PAYMENT_REQUIRED, u.isPro()
          ? "You've used all " + limit + " AI pictures this month. They come back on the 1st."
          : "You've used your " + limit + " free AI pictures this month. Get Naqsh Pro for more.");
    String url;
    try {
      byte[] picture = images.draw(prompt.trim() + STYLE);
      usage.record(); // Cloudflare drew it, so it counts against today's allowance even if saving fails
      url = files.saveBytes(picture, "jpg");
    } catch (RuntimeException e) {
      users.refundAi(userId, month); // a failed drawing doesn't use up one of the user's pictures
      throw e;
    }
    return new AiResult(url, limit == null ? null : Math.max(0, limit - usedBefore - 1));
  }
}
