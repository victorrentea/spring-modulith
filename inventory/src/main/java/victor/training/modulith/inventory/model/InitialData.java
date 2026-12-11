package victor.training.modulith.inventory.model;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import victor.training.modulith.shared.api.inventory.StockUpdatedEvent;
import victor.training.modulith.inventory.repo.StockRepo;

@Component
@RequiredArgsConstructor
public class InitialData {
  private final StockRepo stockRepo;
  private final ApplicationEventPublisher applicationEventPublisher;

  @EventListener(ApplicationStartedEvent.class)
  @Transactional // without a transaction, the @ApplicationModuleListener would never fire
  void initialData() {
    Stock stock = stockRepo.save(new Stock()
        .productId(1L)
        .add(100));
    applicationEventPublisher.publishEvent(new StockUpdatedEvent(stock.productId(), stock.items()));
  }
}
