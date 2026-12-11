package victor.training.modulith.order;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import victor.training.modulith.order.impl.OrderPaymentService;

@Service
@RequiredArgsConstructor
public class OrderInternalApi {
  private final OrderPaymentService orderPaymentService;

  public void paymentCompleted(long orderId, boolean ok) {
    orderPaymentService.paymentCompleted(orderId, ok);
  }
}
