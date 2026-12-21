package org.ferry.service.exception;

// Непроверяемое исключение при неверном формате кода, недопустимой скидке или отсутствии даты окончания.
public class InvalidPromoCodeException extends RuntimeException {
    // Lombok не генерирует вызов super(message); сохраняем конструктор.
    public InvalidPromoCodeException(String message) {
        super(message);
    }
}
