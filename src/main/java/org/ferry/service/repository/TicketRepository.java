package org.ferry.service.repository;

import org.ferry.service.exception.*;
import org.ferry.service.model.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
// JDBC даёт Java средства для подключения к базе и выполнения команд SQL.
import java.sql.*;
import java.util.*;

// ЗАЩИТА 2.2. Repository отвечает за хранение билетов. Терминалу не нужно знать SQL.
@lombok.RequiredArgsConstructor
public class TicketRepository {
    private final String url;

    // ЗАЩИТА 2.3. Читаем schema.sql из ресурсов и выполняем команды создания таблиц.
    public void initDatabase() {
        // InputStream читает файл. DriverManager открывает соединение Connection по адресу url.
        try (InputStream input = getClass().getResourceAsStream("/schema.sql");
             Connection c = DriverManager.getConnection(url)) {
            if (input == null) throw new IOException("Нет schema.sql");
            // Разделяем скрипт по точкам с запятой, чтобы выполнить каждую команду отдельно.
            for (String sql : new String(input.readAllBytes(), StandardCharsets.UTF_8).split(";")) {
                if (sql.isBlank()) continue;
                try (PreparedStatement p = c.prepareStatement(sql)) {
                    p.execute();
                }
            }
        } catch (IOException | SQLException e) {
            throw new DataAccessException("Ошибка создания таблиц", e);
        }
    }

    // ЗАЩИТА 2.3. Один билет записываем в tickets, его услуги и скидки в связанные таблицы.
    public void save(String email, FerryTicket ticket) throws DuplicateTicketException {
        if (ticket.getPhone() == null) throw new InvalidTicketException("Укажите телефон");
        ticket.calculateFinalPrice();
        String insert = """
                INSERT INTO tickets(email,phone,owner_name,route_name,ticket_class,base_price,
                    balance,ticket_type,vehicle_type,vehicle_cost,vehicle_count)
                VALUES (?,?,?,?,?,?,?,?,?,?,?)
                """;
        // try-with-resources автоматически закрывает соединение даже при ошибке.
        // Если забывать закрывать соединения, они накапливаются. Это утечка соединений.
        try (Connection c = DriverManager.getConnection(url)) {
            // Отключаем автоподтверждение. Теперь все три записи входят в одну транзакцию.
            c.setAutoCommit(false);
            try (PreparedStatement p = c.prepareStatement(insert);
                 PreparedStatement o = c.prepareStatement("""
                         INSERT INTO ticket_options(ticket_email,option_name,option_price) VALUES (?,?,?)
                         """);
                 PreparedStatement a = c.prepareStatement("""
                         INSERT INTO ticket_promos(ticket_email,promo_code,promo_discount,expiration_date)
                         VALUES (?,?,?,?)
                         """)) {
                // PreparedStatement передаёт значения отдельно от SQL. Так ввод не меняет команду.
                // 1 указывает на первый знак вопроса (email), 2 на второй (телефон).
                p.setString(1, email);
                p.setString(2, ticket.getPhone());
                p.setString(3, ticket.getOwnerName());
                p.setString(4, ticket.getRouteName());
                p.setString(5, ticket.getTicketClass());
                p.setDouble(6, ticket.getBasePrice());
                p.setDouble(7, ticket.getBalance());
                VehicleTicket v = ticket instanceof VehicleTicket vehicle ? vehicle : null;
                p.setString(8, v == null ? "PASSENGER" : "VEHICLE");
                p.setString(9, v == null ? null : v.getCarPlace().getVehicleType());
                p.setObject(10, v == null ? null : v.getCarPlace().getBaseCost());
                p.setObject(11, v == null ? null : v.getVehicleCount());
                // executeUpdate выполняет запись. Сначала нужен сам билет, иначе внешний ключ отклонит услуги.
                p.executeUpdate();
                for (Option option : ticket.getOptions()) {
                    o.setString(1, email);
                    o.setString(2, option.name());
                    o.setDouble(3, option.price());
                    o.executeUpdate();
                }
                for (PromoCode promo : ticket.getAppliedPromos()) {
                    a.setString(1, email);
                    a.setString(2, promo.getCode());
                    a.setDouble(3, promo.getDiscountPercent());
                    a.setObject(4, promo.getExpirationDate());
                    a.executeUpdate();
                }
                // Все операции прошли успешно. Подтверждаем изменения вместе.
                c.commit();
            } catch (SQLException | RuntimeException e) {
                // При ошибке отменяем изменения этой транзакции, чтобы не оставить часть билета.
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            // Код 23505 означает нарушение уникальности. Здесь это повторная регистрация email.
            if ("23505".equals(e.getSQLState()))
                throw new DuplicateTicketException("Билет уже зарегистрирован для " + email);
            throw new DataAccessException("Ошибка записи билета", e);
        }
    }

    // По email найдётся максимум один билет. Пустой Optional означает, что билета нет.
    public Optional<FerryTicket> findByEmail(String email) {
        if (email == null) return Optional.empty();
        return read("SELECT * FROM tickets WHERE email = ?", email).stream().findFirst();
    }

    // Получаем все билеты для статистики. ORDER BY email задаёт стабильный порядок.
    public List<FerryTicket> findAll() {
        return read("SELECT * FROM tickets ORDER BY email", null);
    }

    // Общий метод чтения для findByEmail и findAll.
    private List<FerryTicket> read(String sql, String email) {
        List<FerryTicket> result = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement p = c.prepareStatement(sql);
             PreparedStatement options = c.prepareStatement(
                     "SELECT * FROM ticket_options WHERE ticket_email = ? ORDER BY id");
             PreparedStatement promos = c.prepareStatement(
                     "SELECT * FROM ticket_promos WHERE ticket_email = ? ORDER BY id")) {
            if (email != null) p.setString(1, email);
            // executeQuery выполняет SELECT. ResultSet содержит строки ответа, next переходит к следующей.
            try (ResultSet rows = p.executeQuery()) {
                while (rows.next()) {
                    // Создаём объект билета, затем по его email загружаем услуги и промокоды.
                    FerryTicket ticket = restore(rows);
                    options.setString(1, rows.getString("email"));
                    try (ResultSet r = options.executeQuery()) {
                        while (r.next())
                            ticket.addOption(new Option(r.getString("option_name"), r.getDouble("option_price")));
                    }
                    promos.setString(1, rows.getString("email"));
                    try (ResultSet r = promos.executeQuery()) {
                        while (r.next())
                            ticket.addPromo(new PromoCode(r.getString("promo_code"), r.getDouble("promo_discount"),
                                    r.getDate("expiration_date").toLocalDate()));
                    }
                    result.add(ticket);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка чтения билетов", e);
        }
    }

    // По типу из таблицы выбираем, какой объект создать — PassengerTicket или VehicleTicket.
    private FerryTicket restore(ResultSet r) throws SQLException {
        String name = r.getString("owner_name");
        String route = r.getString("route_name");
        String type = r.getString("ticket_class");
        double price = r.getDouble("base_price");
        double balance = r.getDouble("balance");
        FerryTicket ticket = "VEHICLE".equals(r.getString("ticket_type"))
                ? new VehicleTicket(name, route, price, type,
                    new CarPlace(r.getString("vehicle_type"), r.getDouble("vehicle_cost")),
                    r.getInt("vehicle_count"), balance)
                : new PassengerTicket(name, route, price, type, balance);
        ticket.setPaid(r.getBoolean("paid"));
        ticket.setEmail(r.getString("email"));
        ticket.setPhone(r.getString("phone"));
        return ticket;
    }

    // После оплаты сохраняем остаток. Проверка прежнего баланса защищает от потери чужого изменения.
    public void updateBalance(String email, double previous, double balance) {
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement p = c.prepareStatement(
                     "UPDATE tickets SET balance = ?, paid = TRUE WHERE email = ? AND balance = ? AND paid = FALSE")) {
            p.setDouble(1, balance);
            p.setString(2, email);
            p.setDouble(3, previous);
            if (p.executeUpdate() != 1) throw new ConcurrentModificationException("Баланс изменился");
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка сохранения баланса", e);
        }
    }
}
