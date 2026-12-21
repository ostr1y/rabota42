package org.ferry.service.exception;

// Проверяемое исключение при оплате, когда на балансе не хватает денег.
public class InsufficientFundsException extends Exception {
    // Lombok не генерирует вызов super(message); сохраняем конструктор.
    public InsufficientFundsException(String message) {
        super(message);
    }
}
