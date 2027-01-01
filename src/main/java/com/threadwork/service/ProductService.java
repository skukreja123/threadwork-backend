package com.threadwork.service;
import com.threadwork.dto.ProductDtos.*;
import com.threadwork.exception.ApiException;
import com.threadwork.model.Product;
import com.threadwork.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class ProductService {
  private final ProductRepository products;
  @Autowired(required = false) private ShopCache cache;
  @Transactional(readOnly = true) public List<ProductView> listActive() {
    return ShopCache.through(cache, ShopCache.PRODUCTS, () -> products.findByActiveTrueOrderByCreatedAtAsc().stream().map(ProductView::from).toList());
  }
  @Transactional(readOnly = true) public List<ProductView> listAll() { return products.findAllByOrderByCreatedAtAsc().stream().map(ProductView::from).toList(); }
  @Transactional public ProductView create(ProductRequest r) { changed(); Product p = new Product(); apply(p, r); return ProductView.from(products.save(p)); }
  @Transactional public ProductView update(UUID id, ProductRequest r) { changed(); Product p = find(id); apply(p, r); return ProductView.from(p); }
  @Transactional public void delete(UUID id) { changed(); products.delete(find(id)); }
  // the gallery only shows designs on products in the shop, so it changes too
  private void changed() { ShopCache.clear(cache, ShopCache.PRODUCTS, ShopCache.GALLERY); }
  private Product find(UUID id) { return products.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found")); }
  private void apply(Product p, ProductRequest r) {
    p.setName(r.name().trim()); p.setSection(r.section()); p.setBase(r.base()); p.setPrice(r.price()); p.setColor(r.color());
    p.setSleeves(r.sleeves() && !r.base().equals("hoodie") && !r.base().equals("crop"));   // hoodie: always full; crop tank: never
    p.setActive(r.active() == null || r.active());
    p.setImageUrl(uploadPath(r.imageUrl()));
    p.setBackImageUrl(uploadPath(r.backImageUrl()));
  }
  private String uploadPath(String value) {
    String path = value == null || value.isBlank() ? null : value.trim();
    if (path != null && !path.startsWith("/uploads/"))
      throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid image");   // only images uploaded through this API
    return path;
  }
}
