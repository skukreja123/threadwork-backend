package com.threadwork.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public final class AiDtos {
  private AiDtos() {}
  public record AiRequest(@NotBlank @Size(max = 500, message = "Keep the description under 500 characters") String prompt) {}
  /** imageUrl is where the drawn picture is served (/uploads/...); remaining is null on unlimited plans. */
  public record AiResult(String imageUrl, Integer remaining) {}
}
