package org.ferry.service.model;

import lombok.Getter;
import lombok.ToString;

import org.ferry.service.exception.InvalidTicketException;

import java.util.Locale;

// Здесь храним тип транспорта и базовую стоимость одного места.
@Getter
@ToString
public final class CarPlace {
    private final String vehicleType;
    private double baseCost;

    public CarPlace(String vehicleType, double baseCost) {
        if (vehicleType == null || !vehicleType.matches("(?i)nothing|motorcycle|car")) {
            throw new InvalidTicketException("Неизвестный тип транспорта: " + vehicleType);
        }
        this.vehicleType = vehicleType.toLowerCase(Locale.ROOT);
        setBaseCost(baseCost);
    }

    public void setBaseCost(double baseCost) {
        if (!Double.isFinite(baseCost) || baseCost < 0) {
            throw new InvalidTicketException("Стоимость места для транспорта не может быть отрицательной.");
        }
        this.baseCost = baseCost;
    }
}
