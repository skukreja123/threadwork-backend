package com.threadwork.service;
import com.threadwork.dto.WaitlistDtos.*;
import com.threadwork.exception.ApiException;
import com.threadwork.model.WaitlistEntry;
import com.threadwork.repository.WaitlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
/**
 * The Founding 100: anyone can sign up with an email or a WhatsApp number. The first {@code spots} people get their
 * first month of Pro free at launch (the admin grants it); later sign-ups still join the list.
 */
@Service @RequiredArgsConstructor
public class WaitlistService {
  static final Set<String> WANTS = Set.of("name", "society", "own", "other");
  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
  private final WaitlistRepository list;
  @Value("${app.founding-spots:100}") int spots = 100;

  /** An email in lower case, or a phone number as +country digits (Pakistani 03xx… becomes +923xx…). Null if neither. */
  static String normalise(String raw) {
    String c = raw == null ? "" : raw.trim();
    if (c.contains("@")) {
      c = c.toLowerCase(Locale.ROOT);
      return EMAIL.matcher(c).matches() ? c : null;
    }
    boolean plus = c.startsWith("+");
    String d = c.replaceAll("[\\s\\-().]", "");
    if (plus) d = d.substring(1);
    if (!d.matches("\\d{10,15}")) return null;
    if (d.startsWith("00")) return "+" + d.substring(2);
    if (!plus && d.length() == 11 && d.startsWith("03")) return "+92" + d.substring(1);
    if (!plus && d.length() == 12 && d.startsWith("92")) return "+" + d;
    return plus ? "+" + d : d;
  }

  public Count count() { return new Count(list.count(), spots); }

  @Transactional
  public JoinResult join(JoinRequest r) {
    String contact = normalise(r.contact());
    if (contact == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Enter an email address or a WhatsApp number.");
    String wants = r.wants() == null ? "" : r.wants().trim();
    if (!WANTS.contains(wants)) throw new ApiException(HttpStatus.BAD_REQUEST, "Choose what you'd make.");
    if (r.website() != null && !r.website().isBlank()) { // a bot filled the hidden field: answer as if it worked
      long n = list.count();
      return new JoinResult(n + 1, n < spots, false, n, spots);
    }
    var had = list.findByContact(contact);
    if (had.isPresent()) return result(had.get(), true);
    WaitlistEntry e = new WaitlistEntry();
    e.setName(r.name().trim());
    e.setContact(contact);
    e.setWants(wants);
    String soc = r.society() == null ? "" : r.society().trim();
    e.setSociety("society".equals(wants) && !soc.isEmpty() ? soc : null);
    try {
      e = list.saveAndFlush(e);
    } catch (DataIntegrityViolationException twice) { // the same person, sent twice at once
      return list.findByContact(contact).map(x -> result(x, true)).orElseThrow(() -> twice);
    }
    return result(e, false);
  }

  private JoinResult result(WaitlistEntry e, boolean already) {
    long place = list.countByIdLessThanEqual(e.getId());
    return new JoinResult(place, place <= spots, already, list.count(), spots);
  }

  @Transactional(readOnly = true)
  public List<WaitlistView> all() {
    List<WaitlistView> out = new ArrayList<>();
    long place = 0;
    for (WaitlistEntry e : list.findAllByOrderByIdAsc()) {
      place++;
      out.add(new WaitlistView(place, e.getId(), e.getName(), e.getContact(),
          e.getContact().contains("@") ? "email" : "whatsapp", e.getWants(), e.getSociety(), place <= spots, e.getCreatedAt()));
    }
    return out;
  }
}
