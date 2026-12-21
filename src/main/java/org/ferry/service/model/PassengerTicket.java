package org.ferry.service.model;

import lombok.ToString;

import org.ferry.service.exception.PromoCodeExpiredException;

import java.time.LocalDate;

@ToString(callSuper = true)
public class PassengerTicket extends FerryTicket {
    public PassengerTicket(String ownerName, String routeName, double basePrice, double balance) {
        super(ownerName, routeName, basePrice, balance);
    }

    public PassengerTicket(String ownerName, String routeName, double basePrice,
                           String ticketClass, double balance) {
        super(ownerName, routeName, basePrice, ticketClass, balance);
    }

    @Override
    public double calculateFinalPrice() throws PromoCodeExpiredException {
        // Цена пешеходного билета начинается с базовой цены, умноженной на коэффициент класса.
        double price = calculateBaseFare();
        LocalDate today = LocalDate.now();
        // Применяем скидки по очереди: у Анны 120 ₽ → 108 ₽ → 102,60 ₽. Вторую скидку считаем от 108 ₽.
        price += optionsCost();
        for (PromoCode promo : getAppliedPromos()) {
            price = promo.applyDiscount(price, today);
        }
        return roundPrice(price);
    }
}
