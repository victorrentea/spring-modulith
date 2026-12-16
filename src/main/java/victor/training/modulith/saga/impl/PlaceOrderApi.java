package victor.training.modulith.saga.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import victor.training.modulith.order.OrderInternalApi;
import victor.training.modulith.order.OrderInternalApi.PlacedOrder;
import victor.training.modulith.order.PlaceOrderRequest;
import victor.training.modulith.payment.PaymentInternalApi;

// Orchestrator: the entry point moved ABOVE order and payment, so neither calls the other
@RestController
@RequiredArgsConstructor
public class PlaceOrderApi {
  private final OrderInternalApi orderInternalApi;
  private final PaymentInternalApi paymentInternalApi;
// orchestrator
  
  @PostMapping("order")
  public String placeOrder(@RequestBody @Validated PlaceOrderRequest request) {
    PlacedOrder order = orderInternalApi.placeOrder(request); // 1) order, your turn
    return paymentInternalApi.generatePaymentUrl(order.orderId(), order.total()); // 2) payment, your turn
  }
}
