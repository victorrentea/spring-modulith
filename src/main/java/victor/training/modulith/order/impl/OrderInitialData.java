package victor.training.modulith.order.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import victor.training.modulith.payment.PaymentResultSpi;
import victor.training.modulith.shared.LineItem;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
@Profile("local")
public class OrderInitialData {
  private final PlaceOrderApi placeOrderApi;
  private final PaymentResultSpi paymentResultSpi;

  @EventListener(ApplicationStartedEvent.class)
  void initialData() {
    CompletableFuture.runAsync(() -> {
      try {
        var placeOrderRequest = new PlaceOrderApi.PlaceOrderRequest(
            "margareta",
            List.of(new LineItem(1L, 1)),
            "K2");
        placeOrderApi.placeOrder(placeOrderRequest);
        log.info("Placed Initial Order");
        paymentResultSpi.onPaymentResult(1L, true); // as if the gateway confirmed the payment
        log.info("Paid Initial Order");
      } catch (Exception e) {
        log.error("Error while placing initial order", e);
      }
    }, CompletableFuture.delayedExecutor(500, TimeUnit.MILLISECONDS));
  }
}
