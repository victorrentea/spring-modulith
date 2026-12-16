package victor.training.modulith.catalog.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import victor.training.modulith.inventory.StockUpdatedEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class StockUpdatedEventListener {
  private final ProductRepo productRepo;

  // in-memory, in-thread, in-tx: runs inside inventory's transaction, before it commits
  // ⇒ the replica can't drift, but a failure here rolls back inventory's change too
  // C# analogy: a MediatR INotificationHandler<StockUpdatedEvent>.Handle(), run by
  //   `await mediator.Publish(new StockUpdatedEvent(...))` in-process, sequentially,
  //   inside the same DbContext transaction/TransactionScope as the publisher.
  //   (plain C# `event` + delegates is the same idea, without DI)
  //   ≠ @ApplicationModuleListener ≈ MassTransit consumer fed from an outbox, after commit
  @EventListener
  public void onStockUpdated(StockUpdatedEvent event) {
    Product product = productRepo.findById(event.productId()).orElseThrow();
    product.inStock(event.newStock() > 0);
    productRepo.save(product);
    log.info("Product {} inStock={}", product.id(), product.inStock());
  }
}
