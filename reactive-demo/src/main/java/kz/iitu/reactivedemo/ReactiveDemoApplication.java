package kz.iitu.reactivedemo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import reactor.core.scheduler.Schedulers;
import reactor.netty.resources.LoopResources;

@SpringBootApplication
public class ReactiveDemoApplication {

    private static final Logger log = LoggerFactory.getLogger(ReactiveDemoApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(ReactiveDemoApplication.class, args);
    }

    /**
     * Prints the numbers that explain the measurements (defence questions 6 and 7):
     * Reactor Netty's event loop has max(cores, 4) threads, boundedElastic at most 10 x cores.
     */
    @Bean
    ApplicationRunner threadReport() {
        return args -> log.info("cores = {}, Reactor Netty event-loop threads = {}, boundedElastic max threads = {}",
                Runtime.getRuntime().availableProcessors(),
                LoopResources.DEFAULT_IO_WORKER_COUNT,
                Schedulers.DEFAULT_BOUNDED_ELASTIC_SIZE);
    }
}
