package org.ferry.service.exception;

// Проверяемое исключение при попытке зарегистрировать билет на уже занятую почту.
public class DuplicateTicketException extends Exception {
    // Lombok не генерирует вызов super(message); сохраняем конструктор.
    public DuplicateTicketException(String message) {
        super(message);
    }
}
