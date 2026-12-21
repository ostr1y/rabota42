package org.ferry.service.exception;

// Непроверяемое исключение (для прямой ссылки на метод в Stream API) при попытке применить просроченный промокод.
public class PromoCodeExpiredException extends RuntimeException {
    // Lombok не генерирует вызов super(message); сохраняем конструктор.
    public PromoCodeExpiredException(String message) {
        super(message);
    }
}
