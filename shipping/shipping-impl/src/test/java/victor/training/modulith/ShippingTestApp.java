package victor.training.modulith;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.openfeign.EnableFeignClients;

// @ApplicationModuleTest needs a @SpringBootApplication in a parent package.
// The real one (ModulithApp) lives in the 'app' Maven module, which this module can't depend on.
@SpringBootApplication
@EnableFeignClients
@ConfigurationPropertiesScan
public class ShippingTestApp {
}
