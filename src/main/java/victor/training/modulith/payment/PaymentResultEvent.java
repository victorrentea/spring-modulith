package victor.training.modulith.payment;

// payment tells the world "I got the money (or not)" - it doesn't care who listens.
// order listens => payment no longer depends on order => no more cycle
public record PaymentResultEvent(long orderId, boolean ok) {
}
