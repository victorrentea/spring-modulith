package victor.training.modulith.inventory;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import victor.training.modulith.inventory.model.Stock;
import victor.training.modulith.inventory.repo.StockRepo;
import victor.training.modulith.inventory.repo.StockReservationRepo;
import victor.training.modulith.inventory.service.StockService;

@Service
@RequiredArgsConstructor
public class InventoryInternalApi {
    private final StockService stockService;
    private final StockRepo stockRepo;
    private final StockReservationRepo stockReservationRepo;

    public int getStock(long productId) {
        // it's clear this guy didn't grow up here
        // You forgot to subtract all the pending reservations that we had for this product ID.
        // Someone that is unaware of all the implementation details of my module might push the wrong code, the wrong design. And that's why for the complex domains you need component teams, while for the simple domains, feature teams are preferable.

//        int reserved = stockReservationRepo.getStockReservationsByProductId(productId)
//                .stream()
//                .mapToInt(r -> r.items())
//                .sum();
        return stockRepo.findByProductId(productId).map(Stock::items).orElse(0) /*- reserved*/;
    }

    public void reserveStock(StockReservationRequestIDto reservationRequest) {
        stockService.reserveStock(reservationRequest.orderId(), reservationRequest.items());
    }

    public void confirmReservation(long orderId) {
        stockService.confirmReservation(orderId);
    }

    public void cancelReservation(Long orderId) {
        stockService.cancelReservation(orderId);
    }
}
