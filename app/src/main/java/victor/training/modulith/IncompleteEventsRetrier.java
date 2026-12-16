package victor.training.modulith;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

// "...or on a schedule, pull that table": re-deliver the events whose listener failed
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class IncompleteEventsRetrier {
  private final IncompleteEventPublications incompleteEventPublications;

  @Scheduled(fixedDelay = 30_000)
  public void retry() {
    incompleteEventPublications.resubmitIncompletePublicationsOlderThan(Duration.ofSeconds(30));
  }
}
