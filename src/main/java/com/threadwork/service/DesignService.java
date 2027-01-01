package com.threadwork.service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.threadwork.dto.DesignDtos.*;
import com.threadwork.exception.ApiException;
import com.threadwork.model.Product;
import com.threadwork.model.Role;
import com.threadwork.model.SavedDesign;
import com.threadwork.repository.ProductRepository;
import com.threadwork.repository.SavedDesignRepository;
import com.threadwork.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Saved designs and the gallery of ready designs.
 * - Anyone logged in saves their own designs (private) and can ask for one to be published (pending).
 * - Staff and admins publish straight away; their designs are marked official (made by the shop).
 * - An admin approves or rejects what customers send. Changing a published design sends it back for approval,
 *   unless an admin changes it.
 * Pictures arrive as data URLs and are checked and saved as files, like order pictures.
 */
@Service @RequiredArgsConstructor
public class DesignService {
  private static final int MAX_PER_SIDE = 6, MAX_PER_USER = 100, PICTURE_MAX = 8 * 1024 * 1024, DATA_MAX = 40_000;
  private final SavedDesignRepository designs;
  private final ProductRepository products;
  private final FileStorageService storage;
  private final PlanService plans;
  private final ObjectMapper json = new ObjectMapper();
  @org.springframework.beans.factory.annotation.Autowired(required = false) private ShopCache cache;
  /** What the gallery is built from: published designs (most ordered first) and the products, kept between visits. */
  private record Published(List<SavedDesign> designs, Map<UUID, Product> products) {}
  private Published published() {
    return ShopCache.through(cache, ShopCache.GALLERY, () -> new Published(List.copyOf(designs.findByStatusOrderByUsesDescUpdatedAtDesc("published")), Map.copyOf(productMap())));
  }
  private void galleryChanged() { ShopCache.clear(cache, ShopCache.GALLERY); }

  private static boolean shop(AuthUser u) { return u != null && (u.role() == Role.admin || u.role() == Role.staff); }
  private static boolean admin(AuthUser u) { return u != null && u.role() == Role.admin; }
  private Map<UUID, Product> productMap() { return products.findAll().stream().collect(Collectors.toMap(Product::getId, Function.identity())); }
  private DesignView view(SavedDesign d, AuthUser u) { return DesignView.from(d, products.findById(d.getProductId()).orElse(null), u == null ? null : u.id()); }
  private SavedDesign find(UUID id) { return designs.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That design no longer exists")); }
  private SavedDesign owned(UUID id, AuthUser u) {
    SavedDesign d = find(id);
    if (!d.getUserId().equals(u.id()) && !admin(u)) throw new ApiException(HttpStatus.FORBIDDEN, "That isn't your design");
    return d;
  }

  /** Public: published designs on products that are in the shop, most ordered first. */
  @Transactional(readOnly = true) public List<DesignView> gallery(String category, UUID productId, AuthUser u) {
    Published pub = published();
    Map<UUID, Product> ps = pub.products();
    return pub.designs().stream()
      .filter(d -> { Product p = ps.get(d.getProductId()); return p != null && p.isActive(); })
      .filter(d -> category == null || category.isBlank() || category.equals(d.getCategory()))
      .filter(d -> productId == null || productId.equals(d.getProductId()))
      .map(d -> DesignView.from(d, ps.get(d.getProductId()), u == null ? null : u.id())).toList();
  }
  /** A published design for anyone; otherwise only its owner and admins. */
  @Transactional(readOnly = true) public DesignView get(UUID id, AuthUser u) {
    SavedDesign d = find(id);
    boolean open = "published".equals(d.getStatus()) || d.isShared() || (u != null && (d.getUserId().equals(u.id()) || admin(u)));
    if (!open) throw new ApiException(HttpStatus.NOT_FOUND, "That design no longer exists");
    return view(d, u);
  }
  @Transactional(readOnly = true) public List<DesignView> mine(AuthUser u) {
    Map<UUID, Product> ps = productMap();
    return designs.findByUserIdOrderByUpdatedAtDesc(u.id()).stream().map(d -> DesignView.from(d, ps.get(d.getProductId()), u.id())).toList();
  }

  @Transactional public DesignView create(SaveDesignRequest r, AuthUser u) {
    if (!shop(u)) plans.checkCanSaveDesign(u.id());   // free 10, Pro 100
    else if (designs.countByUserId(u.id()) >= MAX_PER_USER * 10)
      throw new ApiException(HttpStatus.BAD_REQUEST, "You can keep up to " + MAX_PER_USER * 10 + " designs. Delete one to save another.");
    SavedDesign d = new SavedDesign();
    d.setUserId(u.id());
    d.setOfficial(shop(u));
    fill(d, r);
    return view(designs.save(d), u);
  }
  @Transactional public DesignView update(UUID id, SaveDesignRequest r, AuthUser u) {
    galleryChanged();
    SavedDesign d = owned(id, u);
    fill(d, r);
    // a customer's change to a design others can see is looked at again before it shows
    if (!shop(u) && ("published".equals(d.getStatus()) || "pending".equals(d.getStatus()))) d.setStatus("pending");
    if ("rejected".equals(d.getStatus())) d.setStatus("private");
    return view(designs.save(d), u);
  }
  @Transactional public void delete(UUID id, AuthUser u) { galleryChanged(); designs.delete(owned(id, u)); }

  /** Customers ask (pending); the shop's own staff and admins publish straight away. */
  @Transactional public DesignView publish(UUID id, PublishRequest r, AuthUser u) {
    galleryChanged();
    SavedDesign d = owned(id, u);
    d.setCategory(r.category());
    d.setStatus(shop(u) ? "published" : "pending");
    d.setUpdatedAt(Instant.now());
    return view(designs.save(d), u);
  }
  /** Lets anyone with the link open the design (and see its picture in a link preview), by its owner. */
  @Transactional public DesignView shareLink(UUID id, AuthUser u) {
    SavedDesign d = owned(id, u);
    d.setShared(true);
    return view(designs.save(d), u);
  }
  /** Takes a design out of the gallery (back to private), by its owner. */
  @Transactional public DesignView unpublish(UUID id, AuthUser u) {
    galleryChanged();
    SavedDesign d = owned(id, u);
    d.setStatus("private");
    return view(designs.save(d), u);
  }

  @Transactional(readOnly = true) public List<DesignView> forReview(String status, AuthUser u) {
    Map<UUID, Product> ps = productMap();
    List<SavedDesign> list = status == null || status.isBlank() || "all".equals(status)
      ? designs.findAll().stream().filter(d -> !"private".equals(d.getStatus())).sorted(Comparator.comparing(SavedDesign::getUpdatedAt).reversed()).toList()
      : designs.findByStatusOrderByUpdatedAtDesc(status);
    return list.stream().map(d -> DesignView.from(d, ps.get(d.getProductId()), u.id())).toList();
  }
  @Transactional public DesignView review(UUID id, ReviewRequest r, AuthUser u) {
    galleryChanged();
    SavedDesign d = find(id);
    if (r.status() != null) d.setStatus(r.status());
    if (r.name() != null && !r.name().isBlank()) d.setName(r.name().trim());
    if (r.category() != null) d.setCategory(r.category());
    if ("published".equals(d.getStatus()) && d.getCategory() == null) d.setCategory("Other");
    d.setUpdatedAt(Instant.now());
    return view(designs.save(d), u);
  }

  /**
   * Deletes any design for good (admin). Orders placed from it keep their own copies of the pictures;
   * their link to the design is cleared by the database (ON DELETE SET NULL).
   */
  @Transactional public void remove(UUID id) { galleryChanged(); designs.delete(find(id)); }

  /** Counts an order placed from a published design (the gallery's "most ordered"). */
  public void countUse(UUID id) { if (id != null) { designs.countUse(id); galleryChanged(); } } // the order changes

  private void fill(SavedDesign d, SaveDesignRequest r) {
    Product p = products.findById(r.productId()).orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "This product is not available"));
    d.setProductId(p.getId());
    d.setName(r.name().trim());
    d.setColor(r.color().trim());
    d.setSleeve(r.sleeve());
    d.setData(cleanData(r.data()));
    if (r.preview() != null && !r.preview().isBlank()) d.setPreviewUrl(storage.orderImage(r.preview(), PICTURE_MAX));
    d.setUpdatedAt(Instant.now());
  }

  /** Keeps the two sides' pictures, each checked: a saved picture file, a position, a size, a finish and a spot. */
  private String cleanData(String raw) {
    JsonNode in;
    try { in = json.readTree(raw); } catch (Exception e) { throw new ApiException(HttpStatus.BAD_REQUEST, "The design couldn't be read"); }
    ObjectNode out = json.createObjectNode();
    int count = 0;
    for (String side : List.of("front", "back")) {
      ArrayNode list = out.putArray(side);
      JsonNode src = in.path(side);
      if (!src.isArray()) continue;
      if (src.size() > MAX_PER_SIDE) throw new ApiException(HttpStatus.BAD_REQUEST, "At most " + MAX_PER_SIDE + " pictures per side");
      for (JsonNode l : src) {
        if (!l.isObject() || !l.path("x").isNumber() || !l.path("y").isNumber() || !l.path("size").isNumber())
          throw new ApiException(HttpStatus.BAD_REQUEST, "The design couldn't be read");
        ObjectNode o = ((ObjectNode) l).deepCopy();
        o.put("src", storage.orderImage(l.path("src").asText(), PICTURE_MAX));
        String mode = l.path("mode").asText("print");
        o.put("mode", "embroidery".equals(mode) ? "embroidery" : "print");
        String zone = l.path("zone").asText("");
        o.put("zone", zone.length() > 40 ? zone.substring(0, 40) : zone);
        // nothing else long rides along (pictures are files now, never text)
        List<String> drop = new ArrayList<>();
        o.fields().forEachRemaining(e -> { if (!"src".equals(e.getKey()) && e.getValue().isTextual() && e.getValue().asText().length() > 2000) drop.add(e.getKey()); });
        drop.forEach(o::remove);
        list.add(o);
        count++;
      }
    }
    if (count == 0) throw new ApiException(HttpStatus.BAD_REQUEST, "Add a picture before saving the design");
    String s = out.toString();
    if (s.length() > DATA_MAX) throw new ApiException(HttpStatus.BAD_REQUEST, "This design is too large to save");
    return s;
  }
}
