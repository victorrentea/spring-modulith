package victor.training.modulith.shared.api.order;

// SPI (Service Provider Interface): order declares what it needs from a payment provider,
// and the payment module implements it => payment -> order, never order -> payment (no cycle)
public interface PaymentProvider {
  String generatePaymentUrl(long orderId, double total);
}
