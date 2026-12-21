package org.ferry.service.service;

import lombok.extern.slf4j.Slf4j;

// Эта реализация имитирует SMS, выводя сообщение в консоль.
// ЗАЩИТА: Lombok генерирует поле log на этапе компиляции.
@Slf4j
public class SmsNotification implements NotificationService {
    @Override
    public void validateRecipient(String recipient) {
        if (recipient == null || !recipient.matches("(?:\\+7|8)[0-9]{10}")) {
            throw new IllegalArgumentException("Некорректный номер телефона: " + recipient);
        }
    }

    @Override
    public void sendNotification(String message, String recipient) {
        log.info("[SMS] {}: {}", recipient, message);
    }
}
