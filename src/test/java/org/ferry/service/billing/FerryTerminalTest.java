package org.ferry.service.billing;

import org.ferry.service.exception.*;
import org.ferry.service.model.*;
import org.ferry.service.service.TicketGenerator;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class FerryTerminalTest {
    private FerryTerminal terminal() { 
        var repo = new org.ferry.service.repository.TicketRepository(
                "jdbc:h2:mem:" + java.util.UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        repo.initDatabase();
        return new FerryTerminal(repo, (message, recipient) -> {});
    }
    private FerryTicket ticket(double price, String type) { 
        var ticket = new PassengerTicket("Анна", "Маршрут 1", price, type, 10000);
        ticket.setPhone("+79000000000");
        return ticket;
    }

    // Цена учитывает класс билета, транспорт и обе скидки.
    @Test void priceWithTransportAndPromos() {
        // Arrange
        FerryTicket ticket = new VehicleTicket("Иван", "Маршрут 1", 100, "комфорт", new CarPlace("car", 50), 2, 10000);
        ticket.addPromo(new PromoCode("A", 10, LocalDate.now().plusDays(1)));
        ticket.addPromo(new PromoCode("B", 5, LocalDate.now().plusDays(1)));
        // Act
        double price = ticket.calculateFinalPrice();
        // Assert: 100 * 1.5 * 3.5 * 2 * 0.9 * 0.95
        assertEquals(897.75, price, 0.001);
    }
    // Билет с отрицательной ценой отклоняется.
    @Test void negativePrice() {
        // Arrange
        double price = -100;
        // Act + Assert
        assertThrows(InvalidTicketException.class, () -> ticket(price, "эконом"));
    }
    // Оплата по незарегистрированному email вызывает ошибку.
    @Test void unknownEmail() {
        // Arrange
        FerryTerminal terminal = terminal();
        // Act + Assert
        assertThrows(TicketNotFoundException.class, () -> terminal.processPaymentByEmail("fake@example.com"));
    }
    // В VIP-список входят билеты класса «комфорт» с ценой строго выше порога.
    @Test void vipFilter() throws Exception {
        // Arrange
        FerryTerminal terminal = terminal();
        FerryTicket vip = ticket(1000, "комфорт");
        terminal.registerTicket("a@example.com", vip);
        terminal.registerTicket("b@example.com", ticket(1000, "эконом"));
        terminal.registerTicket("c@example.com", ticket(100, "комфорт"));
        terminal.registerTicket("d@example.com", ticket(200, "комфорт"));
        // Act
        var result = terminal.findVipClients(300);
        // Assert (300 ровно не входит)
        assertEquals(1, result.size());
        assertEquals("a@example.com", result.get(0).getEmail());
        assertEquals(vip.calculateFinalPrice(), result.get(0).calculateFinalPrice());
    }
    // Выручка равна сумме итоговых цен зарегистрированных билетов.
    @Test void totalRevenue() throws Exception {
        // Arrange
        FerryTerminal terminal = terminal();
        terminal.registerTicket("a@example.com", ticket(100, "эконом"));
        terminal.registerTicket("b@example.com", ticket(200, "комфорт"));
        // Act
        double result = terminal.calculateTotalRevenue();
        // Assert
        assertEquals(400, result, 0.001);
    }
    // Подсчёт учитывает билеты только выбранного класса.
    @Test void countByClass() throws Exception {
        // Arrange
        FerryTerminal terminal = terminal();
        terminal.registerTicket("a@example.com", ticket(100, "эконом"));
        terminal.registerTicket("b@example.com", ticket(200, "комфорт"));
        // Act
        long result = terminal.countByTicketClass("комфорт");
        // Assert
        assertEquals(1, result);
    }
    // Просроченный промокод вызывает ошибку при расчёте цены.
    @Test void expiredPromo() {
        // Arrange
        FerryTicket ticket = ticket(100, "эконом");
        ticket.addPromo(new PromoCode("OLD", 10, LocalDate.now().minusDays(1)));
        // Act + Assert
        assertThrows(PromoCodeExpiredException.class, ticket::calculateFinalPrice);
    }
    // После генерации в терминале зарегистрировано 50 билетов.
    @Test void generatorCreates50UniqueRecords() {
        // Arrange
        FerryTerminal terminal = terminal();
        // Act
        new TicketGenerator().generate(terminal, 50);
        // Assert
        assertEquals(50, terminal.getRegisteredCount());
    }
    // Повторная регистрация email отклоняется независимо от регистра букв.
    @Test void duplicateEmail() throws Exception {
        // Arrange
        FerryTerminal terminal = terminal();
        FerryTicket ticket = ticket(100, "эконом");
        terminal.registerTicket("a@example.com", ticket);
        // Act + Assert
        assertThrows(DuplicateTicketException.class, () -> terminal.registerTicket("A@example.com", ticket));
    }
}
