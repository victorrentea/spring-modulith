package victor.training.modulith.catalog.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import victor.training.modulith.shared.api.inventory.InventoryInternalApi;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class SearchApi {
  private final ProductRepo productRepo;
    private final InventoryInternalApi inventoryInternalApi;

    public record ProductSearchCriteria(String name, String description) { }

  public record ProductSearchResult(long id, String name) {  }

  @GetMapping("catalog/search")
  public List<ProductSearchResult> search(
      @RequestParam ProductSearchCriteria criteria,
      @RequestParam(required = false) PageRequest pageRequest) {
    // only return items which are currently in stock
    // Option A) JOIN VIEW OF ANOTHER SCHEMA☢️💩
    //  for a long-lived modular monolith
    // ✅ ProductRepo.searchJoinView joins StockView, a read-only view published by inventory as part of its API

    // Option B) REPLICATION if you plan to eject microservices(separate DB) soon
    // We will replicate the stock onto my side, so I don't have to hit them when I need to filter by whether I have stock or not.
    // (Product.inStock is updated by StockUpdatedEventListener; ProductRepo.search filters on it)

    return productRepo.searchJoinView(criteria.name, criteria.description, pageRequest) // Option A
//  return productRepo.search(criteria.name, criteria.description, pageRequest) // Option B
        .stream()
//❌    .filter(p->inventoryInternalApi.getStock(p.id()) > 0) // N+1 Query disaster vs DB(here),API(ms)
        .map(e -> new ProductSearchResult(e.id(), e.name()))
        .toList();
  }
}
