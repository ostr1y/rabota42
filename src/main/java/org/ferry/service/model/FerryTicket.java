package org.ferry.service.model;

import lombok.Getter;
import lombok.ToString;

import org.ferry.service.exception.InsufficientFundsException;
import org.ferry.service.exception.InvalidTicketException;
import org.ferry.service.exception.PromoCodeExpiredException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

// Абстрактный класс хранит общие данные двух видов билетов: владельца, маршрут, цену, класс, баланс и скидки.
@Getter
@ToString
public abstract class FerryTicket {
    private final String ownerName;
    private final String routeName;
    private final double basePrice;
    private final String ticketClass;
    private final double classModifier;
    // У каждого билета свой список промокодов.
    @Getter(lombok.AccessLevel.NONE)
    private final List<PromoCode> appliedPromos = new ArrayList<>();
    private double balance;
    @lombok.Setter
    private boolean paid;
    @lombok.Setter
    private String email;
    private String phone;
    private final List<Option> options = new ArrayList<>();

    public void setPhone(String phone) {
        if (phone == null || !phone.matches("[+]7[0-9]{10}|8[0-9]{10}"))
            throw new InvalidTicketException("Некорректный телефон");
        this.phone = phone;
    }

    public void addOption(Option option) {
        options.add(java.util.Objects.requireNonNull(option));
    }

    public List<Option> getOptions() {
        return List.copyOf(options);
    }

    protected double optionsCost() {
        return options.stream().mapToDouble(Option::price).sum();
    }

    protected FerryTicket(String ownerName, String routeName, double basePrice, double balance) {
        this(ownerName, routeName, basePrice, "обычный", balance);
    }

    protected FerryTicket(String ownerName, String routeName, double basePrice,
                          String ticketClass, double balance) {
        if (ownerName == null || ownerName.isBlank()) {
            throw new InvalidTicketException("Укажите имя владельца билета.");
        }
        if (!Double.isFinite(basePrice) || basePrice <= 0) {
            throw new InvalidTicketException("Базовая цена билета должна быть больше нуля.");
        }
        if (routeName == null || routeName.isBlank()) {
            throw new InvalidTicketException("Укажите маршрут.");
        }
        if (!Double.isFinite(balance) || balance < 0) {
            throw new InvalidTicketException("Баланс должен быть неотрицательным числом.");
        }
        if (ticketClass == null) {
            throw new InvalidTicketException("Укажите класс билета.");
        }
        this.ownerName = ownerName.strip();
        this.routeName = routeName.strip();
        this.basePrice = basePrice;
        this.balance = roundPrice(balance);
        this.ticketClass = ticketClass.strip().toLowerCase(Locale.ROOT);
        this.classModifier = switch (this.ticketClass) {
            case "эконом" -> 1.0;
            case "обычный" -> 1.2;
            case "комфорт" -> 1.5;
            default -> throw new InvalidTicketException("Неизвестный класс билета: " + this.ticketClass);
        };
    }

    // Этот метод запоминает скидку в списке билета. При оплате скидку применит calculateFinalPrice().
    public void addPromo(PromoCode promo) {
        if (promo == null) {
            throw new IllegalArgumentException("Промокод не может быть null.");
        }
        appliedPromos.add(promo);
    }

    public abstract double calculateFinalPrice() throws PromoCodeExpiredException;

    // Для Анны умножаем базовые 100 ₽ на 1,2 за обычный класс и получаем 120 ₽.
    protected double calculateBaseFare() {
        return roundPrice(basePrice * classModifier);
    }

    public List<PromoCode> getAppliedPromos() {
        return Collections.unmodifiableList(appliedPromos);
    }

    protected static double roundPrice(double price) {
        return Math.round(price * 100.0) / 100.0;
    }

    public void debit(double amount) throws InsufficientFundsException {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Некорректная сумма списания.");
        }
        // Сравниваем сумму с балансом. Если денег хватает, вычитаем сумму из баланса.
        if (balance < amount) {
            throw new InsufficientFundsException(String.format(Locale.ROOT,
                    "У клиента %s недостаточно средств. Нужно %.2f руб., доступно %.2f руб.",
                    ownerName, amount, balance));
        }
        balance = roundPrice(balance - amount);
    }

}
