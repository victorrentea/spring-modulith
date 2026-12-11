package victor.training.modulith.shared.api.order;

public interface OrderInternalApi {
  void paymentCompleted(long orderId, boolean ok);
}
