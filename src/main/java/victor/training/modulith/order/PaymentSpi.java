package victor.training.modulith.order;

// SPI = Service Provider Interface: order DEFINES what it needs, another module IMPLEMENTS it.
// Dependency Inversion: at runtime order calls payment, but at compile time only payment -> order
// => one day, a new payment method = a new implementation, without touching order
public interface PaymentSpi {
  String generatePaymentUrl(long orderId, double total);
}
