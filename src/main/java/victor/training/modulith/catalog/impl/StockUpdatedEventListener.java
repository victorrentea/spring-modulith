package victor.training.modulith.catalog.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import victor.training.modulith.inventory.StockUpdatedEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class StockUpdatedEventListener {
  private final ProductRepo productRepo;

  // DIY message queue in our own DB = Spring Modulith's Event Publication Registry:
  // - inventory's publishEvent() INSERTs a row in EVENT_PUBLICATION, in inventory's transaction
  // - after that transaction commits, this listener runs (async, in a NEW transaction)
  // - success ⇒ the row gets a COMPLETION_DATE; failure ⇒ it stays incomplete, and is
  //   retried on a schedule (IncompleteEventsRetrier) and at restart (application.yaml)
  // ⇒ inventory never fails because of catalog; catalog's copy is eventually consistent
  // C# analogy: a MassTransit consumer fed by the transactional outbox (EF Core outbox),
  //   or Hangfire jobs enqueued in the same DB transaction
  @ApplicationModuleListener
  public void onStockUpdated(StockUpdatedEvent event) {
    Product product = productRepo.findById(event.productId()).orElseThrow();
    product.inStock(event.newStock() > 0);
    productRepo.save(product);
    log.info("Product {} inStock={}", product.id(), product.inStock());
  }
}
