package org.ferry.service.exception;

// Непроверяемое исключение при неверных данных билета или транспорта.
public class InvalidTicketException extends RuntimeException {
    // Lombok не генерирует вызов super(message); сохраняем конструктор.
    public InvalidTicketException(String message) {
        super(message);
    }
}
