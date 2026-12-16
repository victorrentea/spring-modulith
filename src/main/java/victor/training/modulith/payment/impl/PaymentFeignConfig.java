package victor.training.modulith.payment.impl;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

// each module enables only its own Feign clients, so a module test
// (@ApplicationModuleTest) doesn't need the HTTP clients of other modules
@Configuration
@EnableFeignClients(clients = PaymentGatewayClient.class)
public class PaymentFeignConfig {
}
