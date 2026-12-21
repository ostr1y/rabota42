package org.ferry.service.exception;

// Непроверяемое исключение, когда почта отсутствует или не подходит под шаблон.
public class InvalidEmailException extends RuntimeException {
    // Lombok не генерирует вызов super(message); сохраняем конструктор.
    public InvalidEmailException(String message) {
        super(message);
    }
}
