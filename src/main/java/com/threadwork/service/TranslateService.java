package com.threadwork.service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.threadwork.dto.TranslateDtos.Option;
import com.threadwork.dto.TranslateDtos.TranslateResult;
import com.threadwork.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
/**
 * The studio's translator: English text into another language, ready for the shirt, with up to three options and
 * what each reads as in English. Names are spelled by sound ("Ali" becomes علی); phrases are translated.
 * It doesn't use the AI picture allowance; each account can translate a set number of times a day.
 */
@Service @RequiredArgsConstructor
public class TranslateService {
  /** code → how to ask for it: the language and, where it matters, the script. Keep in step with the website's list. */
  static final Map<String, String> LANGS = Map.ofEntries(
      Map.entry("ur", "Urdu, in Urdu (Nastaliq) script"),
      Map.entry("ar", "Arabic, in Arabic script"),
      Map.entry("fa", "Persian (Farsi), in Persian script"),
      Map.entry("pa", "Punjabi, in Shahmukhi (Perso-Arabic) script as written in Pakistan"),
      Map.entry("sd", "Sindhi, in Sindhi Arabic script as written in Pakistan"),
      Map.entry("ps", "Pashto, in Pashto script"),
      Map.entry("hi", "Hindi, in Devanagari script"),
      Map.entry("bn", "Bengali, in Bengali script"),
      Map.entry("zh", "Chinese, in Simplified Chinese characters"),
      Map.entry("ja", "Japanese, in Japanese script (katakana for foreign names)"),
      Map.entry("ko", "Korean, in Hangul"),
      Map.entry("ru", "Russian, in Cyrillic"),
      Map.entry("tr", "Turkish"),
      Map.entry("es", "Spanish"),
      Map.entry("fr", "French"),
      Map.entry("de", "German"),
      Map.entry("it", "Italian"),
      Map.entry("pt", "Portuguese"));
  /** languages written in Latin letters, where a name can rightly come back as typed */
  /**
   * Common names with one settled Urdu spelling. The model sometimes spells these letter by letter (آئشہ for Ayesha);
   * people expect the written form (عائشہ), so the settled one always comes first.
   */
  static final Map<String, String> UR_NAMES = Map.ofEntries(
      Map.entry("ayesha", "عائشہ"), Map.entry("aisha", "عائشہ"), Map.entry("ayisha", "عائشہ"),
      Map.entry("fatima", "فاطمہ"), Map.entry("fatimah", "فاطمہ"), Map.entry("zainab", "زینب"),
      Map.entry("zaynab", "زینب"), Map.entry("khadija", "خدیجہ"), Map.entry("khadijah", "خدیجہ"),
      Map.entry("maryam", "مریم"), Map.entry("mariam", "مریم"), Map.entry("hafsa", "حفصہ"),
      Map.entry("rabia", "رابعہ"), Map.entry("amna", "آمنہ"), Map.entry("sara", "سارہ"), Map.entry("sarah", "سارہ"),
      Map.entry("sana", "ثنا"), Map.entry("hina", "حنا"), Map.entry("hira", "حرا"), Map.entry("noor", "نور"),
      Map.entry("saima", "صائمہ"), Map.entry("samina", "ثمینہ"), Map.entry("sadia", "سعدیہ"), Map.entry("nadia", "نادیہ"),
      Map.entry("javeria", "جویریہ"), Map.entry("alishba", "علیشبہ"), Map.entry("mahnoor", "ماہ نور"),
      Map.entry("muhammad", "محمد"), Map.entry("mohammad", "محمد"), Map.entry("mohammed", "محمد"),
      Map.entry("ahmed", "احمد"), Map.entry("ahmad", "احمد"), Map.entry("ali", "علی"), Map.entry("hassan", "حسن"),
      Map.entry("hasan", "حسن"), Map.entry("hussain", "حسین"), Map.entry("husain", "حسین"), Map.entry("usman", "عثمان"),
      Map.entry("osman", "عثمان"), Map.entry("umar", "عمر"), Map.entry("omar", "عمر"), Map.entry("bilal", "بلال"),
      Map.entry("hamza", "حمزہ"), Map.entry("abdullah", "عبداللہ"), Map.entry("ibrahim", "ابراہیم"),
      Map.entry("yusuf", "یوسف"), Map.entry("yousuf", "یوسف"), Map.entry("imran", "عمران"), Map.entry("faisal", "فیصل"),
      Map.entry("asad", "اسد"), Map.entry("saad", "سعد"), Map.entry("zain", "زین"), Map.entry("haris", "حارث"),
      Map.entry("talha", "طلحہ"), Map.entry("saim", "صائم"), Map.entry("rehan", "ریحان"), Map.entry("sahil", "ساحل"),
      Map.entry("kashif", "کاشف"), Map.entry("waqas", "وقاص"), Map.entry("danish", "دانش"));

  static final java.util.Set<String> LATIN = java.util.Set.of("tr", "es", "fr", "de", "it", "pt");
  private static final String SYSTEM = "You write short text for custom T-shirts in other languages. Spelling must be correct and natural "
      + "for a native reader. Reply with JSON only, no other words: {\"options\":[{\"text\":\"...\",\"back\":\"...\"}]}";

  private final CloudflareTextClient ai;
  private final ObjectMapper json = new ObjectMapper();
  private final Map<String, Integer> today = new ConcurrentHashMap<>();
  @Value("${app.ai-enabled:false}") boolean enabled;
  @Value("${app.translate-daily:50}") int daily;
  Clock clock = Clock.systemUTC();

  public TranslateResult translate(UUID userId, String text, String to, String mode) {
    String lang = LANGS.get(to);
    if (lang == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a language from the list.");
    if (!enabled || !ai.configured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The translator isn't switched on yet. Type the text yourself for now.");
    String clean = text.strip().replaceAll("\\s+", " ");
    int left = use(userId);
    String ask = "name".equals(mode)
        ? "Write the name \"" + clean + "\" in " + lang + ", spelled the way it sounds (transliteration, not translation). "
          + "Many names already have a settled written form in this script, above all Muslim, Arabic, Persian and South Asian "
          + "names in Urdu, Arabic, Persian, Punjabi, Sindhi and Pashto: use that form exactly as people write it, with its "
          + "own letters (ع, ح, ص, ث, ط), not a letter-by-letter spelling of the sound. For example, in Urdu: Ayesha is عائشہ, "
          + "Fatima is فاطمہ, Muhammad is محمد, Usman is عثمان, Khadija is خدیجہ. "
          + "Give up to 3 spellings people really use, the most common first; if only one is right, give one. "
          + "For each, \"back\" is the name in English letters."
        : "Translate \"" + clean + "\" into " + lang + " for a T-shirt: short, natural and correct. "
          + "Give up to 3 options, the best first. For each, \"back\" is a literal English translation of that option.";
    List<Option> options = parse(ai.ask(SYSTEM, ask), clean, LATIN.contains(to));
    String known = "name".equals(mode) && "ur".equals(to) ? UR_NAMES.get(clean.toLowerCase(java.util.Locale.ROOT)) : null;
    if (known != null) { // the settled spelling first, whatever the model said
      List<Option> fixed = new ArrayList<>();
      fixed.add(new Option(known, clean.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + clean.substring(1)));
      for (Option o : options) if (!o.text().equals(known) && fixed.size() < 3) fixed.add(o);
      options = fixed;
    }
    if (options.isEmpty()) throw new ApiException(HttpStatus.BAD_GATEWAY, "The translator couldn't do that one. Try different words.");
    return new TranslateResult(options, left);
  }

  /** Counts one translation for today (UTC) and returns how many are left; over the limit answers 429. */
  int use(UUID userId) {
    String key = userId + "@" + LocalDate.now(clock);
    int n = today.merge(key, 1, Integer::sum);
    if (today.size() > 5000) today.keySet().removeIf(k -> !k.endsWith("@" + LocalDate.now(clock))); // forget other days
    if (n > daily) {
      today.merge(key, -1, Integer::sum);
      throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "That's " + daily + " translations today. More tomorrow.");
    }
    return daily - n;
  }

  /** Reads the model's options, skipping anything empty, too long, repeated or just the English typed back. */
  List<Option> parse(String reply, String typed, boolean latin) {
    int a = reply.indexOf('{'), b = reply.lastIndexOf('}');
    if (a < 0 || b <= a) return List.of();
    List<Option> out = new ArrayList<>();
    LinkedHashSet<String> seen = new LinkedHashSet<>();
    try {
      JsonNode list = json.readTree(reply.substring(a, b + 1)).path("options");
      for (JsonNode o : list) {
        String t = o.path("text").asText("").strip(), back = o.path("back").asText("").strip();
        if (t.isEmpty() || t.length() > 60 || !latin && t.equalsIgnoreCase(typed) || !seen.add(t)) continue;
        out.add(new Option(t, back.length() > 80 ? back.substring(0, 80) : back));
        if (out.size() == 3) break;
      }
    } catch (Exception e) {
      return List.of();
    }
    return out;
  }
}
