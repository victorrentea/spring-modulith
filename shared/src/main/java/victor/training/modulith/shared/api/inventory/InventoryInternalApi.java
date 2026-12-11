package victor.training.modulith.shared.api.inventory;

public interface InventoryInternalApi {
  int getStock(long productId);

  void reserveStock(StockReservationRequestIDto reservationRequest);

  void confirmReservation(long orderId);

  void cancelReservation(Long orderId);
}
