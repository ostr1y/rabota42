package org.ferry.service.model;

import org.ferry.service.exception.InvalidTicketException;

public record Option(String name, double price) {
    public Option {
        if (name == null || name.isBlank() || !Double.isFinite(price) || price < 0)
            throw new InvalidTicketException("Некорректная опция");
    }
}
