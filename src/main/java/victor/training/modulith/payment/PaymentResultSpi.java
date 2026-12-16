package victor.training.modulith.payment;

// SPI = Service Provider Interface: payment DEFINES what it needs, another module IMPLEMENTS it.
// Dependency Inversion: at runtime payment calls order, but at compile time only order -> payment
public interface PaymentResultSpi {
  void onPaymentResult(long orderId, boolean ok);
}
