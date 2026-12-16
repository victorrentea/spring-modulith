package victor.training.modulith.payment.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import victor.training.modulith.order.OrderInternalApi;

// Webhook = HTTP call back to me from a third party (Stripe, PayPal): "I got the money".
// payment -> order is fine now: order no longer calls payment (the api orchestrator does), so no cycle.
@RestController
@RequiredArgsConstructor
public class PaymentGatewayWebHookApi {
  private final OrderInternalApi orderInternalApi;

  @PutMapping("payment/{orderId}/status")
  public String confirmPayment(@PathVariable long orderId, @RequestBody boolean ok) {
    orderInternalApi.setPaid(orderId, ok);
    return "Payment callback received";
  }
}
