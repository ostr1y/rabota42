package org.ferry.service.model;

import lombok.Getter;
import lombok.ToString;

import org.ferry.service.exception.InvalidPromoCodeException;
import org.ferry.service.exception.PromoCodeExpiredException;

import java.time.LocalDate;

@Getter
@ToString
public class PromoCode {
    private final String code;
    private final double discountPercent;
    private final LocalDate expirationDate;

    // В конструкторе проверяем формат кода, процент скидки и наличие даты окончания.
    public PromoCode(String code, double discountPercent, LocalDate expirationDate) {
        if (code == null || !code.matches("[A-Za-z0-9_-]+")) {
            throw new InvalidPromoCodeException("Некорректный код. Используйте латинские буквы, цифры, дефисы или подчёркивания.");
        }
        if (!Double.isFinite(discountPercent) || discountPercent < 0 || discountPercent > 100) {
            throw new InvalidPromoCodeException("Скидка должна быть от 0 до 100 процентов.");
        }
        if (expirationDate == null) {
            throw new InvalidPromoCodeException("Укажите срок действия промокода.");
        }
        this.code = code;
        this.discountPercent = discountPercent;
        this.expirationDate = expirationDate;
    }

    public double applyDiscount(double price, LocalDate date) throws PromoCodeExpiredException {
        // Здесь проверяем срок действия. Просроченный код прерывает расчёт до списания.
        if (date.isAfter(expirationDate)) {
            throw new PromoCodeExpiredException("Срок действия промокода " + code + " истёк " + expirationDate + ".");
        }
        return price * (1.0 - discountPercent / 100.0);
    }
}
