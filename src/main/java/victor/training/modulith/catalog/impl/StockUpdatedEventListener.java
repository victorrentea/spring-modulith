package victor.training.modulith.catalog.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import victor.training.modulith.inventory.StockUpdatedEvent;

// Option B: replicate in catalog the bit of inventory data we need to search by
@Slf4j
@Component
@RequiredArgsConstructor
public class StockUpdatedEventListener {
  private final ProductRepo productRepo;

  @EventListener // synchronous, in the publisher's transaction
  public void onStockUpdated(StockUpdatedEvent event) {
    log.info("Replicating {}", event);
    Product product = productRepo.findById(event.productId()).orElseThrow();
    product.inStock(event.newStock() > 0);
    productRepo.save(product);
  }
}
