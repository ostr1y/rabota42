package org.ferry.service.repository;

import org.ferry.service.billing.FerryTerminal;
import org.ferry.service.exception.*;
import org.ferry.service.model.*;
import org.junit.jupiter.api.*;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class TicketRepositoryTest {
    // ЗАЩИТА 5. mem хранит тестовые данные в памяти отдельно от файловой базы.
    // DB_CLOSE_DELAY=-1 оставляет базу доступной после закрытия последнего соединения.
    private static final String URL = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    private final TicketRepository repo = new TicketRepository(URL);

    // Перед каждым тестом проверяем наличие таблиц. Данные при этом не очищаются.
    @BeforeEach
    void init() {
        repo.initDatabase();
    }

    @Test
    // Интеграционный тест проверяет совместную работу репозитория, JDBC и H2.
    void saveAndLoad() throws Exception {
        var ticket = new PassengerTicket("Анна", "Маршрут 1", 100, 500);
        ticket.setPhone("+79000000001");
        ticket.addOption(new Option("Багаж", 50));
        ticket.addOption(new Option("Питание", 120));
        ticket.addPromo(new PromoCode("SALE", 10, LocalDate.now().plusDays(1)));
        repo.save("anna@example.com", ticket);

        // Читаем билет заново через другой объект репозитория, подключённый к той же базе.
        var loaded = new TicketRepository(URL).findByEmail("anna@example.com").orElseThrow();
        assertInstanceOf(PassengerTicket.class, loaded);
        assertEquals(ticket.getOptions(), loaded.getOptions());
        assertEquals(ticket.getPhone(), loaded.getPhone());
        assertEquals("SALE", loaded.getAppliedPromos().get(0).getCode());
        // Обычный класс × 1,2. С услугами и скидкой получаем (100 × 1,2 + 50 + 120) × 0,9 = 261 руб.
        assertEquals(261.0, loaded.calculateFinalPrice());
        assertEquals(ticket.calculateFinalPrice(), loaded.calculateFinalPrice());
    }

    @Test
    void transportAndPayment() throws Exception {
        var ticket = new VehicleTicket("Иван", "Рейс 2", 100, "комфорт", new CarPlace("car", 50), 2, 1000);
        ticket.setPhone("+79000000002");
        ticket.addPromo(new PromoCode("A", 10, LocalDate.now().plusDays(1)));
        ticket.addPromo(new PromoCode("B", 5, LocalDate.now().plusDays(2)));
        var terminal = new FerryTerminal(repo, (message, address) -> {});
        terminal.registerTicket("ivan@example.com", ticket);
        terminal.processPaymentByEmail("ivan@example.com");
        var loaded = assertInstanceOf(VehicleTicket.class, repo.findByEmail("ivan@example.com").orElseThrow());
        assertEquals(2, loaded.getVehicleCount());
        assertEquals(897.75, loaded.calculateFinalPrice());
        assertEquals(102.25, loaded.getBalance());
        assertTrue(loaded.isPaid());
        assertThrows(InvalidTicketException.class, () -> terminal.processPaymentByEmail("ivan@example.com"));
        assertEquals(102.25, repo.findByEmail("ivan@example.com").orElseThrow().getBalance());
    }

    @Test
    void invalidDataNotSaved() {
        var terminal = new FerryTerminal(repo, (message, address) -> {});
        var ticket = new PassengerTicket("Анна", "Рейс 1", 100, 500);
        assertThrows(InvalidEmailException.class, () -> terminal.registerTicket("bad", ticket));
        assertThrows(InvalidTicketException.class, () -> terminal.registerTicket("bad@example.com", ticket));
        assertTrue(repo.findByEmail("bad@example.com").isEmpty());
        assertTrue(repo.findByEmail("bad").isEmpty());
    }
    @Test
    void insufficientBalanceLeavesTicketUnpaid() throws Exception {
        var terminal = new FerryTerminal(repo, (message, address) -> fail("Нет оплаты"));
        var ticket = new PassengerTicket("Анна", "Маршрут 1", 500, 10);
        ticket.setPhone("+79000000001");
        terminal.registerTicket("low@example.org", ticket);
        assertThrows(InsufficientFundsException.class, () -> terminal.processPaymentByEmail("low@example.org"));
        var saved = repo.findByEmail("low@example.org").orElseThrow();
        assertFalse(saved.isPaid());
        assertEquals(10, saved.getBalance());
    }
}
