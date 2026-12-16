package victor.training.modulith.order;

import jakarta.validation.constraints.NotEmpty;
import victor.training.modulith.shared.LineItem;

import java.util.List;

public record PlaceOrderRequest(
    @NotEmpty String customerId,
    @NotEmpty List<LineItem> items,
    @NotEmpty String shippingAddress) {
}
