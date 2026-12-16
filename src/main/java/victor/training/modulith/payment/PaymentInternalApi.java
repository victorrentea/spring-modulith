package victor.training.modulith.payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import victor.training.modulith.payment.impl.PaymentGatewayClient;

@Slf4j
@Service
@RequiredArgsConstructor
// the ONLY door into payment (+ PaymentResultSpi, the way out); everything else is hidden in payment.impl
public class PaymentInternalApi {
  private final PaymentGatewayClient paymentGatewayClient;

  public String generatePaymentUrl(long orderId, double total) {
    log.info("Request payment url for order id: {}", orderId);
    String gatewayUrl = paymentGatewayClient.generatePaymentLink("order/" + orderId + "/payment-accepted", total, "modulith-app");
    return gatewayUrl + "&orderId=" + orderId;
  }
}
