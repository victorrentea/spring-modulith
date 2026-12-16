package victor.training.modulith.order;

public interface OrderInternalApi {
  void setPaid(long orderId, boolean ok);
}
