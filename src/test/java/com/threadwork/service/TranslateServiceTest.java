package com.threadwork.service;

import com.threadwork.dto.TranslateDtos.Option;
import com.threadwork.dto.TranslateDtos.TranslateResult;
import com.threadwork.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;

/** The studio's translator: names by sound, phrases by meaning, three options at most, a daily limit per account. */
class TranslateServiceTest {
  CloudflareTextClient ai = mock(CloudflareTextClient.class);
  TranslateService svc = new TranslateService(ai);
  UUID me = UUID.randomUUID();

  @BeforeEach void setUp() {
    svc.enabled = true;
    svc.daily = 3;
    svc.clock = Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);
    when(ai.configured()).thenReturn(true);
  }

  @Test void aNameIsSpelledBySound() {
    when(ai.ask(anyString(), contains("spelled the way it sounds"))).thenReturn(
        "Sure! {\"options\":[{\"text\":\"علی\",\"back\":\"Ali\"},{\"text\":\"عَلی\",\"back\":\"Ali\"}]}");
    TranslateResult r = svc.translate(me, "  Ali ", "ur", "name");
    assertThat(r.options()).extracting(Option::text).containsExactly("علی", "عَلی");
    assertThat(r.left()).isEqualTo(2);
    verify(ai).ask(anyString(), contains("\"Ali\" in Urdu"));
  }

  @Test void aCommonNameGetsItsSettledUrduSpellingFirst() {
    // the model spelled Ayesha letter by letter; the written form comes first, the model's others after it
    when(ai.ask(anyString(), contains("settled written form"))).thenReturn(
        "{\"options\":[{\"text\":\"آئشہ\",\"back\":\"Ayesha\"},{\"text\":\"عائشہ\",\"back\":\"Ayesha\"},"
            + "{\"text\":\"آیشہ\",\"back\":\"Ayesha\"}]}");
    assertThat(svc.translate(me, "ayesha", "ur", "name").options()).extracting(Option::text)
        .containsExactly("عائشہ", "آئشہ", "آیشہ");
    verify(ai).ask(anyString(), contains("Ayesha is عائشہ"));
  }

  @Test void aPhraseIsTranslatedWithWhatItReadsAs() {
    when(ai.ask(anyString(), contains("Translate \"Peace\" into Urdu"))).thenReturn(
        "{\"options\":[{\"text\":\"سکون\",\"back\":\"Peace, calm\"}]}");
    assertThat(svc.translate(me, "Peace", "ur", "phrase").options())
        .containsExactly(new Option("سکون", "Peace, calm"));
  }

  @Test void skipsEmptyRepeatedAndEnglishEchoesAndKeepsThree() {
    String reply = "{\"options\":[{\"text\":\"Ali\"},{\"text\":\"\"},{\"text\":\"A\"},{\"text\":\"A\"},"
        + "{\"text\":\"B\"},{\"text\":\"C\"},{\"text\":\"D\"}]}";
    assertThat(svc.parse(reply, "Ali", false)).extracting(Option::text).containsExactly("A", "B", "C");
    // in a language written in Latin letters a name can rightly come back as typed
    assertThat(svc.parse(reply, "Ali", true)).extracting(Option::text).containsExactly("Ali", "A", "B");
    assertThat(svc.parse("no json here", "Ali", false)).isEmpty();
  }

  @Test void unknownLanguageIsRefused() {
    assertThatThrownBy(() -> svc.translate(me, "Ali", "xx", "name")).isInstanceOf(ApiException.class);
    verify(ai, never()).ask(anyString(), anyString());
  }

  @Test void stopsAtTheDailyLimit() {
    when(ai.ask(anyString(), anyString())).thenReturn("{\"options\":[{\"text\":\"سکون\",\"back\":\"Peace\"}]}");
    for (int i = 0; i < 3; i++) svc.translate(me, "Peace", "ur", "phrase");
    assertThatThrownBy(() -> svc.translate(me, "Peace", "ur", "phrase"))
        .isInstanceOf(ApiException.class).hasMessageContaining("3 translations today");
    // another account still can
    assertThat(svc.translate(UUID.randomUUID(), "Peace", "ur", "phrase").left()).isEqualTo(2);
  }

  @Test void offWhenAiIsNotSwitchedOn() {
    svc.enabled = false;
    assertThatThrownBy(() -> svc.translate(me, "Ali", "ur", "name")).hasMessageContaining("isn't switched on");
  }
}
