package com.threadwork.service;

import com.threadwork.exception.ApiException;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The size mix on an order: one size, or sizes with counts that add up to the quantity. */
class OrderSizesTest {
  @Test void oneSizeForTheWholeOrder() { assertThatCode(() -> OrderService.checkSizes("M", 3)).doesNotThrowAnyException(); }
  @Test void aMixThatAddsUp() { assertThatCode(() -> OrderService.checkSizes("S:2, M:5, L:3", 10)).doesNotThrowAnyException(); }
  @Test void aMixThatDoesNotAddUp() { assertThatThrownBy(() -> OrderService.checkSizes("S:2, M:5", 6)).isInstanceOf(ApiException.class).hasMessageContaining("add up to 7"); }
  @Test void unknownSize() { assertThatThrownBy(() -> OrderService.checkSizes("Q", 1)).isInstanceOf(ApiException.class); }
  @Test void sizeListedTwice() { assertThatThrownBy(() -> OrderService.checkSizes("S:1, S:2", 3)).isInstanceOf(ApiException.class); }
  @Test void zeroPieces() { assertThatThrownBy(() -> OrderService.checkSizes("M:0", 0)).isInstanceOf(ApiException.class); }
  @Test void notANumber() { assertThatThrownBy(() -> OrderService.checkSizes("M:x", 1)).isInstanceOf(ApiException.class); }
}
