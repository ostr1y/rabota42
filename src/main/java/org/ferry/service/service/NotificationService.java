package org.ferry.service.service;

public interface NotificationService {
    default void validateRecipient(String recipient) {
        if (recipient == null || recipient.isBlank()) {
            throw new IllegalArgumentException("Укажите получателя уведомления.");
        }
    }

    // Интерфейс задаёт общий метод отправки уведомления для письма и SMS.
    void sendNotification(String message, String recipient);
}
