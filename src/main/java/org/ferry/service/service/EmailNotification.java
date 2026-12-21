package org.ferry.service.service;

import lombok.extern.slf4j.Slf4j;

// В Main используется эта реализация. Она имитирует письмо, выводя его в консоль.
// ЗАЩИТА: Lombok генерирует поле log на этапе компиляции.
@Slf4j
public class EmailNotification implements NotificationService {
    @Override
    public void sendNotification(String message, String recipient) {
        log.info("[EMAIL] {}: {}", recipient, message);
    }
}
