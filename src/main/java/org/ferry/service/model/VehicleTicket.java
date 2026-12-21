package org.ferry.service.model;

import lombok.Getter;
import lombok.ToString;

import org.ferry.service.exception.InvalidTicketException;
import org.ferry.service.exception.PromoCodeExpiredException;

import java.time.LocalDate;

@Getter
@ToString(callSuper = true)
public class VehicleTicket extends FerryTicket {
    private final CarPlace carPlace;
    private final int vehicleCount;

    // Builder вызывает этот проверяющий конструктор, а не обходит валидацию.
    @lombok.Builder
    public VehicleTicket(String ownerName, String routeName, double basePrice, String ticketClass,
                         CarPlace carPlace, int vehicleCount, double balance) {
        super(ownerName, routeName, basePrice, ticketClass, balance);
        if (carPlace == null || vehicleCount < 1) {
            throw new InvalidTicketException("Укажите транспорт и количество мест от одного.");
        }
        this.carPlace = carPlace;
        this.vehicleCount = vehicleCount;
    }

    // Терминал вызывает calculateFinalPrice() без аргументов, и тот передаёт расчёт в addVehicle(carPlace).
    @Override
    public double calculateFinalPrice() throws PromoCodeExpiredException {
        return addVehicle(carPlace);
    }

    public double calculateFinalPrice(CarPlace place) throws PromoCodeExpiredException {
        return calculateFinalPrice((calculateBaseFare() + place.getBaseCost()) * vehicleCount);
    }

    public double addVehicle(CarPlace place) throws PromoCodeExpiredException {
        return addVehicle(place, 0.0);
    }

    public double addVehicle(CarPlace place, double length) throws PromoCodeExpiredException {
        if (!Double.isFinite(length) || length < 0) {
            throw new InvalidTicketException("Длина транспорта не может быть отрицательной.");
        }
        double vehicleMultiplier = switch (place.getVehicleType()) {
            case "nothing" -> 0.0;
            case "motorcycle" -> 1.0;
            case "car" -> length > 6.0 ? 2.5 * 1.5 : 2.5;
            default -> throw new InvalidTicketException("Неизвестный тип транспорта: " + place.getVehicleType());
        };
        // К тарифу добавляем надбавку за тип транспорта и умножаем сумму на число мест. Затем применяем скидки.
        double baseFare = calculateBaseFare();
        return calculateFinalPrice((baseFare + baseFare * vehicleMultiplier) * vehicleCount);
    }

    private double calculateFinalPrice(double price) throws PromoCodeExpiredException {
        LocalDate today = LocalDate.now();
        price += optionsCost();
        for (PromoCode promo : getAppliedPromos()) {
            price = promo.applyDiscount(price, today);
        }
        return roundPrice(price);
    }
}
