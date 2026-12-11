package victor.training.modulith.order;

public interface OrderInternalApi {
  void paymentCompleted(long orderId, boolean ok);
}
