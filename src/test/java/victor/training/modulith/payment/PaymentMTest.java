package victor.training.modulith.payment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.modulith.test.ApplicationModuleTest;
import victor.training.modulith.order.OrderInternalApi;
import victor.training.modulith.payment.impl.PaymentGatewayClient;
import victor.training.modulith.payment.impl.PaymentGatewayWebHookApi;

import static org.mockito.Mockito.verify;

@ApplicationModuleTest // boots ONLY the payment module
public class PaymentMTest {
  @MockBean
  PaymentGatewayClient paymentGatewayClient;
  @MockBean
  OrderInternalApi orderInternalApi; // its implementation lives in order, not loaded here
  @Autowired
  PaymentGatewayWebHookApi sut;

  @Test
  void callback() {
    sut.confirmPayment(1L, true);

    verify(orderInternalApi).setPaid(1L, true);
  }
}
