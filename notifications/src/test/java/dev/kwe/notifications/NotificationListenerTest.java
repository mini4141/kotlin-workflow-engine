package dev.kwe.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NotificationListenerTest {
    @Test
    void keepsTheLatestNotificationFirst() {
        var listener = new NotificationListener();
        listener.onEvent("{\"caseId\":1,\"step\":\"Submit\"}");
        listener.onEvent("{\"caseId\":1,\"step\":\"Risk check\"}");
        assertEquals(2, listener.recent().size());
        assertEquals("{\"caseId\":1,\"step\":\"Risk check\"}", listener.recent().get(0).message());
    }
}
