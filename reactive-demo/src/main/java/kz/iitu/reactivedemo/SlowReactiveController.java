package kz.iitu.reactivedemo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Map;

/**
 * Lab 13, task 5: the same 300 ms delay as /api/slow in the catalogue (variant 1), three ways.
 */
@RestController
class SlowReactiveController {

    static final Duration DELAY = Duration.ofMillis(300);

    /** Non-blocking: a timer completes the Mono after 300 ms, no thread waits meanwhile. */
    @GetMapping("/slow")
    Mono<Map<String, Object>> slow() {
        return Mono.delay(DELAY)
                .map(t -> Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    /** The mistake: blocking code pasted into a reactive app holds an event-loop thread for 300 ms. */
    @GetMapping("/blocking")
    Mono<Map<String, Object>> blocking() throws InterruptedException {
        Thread.sleep(DELAY);
        return Mono.just(Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    /** The fix: the same sleep, moved off the event loop to Reactor's pool for blocking calls. */
    @GetMapping("/blocking-fixed")
    Mono<Map<String, Object>> blockingFixed() {
        return Mono.fromCallable(() -> {
                    Thread.sleep(DELAY);
                    return Map.<String, Object>of("ok", true, "thread", Thread.currentThread().getName());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }
}
