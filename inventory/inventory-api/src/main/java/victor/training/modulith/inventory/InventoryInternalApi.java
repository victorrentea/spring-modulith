package victor.training.modulith.inventory;

public interface InventoryInternalApi {
  int getStock(long productId);

  void reserveStock(StockReservationRequestIDto reservationRequest);

  void confirmReservation(long orderId);

  void cancelReservation(Long orderId);
}
