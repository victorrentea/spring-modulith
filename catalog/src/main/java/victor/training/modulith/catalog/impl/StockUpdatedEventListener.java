package victor.training.modulith.catalog.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import victor.training.modulith.shared.api.inventory.StockUpdatedEvent;

// Option B: replicate in catalog the bit of inventory data we need to search by
@Slf4j
@Component
@RequiredArgsConstructor
public class StockUpdatedEventListener {
  private final ProductRepo productRepo;

  // TEMPORARILY disabled, to prove Option A (join StockView) works alone
//  @ApplicationModuleListener // = @Async @Transactional(REQUIRES_NEW) @TransactionalEventListener(AFTER_COMMIT)
  // the event is saved in EVENT_PUBLICATION table (outbox) in the publisher's transaction,
  // and marked completed only when this method succeeds => an incomplete one can be republished
  public void onStockUpdated(StockUpdatedEvent event) {
    log.info("Replicating {}", event);
    Product product = productRepo.findById(event.productId()).orElseThrow();
    product.inStock(event.newStock() > 0);
    productRepo.save(product);
  }
}
