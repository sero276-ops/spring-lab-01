package kz.iitu.springlab.web;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Lab 13, task 4: an endpoint that does nothing but wait (variant 1: 300 ms), so a load test
 * measures the threads and nothing else. It exists ONLY in the "perf" profile, and only that
 * profile permits it without login (PerfSecurityConfiguration) — the normal application never
 * exposes it, so nothing public is left behind in the merged code.
 */
@RestController
@Profile("perf")
public class SlowController {

    static final long DELAY_MS = 300;

    @GetMapping("/api/slow")
    public Map<String, Object> slow() throws InterruptedException {
        Thread.sleep(DELAY_MS);
        return Map.of("ok", true, "thread", Thread.currentThread().toString());
    }
}
