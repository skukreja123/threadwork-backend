package com.threadwork.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
public final class TranslateDtos {
  private TranslateDtos() {}
  /** mode "name": spell a name in the other script by its sound; "phrase": translate the meaning. */
  public record TranslateRequest(
      @NotBlank @Size(max = 40, message = "Keep it under 40 characters, like the text on the shirt") String text,
      @NotBlank String to,
      @Pattern(regexp = "name|phrase", message = "Choose name or phrase") String mode) {}
  /** text goes on the shirt; back says in English what it reads as, so the customer can check it. */
  public record Option(String text, String back) {}
  public record TranslateResult(List<Option> options, int left) {}
}
