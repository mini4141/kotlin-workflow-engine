package dev.kwe.notifications;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consumes case events and "sends" a notification. Sending is a log line; nothing leaves the cluster. */
@Component
public class NotificationListener {
    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);
    private static final int KEEP = 50;

    public record Notification(Instant at, String message) {}

    private final Deque<Notification> recent = new ArrayDeque<>();

    @KafkaListener(topics = "case.events", groupId = "notifications")
    public void onEvent(String payload) {
        String message = "NOTIFY " + payload;
        log.info(message);
        synchronized (recent) {
            recent.addFirst(new Notification(Instant.now(), payload));
            while (recent.size() > KEEP) recent.removeLast();
        }
    }

    public List<Notification> recent() {
        synchronized (recent) {
            return new ArrayList<>(recent);
        }
    }
}
