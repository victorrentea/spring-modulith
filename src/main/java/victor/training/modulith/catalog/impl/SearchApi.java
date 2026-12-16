package victor.training.modulith.catalog.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import victor.training.modulith.inventory.InventoryInternalApi;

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
    // 1) JOIN the other schema's VIEW (never TABLE - too) ⭐ CONSISTENCY
      // a VIEW in the inventory schema for the inventory team to preseve some kind of ownership on the actual table styudcutre
      // 🙁 Most architects hate this joining of views because it tends to quickly degenerate into others selecting from my views rather than calling my APIs. They tend to be overused, abused. People used to querying will not even knock on the door. They'll directly go to the view.
      //    guarded by an intengration test
      //   ⚠️remember Bezos - you're fired
      // 🙁 The moment the queries of one module start depending on the existence of a construct in another schema, that means, one, that your
      // 1 incremental scripts that build up the database can't be decoupled chains of scripts per module. In other words, they might need to create the view before I get to create another thing on my side.
      // 2, if I want to integration test my module in isolation, I will have to create their view and tables, and even worse, populate their database tables for the view to return what I expect. So the testing of this flow is messy.

    // 2) REPLICATE THEIR data in MY SCHEMA (cleaner design)
    //  how? when do I replicate?
    //  a) polling from time to time (eg 5 min) Every 5 minutes I knock on their door asking them what's new. I can't possibly download all the stocks every 5 minutes, can I?
    //  b) them vpushing by then calling me: they call me every time they change their data
    //    ❌ too often = Every time someone buys a product,
    //    ❌ The direction of the coupling goes from the critical backbone (CHECKOUT)
    //      to the peripheral, low-importance concern of searching
    //  c) they publish an event ❤️
    //    how?
    //    😡 Someone somehow gets a contract signed with a client that forces us to use their shitty integration platform.
    //      TIBCO, ESB, Camel, IBM BizStock
    //    ❤️ Consistent Eventevent dispatched via an in-memory, in-thread, in-tx event bus
    //     ---- eventual consistency
    //    ❤️ Have them insert the event they want to publish to me somewhere in a database table, and me, immediately after or on a schedule, pull that table. It's a sort of do-it-yourself message listener in my own database. Implement this with Spring Modulith.
      //      switch to bellow when planning in next sprint to spit out module > microseervice
    //    ❤️ via Message Broker: Kafka, ActiveMQ, SQS, ServiceBus - not 100% consistent,
    //      unless you CDC/debezium to tail the rows inserted into an OUTBOX TABLE (pattern)







    // 3) 3rd data storage taht 'flattens the data' ⇒ elastic search
    return productRepo.searchInStock(criteria.name, criteria.description, pageRequest)
            .stream()
            // N+1 query jr. problem
//            .filter(product -> inventoryInternalApi.getStockByProduct(product.id()))
            .map(e -> new ProductSearchResult(e.id(), e.name()))
            .toList();
  }
}
