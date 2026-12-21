package org.ferry.service.billing;
import org.ferry.service.exception.InvalidTicketException;

import org.ferry.service.exception.DuplicateTicketException;
import org.ferry.service.exception.InsufficientFundsException;
import org.ferry.service.exception.InvalidEmailException;
import org.ferry.service.exception.PromoCodeExpiredException;
import org.ferry.service.exception.TicketNotFoundException;
import org.ferry.service.model.FerryTicket;
import org.ferry.service.service.NotificationService;

import org.ferry.service.repository.TicketRepository;
import java.util.List;
import java.util.Locale;

import java.util.regex.Pattern;

// Lombok генерирует конструктор с обязательным сервисом уведомлений.
// ЗАЩИТА 3. Lombok создаёт конструктор. В Main передаём готовый репозиторий извне.
// Это внедрение зависимостей. В тестах можно передать репозиторий с временной базой.
@lombok.RequiredArgsConstructor
public class FerryTerminal {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9_+%-]+(?:\\.[A-Za-z0-9_+%-]+)*@"
                    + "(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}");
    private static int totalOrdersCount;
    private static double totalRevenue;

    private final TicketRepository repository;
    @lombok.NonNull
    private final NotificationService notificationService;

    public void registerTicket(String email, FerryTicket ticket) throws DuplicateTicketException {
        // Сначала проверяем, что почта указана и подходит под шаблон.
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidEmailException("Некорректный email: " + email);
        }
        String key = email.toLowerCase(Locale.ROOT);
        if (ticket == null) {
            throw new IllegalArgumentException("Билет не может быть null.");
        }
        // Раньше здесь был put в HashMap. Теперь запись выполняет репозиторий.
        repository.save(key, ticket);
    }

    public double processPaymentByEmail(String email)
            throws TicketNotFoundException, PromoCodeExpiredException, InsufficientFundsException {
        return processPaymentByEmail(email, email);
    }

    public double processPaymentByEmail(String email, String contact)
            throws TicketNotFoundException, PromoCodeExpiredException, InsufficientFundsException {
        String key = email == null ? null : email.toLowerCase(Locale.ROOT);
        // findByEmail ищет билет по почте. Если вернулся null, сразу выбрасываем исключение.
        // Ищем билет по email. Если его нет, ниже выбрасываем TicketNotFoundException.
        FerryTicket ticket = repository.findByEmail(key).orElse(null);
        if (ticket == null) {
            throw new TicketNotFoundException("Билет для email " + email + " не зарегистрирован.");
        }

        // Это полиморфизм: вызов один, а формула зависит от того, какой билет нашли — пешеходный или с транспортом.
        if (ticket.isPaid()) throw new InvalidTicketException("Билет уже оплачен.");
        double price = ticket.calculateFinalPrice();
        notificationService.validateRecipient(contact);
        // Списываем деньги после расчёта цены и проверки скидок.
        double previous = ticket.getBalance();
        ticket.debit(price);
        repository.updateBalance(key, previous, ticket.getBalance());
        totalOrdersCount++;
        totalRevenue += price;
        String receipt = String.format(Locale.ROOT,
                "%s, оплата %.2f руб. прошла. Маршрут: %s. Класс: %s. Остаток: %.2f руб.",
                ticket.getOwnerName(), price, ticket.getRouteName(), ticket.getTicketClass(), ticket.getBalance());
        // После успешной оплаты выводим чек через сервис уведомлений.
        notificationService.sendNotification(receipt, contact);
        return price;
    }

    public List<FerryTicket> getTickets() {
        return repository.findAll();
    }

    //  findAll() читает билеты из H2, filter оставляет только комфорт
    // и цену строго выше порога, toList собирает результат.
    public List<FerryTicket> findVipClients(double minPrice) {
        // Поток получает билеты из H2. Дальше фильтруем их по классу и цене.
        return repository.findAll().stream()
                .filter(ticket -> "комфорт".equals(ticket.getTicketClass()))
                .filter(ticket -> ticket.calculateFinalPrice() > minPrice)
                .toList();
    }

    // Ссылка :: вызывает метод расчёта цены каждого билета (полиморфизм).
    // Это сумма стоимости зарегистрированных билетов, не фактически полученные оплаты.
    public double calculateTotalRevenue() {
        return repository.findAll().stream()
                .mapToDouble(FerryTicket::calculateFinalPrice).sum();
    }

    public long countByTicketClass(String ticketClass) {
        return repository.findAll().stream()
                .filter(ticket -> ticket.getTicketClass().equalsIgnoreCase(ticketClass))
                .count();
    }

    public int getRegisteredCount() {
        return repository.findAll().size();
    }

    public static void printGlobalStats() {
        System.out.println("Успешных оплат: " + totalOrdersCount);
        System.out.printf(Locale.ROOT, "Общая выручка: %.2f руб.%n", totalRevenue);
    }
}
