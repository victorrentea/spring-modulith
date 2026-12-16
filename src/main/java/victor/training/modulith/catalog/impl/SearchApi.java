package victor.training.modulith.catalog.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class SearchApi {
  private final ProductRepo productRepo;

  public record ProductSearchCriteria(String name, String description) { }

  public record ProductSearchResult(long id, String name) {  }

  @GetMapping("catalog/search")
  public List<ProductSearchResult> search(
          @RequestParam ProductSearchCriteria criteria,
          @RequestParam(required = false) PageRequest pageRequest) {
    // 1) JOIN the other schema's VIEW (never TABLE - too) ⭐ CONSISTENCY
      // a VIEW in the inventory schema for the inventory team to preseve some kind of ownership on the actual table styudcutre
    // 2) REPLICATE THEIR data in MY SCHEMA (cleaner)
    // 3) 3rd data storage taht 'flattens the data' ⇒ elastic search
    return productRepo.searchJoinView(criteria.name, criteria.description, pageRequest)
            .stream()
            .map(e -> new ProductSearchResult(e.id(), e.name()))
            .toList();
  }
}
