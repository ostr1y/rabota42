package org.ferry.service.exception;

// Проверяемое исключение, когда по указанной почте билет не найден.
public class TicketNotFoundException extends Exception {
    // Lombok не генерирует вызов super(message); сохраняем конструктор.
    public TicketNotFoundException(String message) {
        super(message);
    }
}
