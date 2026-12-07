package dev.kwe.notifications;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {
    private final NotificationListener listener;

    public NotificationController(NotificationListener listener) {
        this.listener = listener;
    }

    @GetMapping("/notifications")
    public List<NotificationListener.Notification> recent() {
        return listener.recent();
    }
}
