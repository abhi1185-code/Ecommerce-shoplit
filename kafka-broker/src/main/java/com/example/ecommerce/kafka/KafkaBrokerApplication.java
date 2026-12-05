package com.example.ecommerce.kafka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.EmbeddedKafkaZKBroker;

/**
 * DEV ONLY. Runs a single-node Kafka broker on localhost:9092 inside this JVM, so the services can be
 * tried without installing Kafka or Docker. Data lives in a temp dir and is lost on stop.
 * (Uses the ZooKeeper-mode test broker because the KRaft one ignores fixed ports and picks random ones.)
 */
@SpringBootApplication
public class KafkaBrokerApplication {

    public static final int PORT = 9092;

    public static void main(String[] args) throws InterruptedException {
        SpringApplication.run(KafkaBrokerApplication.class, args);
        System.out.println("Kafka broker running on localhost:" + PORT + " (Ctrl+C to stop)");
        Thread.currentThread().join();
    }

    /** Spring calls afterPropertiesSet() to start the broker and destroy() to stop it on shutdown. */
    @Bean
    EmbeddedKafkaBroker kafkaBroker() {
        return new EmbeddedKafkaZKBroker(1, false, 1, "order-events", "payment-events")
                .kafkaPorts(PORT)
                .brokerProperty("auto.create.topics.enable", "true");
    }
}
