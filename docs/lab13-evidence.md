# Laboratory work 13 — evidence

Amirova Anelya, IT1-2410IS · **variant 1**: cached read `BookService.byId` in **Caffeine**; `@Async` task
**loan confirmation e-mail**; `@Scheduled` job **overdue report, fixedDelay 30 s**; load test
**300 ms delay · Tomcat pool 20 · concurrency 200** · branch `lab13` (created from `lab12`).

## 0. Environment

* MacBook on Apple Silicon, `availableProcessors() = 8`, Java 25.0.4.1, Spring Boot 4.1.1, H2 in file mode.
* `./mvnw clean verify` on `lab13`: `Tests run: 41, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS
  (the 39 tests of lab 12 still pass, plus the 2 new cache tests of `BookServiceCacheTest`).
* Load generator: **oha 1.17.0** for all five measurements (`~/bin/oha`, the prebuilt `oha-macos-arm64`
  from the GitHub releases: `brew install oha` started compiling LLVM from source and was stopped).
  Every run: warm-up `oha --no-tui -n 500 -c 50 URL` (discarded), then `oha --no-tui -n 2000 -c 200 URL`.
  The script `lab13-demo.sh load URL` runs exactly these two commands.

## 1. Task 1 — the cache

* `CacheConfig` (`@EnableCaching`) is its own configuration class; Caffeine spec
  `maximumSize=500,expireAfterWrite=10m,recordStats`, cache `books`.
* `BookService.byId` is `@Cacheable(key = "#id", unless = "#result == null")` and returns the record
  `BookDto`, never the entity. `update`, `delete` and `archive` are `@CacheEvict(key = "#id")`;
  `create` gives a new id, so it cannot make an entry stale.
* Proof (`bash lab13-demo.sh cache`, SQL log `org.hibernate.SQL`), run of 04.12.2026:

| Time | Request | SQL in the log |
| --- | --- | --- |
| 13:14:34 | `GET /api/books/1` (first read) | `select … from books b1_0 where b1_0.id=?` on `nio-8080-exec-6` |
| 13:14:35 | `GET /api/books/1` (second read) | **nothing** — no select and not even a transaction: answered from the cache |
| 13:14:36 | `PUT /api/books/1` (title changed) | select + `update books set …` → the entry is evicted |
| 13:14:38 | `GET /api/books/1` | the select is back, and the new title is returned |

* From outside: `GET /actuator/caches` (ADMIN only) →
  `{"cacheManagers":{"cacheManager":{"caches":{"books":{"target":"com.github.benmanes.caffeine.cache.BoundedLocalCache$BoundedLocalManualCache"}}}}}`;
  `cache.gets` metrics after two runs: **hits 3, misses 3** (the first read of the second run was already a
  hit, because the entry written at 13:14:38 was younger than 10 minutes).

## 2. Task 2 — `@Async` (loan confirmation e-mail, 2 s)

* `AsyncConfig` (`@EnableAsync`), executor `async-` · core 4 · max 8 · queue 50.
* `POST /api/loans` saves the loan (the transaction commits), then calls
  `NotificationService.loanConfirmed(loanId)` — the **id**, not the entity: the e-mail thread is outside the
  caller's transaction and reads the committed row itself.

| Measurement (`curl -w "%{time_total}"`, via `lab13-demo.sh async`) | time_total | e-mail thread |
| --- | --- | --- |
| before: same code started with `--app.async.enabled=false` (no `@EnableAsync`) | **2.094 s** (loan 7, run at 13:52) | `http-nio-8080-exec-…` |
| after: `POST /api/loans` | **0.042 s** | `async-1` (request on `http-nio-8080-exec-10`) |
| broken on purpose: `POST /api/loans/self-invocation` | **2.018 s** | `http-nio-8080-exec-…` |

Self-invocation: `loanConfirmedBySelfInvocation` calls `loanConfirmed` through `this`, not through the
Spring proxy, so the `@Async` advice never runs and the 2-second e-mail blocks the request thread.

## 3. Task 3 — `@Scheduled`

`OverdueLoanReport.reportOverdueLoans()` · `@Scheduled(fixedDelay = 30, timeUnit = SECONDS)` · thread `sched-1`:
`13:14:22.767 [sched-1] 2 overdue loans (thread sched-1)`; 26 runs between 13:14:22 and 13:27:07, i.e. every
30 s. `fixedDelay` because the job touches the database (two runs can never overlap). There is no cron, so no
zone; a cron job would say e.g. `@Scheduled(cron = "0 0 2 * * *", zone = "Asia/Almaty")`.

## 4. The ceiling, computed before measuring (Little's law: throughput = requests in progress / time each)

* MVC, platform threads: 20 threads / 0.300 s = **66.7 req/s**; a request waits about 200 / 66.7 = **3.0 s**.
* MVC virtual threads and WebFlux `Mono.delay`: no thread limit any more, the client's concurrency is the
  limit: 200 / 0.300 s = **666.7 req/s**, a request takes about 0.3 s.
* WebFlux, sleep on the event loop: 8 event-loop threads / 0.300 s = **26.7 req/s**.
* WebFlux, sleep on `boundedElastic`: 80 threads (10 × 8 cores) / 0.300 s = **266.7 req/s**.

`/api/slow` exists only in the profile `perf` (`SlowController` and `PerfSecurityConfiguration` are
`@Profile("perf")`), so the normal application does not expose it and nothing public is left in the merged code.

## 5. Results (oha, `-n 2000 -c 200`, after the warm-up)

| Configuration | Concurrency | req/s | p50, ms | p99, ms | Errors |
| --- | --- | --- | --- | --- | --- |
| MVC, platform threads (pool of 20) | 200 | 68.4 (65.0 successful) | 3 045 | 3 085 | 98 (87 connect, 11 reset) |
| MVC, virtual threads | 200 | 624.2 (598.6 successful) | 319 | 408 | 82 (67 connect, 13 reset, 2 write) |
| WebFlux, `Mono.delay` | 200 | 651.6 (631.4 successful) | 305 | 320 | 62 (connect) |
| WebFlux, `Thread.sleep` on the event loop | 200 | 28.4 (26.2 successful) | 7 284 | 35 635 | 155 (151 connect, 4 write) |
| WebFlux, sleep on `boundedElastic` | 200 | 263.2 (255.0 successful) | 616 | 1 212 | 62 (connect) |

oha's req/s divides all 2000 requests, failed ones included, by the total time; "successful" divides only the
200 responses. Threads seen in the responses: `http-nio-8080-exec-13`, `VirtualThread[#2718,tomcat-handler-2653]`,
`parallel-2`, `reactor-http-nio-8`, `boundedElastic-123`.

**The numbers explained with Little's law.** With every request held for 0.3 s, a server serves at most as
many requests per second as it can hold at once divided by 0.3. The platform-thread run holds 20, so it
reached 65.0 successful req/s (97.6 % of 66.7) and the other 180 connections queued, which is why p50 is
3.0 s = 200 / 66.7. With virtual threads or `Mono.delay` nothing waits for a thread, the 200 concurrent
requests of the client are the limit, and they reached 90–95 % of 666.7 req/s (599 and 631 successful) with
p50 close to the 300 ms delay itself. Blocking the event loop leaves only its 8 threads, so throughput collapsed to 26.2 successful
req/s (8 / 0.3 = 26.7) and p50 grew to 7.3 s = 200 / 26.7. `boundedElastic` recovered only part of it,
263 req/s against the predicted 266.7, because it is again a bounded pool of 10 × cores = 80 threads.

**What surprised me.**
* Every run has errors, all at connection level. oha opens its 200 connections at once and the macOS listen
  queue (`kern.ipc.somaxconn` = 128) overflows, so part of them are refused or reset; they are not hidden here.
  The first attempt with Apache Bench (`ab -n 2000 -c 200`, a new connection for every request) stopped
  completely with `apr_socket_recv: Connection reset by peer (54)` after 153–401 requests in four of the five
  runs, which is why all five were repeated with oha. The one complete `ab` run, platform threads, agrees:
  64.72 req/s, p50 3051 ms, p99 3096 ms.
* oha shows 28.4 req/s for `/blocking`, above the 26.7 ceiling: failed connections count as requests and end
  instantly; the successful rate, 26.2, is below the ceiling as it must be.
* With virtual threads the p99 is 408 ms although p95 is 330 ms: the slowest 1 % include the connection set-up,
  which took up to 100 ms in that run (oha "DNS+dialup").
* The `Mono.delay` response is produced on `parallel-N`, not on `reactor-http-nio-N`: the timer completes on
  Reactor's parallel scheduler, and no thread waited during the 300 ms.

**Which one for the catalogue.** Virtual threads: one property gave the same throughput as WebFlux while the
code stays blocking and simple — Spring MVC, JPA, `@Transactional`, Spring Security sessions all keep working.
WebFlux would need reactive drivers (R2DBC) instead of JPA, and one blocking call in the wrong place collapses it,
as `/blocking` showed. With a real database the limit would move to the connection pool (HikariCP, 10 by default).
