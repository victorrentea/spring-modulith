package victor.training.modulith.payment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.PublishedEvents;
import victor.training.modulith.payment.impl.PaymentGatewayClient;
import victor.training.modulith.payment.impl.PaymentGatewayWebHookApi;

import static org.assertj.core.api.Assertions.assertThat;

@ApplicationModuleTest // boots ONLY the payment module: proves it no longer needs order
public class PaymentMTest {
  @MockBean
  PaymentGatewayClient paymentGatewayClient;
  @Autowired
  PaymentGatewayWebHookApi sut;

  @Test
  void callback(PublishedEvents publishedEvents) {
    sut.confirmPayment(1L, true);

    assertThat(publishedEvents.ofType(PaymentResultEvent.class))
        .containsExactly(new PaymentResultEvent(1L, true));
  }
}
