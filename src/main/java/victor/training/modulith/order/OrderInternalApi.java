package victor.training.modulith.order;

// order no longer calls payment: the saga module on top orchestrates both
public interface OrderInternalApi {
  record PlacedOrder(long orderId, double total) {
  }

  PlacedOrder placeOrder(PlaceOrderRequest request);

  void setPaid(long orderId, boolean ok);
}
