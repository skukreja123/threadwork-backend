package com.threadwork.service;
import com.threadwork.dto.PickDtos.*;
import com.threadwork.exception.ApiException;
import com.threadwork.model.Pick;
import com.threadwork.repository.PickRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
/** Popular picks in the studio: the shown ones for everyone, all of them for the admin. */
@Service @RequiredArgsConstructor
public class PickService {
  private final PickRepository picks;
  @Autowired(required = false) private ShopCache cache;
  @Transactional(readOnly = true) public List<PickView> shown() {
    return ShopCache.through(cache, ShopCache.PICKS, () -> picks.findByActiveTrueOrderByPositionAscCreatedAtAsc().stream().map(PickView::from).toList());
  }
  @Transactional(readOnly = true) public List<PickView> all() {
    return picks.findAllByOrderByPositionAscCreatedAtAsc().stream().map(PickView::from).toList();
  }
  @Transactional public PickView create(PickRequest r) {
    changed();
    Pick p = new Pick();
    fill(p, r);
    p.setPosition(picks.maxPosition() + 10); // new picks go last
    return PickView.from(picks.save(p));
  }
  @Transactional public PickView update(UUID id, PickRequest r) {
    changed();
    Pick p = find(id);
    fill(p, r);
    return PickView.from(picks.save(p));
  }
  /** Swaps a pick with its neighbour in the same topic. */
  @Transactional public List<PickView> move(UUID id, int by) {
    changed();
    Pick p = find(id);
    List<Pick> same = picks.findAllByOrderByPositionAscCreatedAtAsc().stream().filter(x -> x.getTopic().equals(p.getTopic())).toList();
    int i = same.indexOf(p), j = i + by;
    if (j >= 0 && j < same.size()) {
      Pick q = same.get(j);
      int a = p.getPosition(), b = q.getPosition();
      if (a == b) b = a + by; // equal positions: separate them
      p.setPosition(b); q.setPosition(a);
      picks.save(p); picks.save(q);
    }
    return all();
  }
  @Transactional public void delete(UUID id) { changed(); picks.delete(find(id)); }
  private void changed() { ShopCache.clear(cache, ShopCache.PICKS); }
  private void fill(Pick p, PickRequest r) {
    p.setName(r.name().trim());
    p.setTopic(r.topic());
    p.setKind(r.kind());
    p.setImageUrl(r.imageUrl());
    p.setDarkImageUrl(r.darkImageUrl() == null || r.darkImageUrl().isBlank() ? null : r.darkImageUrl());
    if (r.active() != null) p.setActive(r.active());
  }
  private Pick find(UUID id) { return picks.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That pick no longer exists")); }
}
