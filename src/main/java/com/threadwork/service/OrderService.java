package com.threadwork.service;
import com.threadwork.dto.OrderDtos.*;
import com.threadwork.exception.ApiException;
import com.threadwork.model.CustomerOrder;
import com.threadwork.model.OrderDesign;
import com.threadwork.model.Product;
import com.threadwork.repository.CustomerOrderRepository;
import com.threadwork.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
@Service @RequiredArgsConstructor
public class OrderService {
  private static final int FULL_SLEEVE_EXTRA = 300, EMBROIDERY_EXTRA = 400;
  private static final int DESIGN_MAX_BYTES = 8 * 1024 * 1024, MAX_PER_SIDE = 6;
  private final CustomerOrderRepository orders; private final ProductRepository products; private final FileStorageService storage;
  private final com.threadwork.repository.SavedDesignRepository savedDesigns;
  @org.springframework.beans.factory.annotation.Autowired(required = false) private ShopCache cache;

  /** The price is always recalculated here. The browser's total is never trusted. */
  @Transactional public CreateOrderResponse create(UUID userId, CreateOrderRequest r) {
    Product p = products.findById(r.productId()).filter(Product::isActive)
      .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "This product is not available"));
    for (String side : List.of("front", "back"))
      if (r.designs().stream().filter(d -> side.equals(d.side())).count() > MAX_PER_SIDE)
        throw new ApiException(HttpStatus.BAD_REQUEST, "At most " + MAX_PER_SIDE + " pictures per side");
    checkSizes(r.size(), r.qty());
    // sleeveless is made only as a t-shirt, a women's top or the crop tank (only ever sleeveless); full sleeves only where the product offers them
    if ("none".equals(r.sleeve()) && !List.of("tee", "wtop", "crop").contains(p.getBase()))
      throw new ApiException(HttpStatus.BAD_REQUEST, "This product is not made sleeveless");
    if ("crop".equals(p.getBase()) && !"none".equals(r.sleeve()))
      throw new ApiException(HttpStatus.BAD_REQUEST, "The crop tank is made sleeveless only");
    if ("full".equals(r.sleeve()) && !p.isSleeves() && !"hoodie".equals(p.getBase()))
      throw new ApiException(HttpStatus.BAD_REQUEST, "This product is not made with full sleeves");
    int embroidered = (int) r.designs().stream().filter(d -> "embroidery".equals(d.method())).count();
    int unit = p.getPrice() + ("full".equals(r.sleeve()) && p.isSleeves() ? FULL_SLEEVE_EXTRA : 0) + embroidered * EMBROIDERY_EXTRA;

    CustomerOrder o = new CustomerOrder();
    o.setCode(newCode()); o.setUserId(userId); o.setProductId(p.getId()); o.setProductName(p.getName()); o.setProductBase(p.getBase()); o.setProductImageUrl(p.getImageUrl());
    o.setColor(r.color()); o.setSleeve(r.sleeve()); o.setSize(r.size()); o.setQty(r.qty()); o.setTotal(unit * r.qty());
    o.setCustomerName(r.customer().name().trim()); o.setCustomerPhone(r.customer().phone().trim());
    o.setCustomerAddress(r.customer().address().trim()); o.setCustomerNote(r.customer().note());
    int position = 0;   // the order pictures were layered in, bottom to top
    for (DesignRequest d : r.designs()) {
      OrderDesign od = new OrderDesign();
      od.setPosition(position++);
      od.setOrder(o); od.setSide(d.side()); od.setZone(d.zone()); od.setMethod(d.method());
      od.setX(d.x()); od.setY(d.y()); od.setSize(d.size()); od.setImageUrl(storage.orderImage(d.imageUrl(), DESIGN_MAX_BYTES)); od.setPreviewUrl(storage.orderImage(d.previewUrl(), DESIGN_MAX_BYTES)); od.setPhotoX(d.photoX()); od.setPhotoY(d.photoY());
      o.getDesigns().add(od);
    }
    o.setDesignId(r.designId() != null && savedDesigns.existsById(r.designId()) ? r.designId() : null);
    orders.save(o);
    if (o.getDesignId() != null) { savedDesigns.countUse(o.getDesignId()); ShopCache.clear(cache, ShopCache.GALLERY); }   // the gallery shows the most ordered first
    return new CreateOrderResponse(o.getCode(), o.getTotal());
  }
  @Transactional(readOnly = true) public List<OrderView> mine(UUID userId) { return orders.findByUserIdOrderByCreatedAtDesc(userId).stream().map(OrderView::from).toList(); }
  @Transactional(readOnly = true) public List<OrderView> all() { return orders.findAllByOrderByCreatedAtDesc().stream().map(OrderView::from).toList(); }
  @Transactional public OrderView updateStatus(UUID id, String status) {
    CustomerOrder o = orders.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
    o.setStatus(status);
    return OrderView.from(o);
  }
  private static final java.util.Set<String> SIZES = java.util.Set.of("XS", "S", "M", "L", "XL", "XXL", "3XL");
  /**
   * The size is one size ("M") for the whole quantity, or a mix written as "S:2, M:5" whose counts must add up to
   * the quantity, so the workshop knows exactly what to cut.
   */
  static void checkSizes(String size, int qty) {
    String s = size.trim();
    if (!s.contains(":")) {
      if (!SIZES.contains(s)) throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown size: " + s);
      return;
    }
    int total = 0;
    java.util.Set<String> seen = new java.util.HashSet<>();
    for (String part : s.split(",")) {
      String[] kv = part.trim().split(":");
      if (kv.length != 2 || !SIZES.contains(kv[0].trim()) || !seen.add(kv[0].trim()))
        throw new ApiException(HttpStatus.BAD_REQUEST, "Sizes must look like S:2, M:5");
      int n;
      try { n = Integer.parseInt(kv[1].trim()); } catch (NumberFormatException e) { n = -1; }
      if (n < 1) throw new ApiException(HttpStatus.BAD_REQUEST, "Each size needs at least one piece");
      total += n;
    }
    if (total != qty) throw new ApiException(HttpStatus.BAD_REQUEST, "The pieces per size add up to " + total + ", not " + qty);
  }
  /** A new order number, NQ- (Naqsh) and six digits. Orders from before the rename keep their TW- numbers. */
  private String newCode() {
    String code;
    do { code = "NQ-" + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000)); } while (orders.existsByCode(code));
    return code;
  }
}
