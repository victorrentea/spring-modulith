package victor.training.modulith.shipping.out.infra;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

// each module enables only its own Feign clients, so a module test
// (@ApplicationModuleTest) doesn't need the HTTP clients of other modules
@Configuration
@EnableFeignClients(clients = ShippingProviderClient.class)
public class ShippingFeignConfig {
}
