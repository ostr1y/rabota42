package org.ferry.service.service;

import net.datafaker.Faker;
import org.ferry.service.billing.FerryTerminal;
import org.ferry.service.exception.DuplicateTicketException;
import org.ferry.service.exception.InvalidEmailException;
import org.ferry.service.model.*;
import java.time.LocalDate;
import java.util.Random;

public class TicketGenerator {
    private final Faker faker = new Faker();
    private final Random random = new Random();

    //  Faker создаёт имена и email, Random выбирает тариф, транспорт и скидки.
    // Цикл здесь разрешён: это генерация данных, а не аналитика.
    public void generate(FerryTerminal terminal, int count) {
        String[] classes = {"эконом", "обычный", "комфорт"};
        for (int i = 0; i < count;) {
            String name = faker.name().fullName();
            String email = faker.internet().emailAddress();
            String route = "Маршрут " + (1 + random.nextInt(5));
            String ticketClass = classes[random.nextInt(classes.length)];
            double price = 100 + random.nextInt(901);
            FerryTicket ticket;
            if (random.nextBoolean()) {
                ticket = new PassengerTicket(name, route, price, ticketClass, 10000);
            } else {
                String type = random.nextBoolean() ? "car" : "motorcycle";
                ticket = VehicleTicket.builder()
                        .ownerName(name).routeName(route).basePrice(price).ticketClass(ticketClass)
                        .carPlace(new CarPlace(type, 50)).vehicleCount(1 + random.nextInt(3))
                        .balance(10000).build();
            }
            if (random.nextBoolean()) ticket.addPromo(new PromoCode("WEEKEND", 10, LocalDate.now().plusYears(5)));
            if (random.nextBoolean()) ticket.addPromo(new PromoCode("LOYALTY", 5, LocalDate.now().plusYears(6)));
            ticket.setPhone(faker.numerify("+79#########"));
            ticket.addOption(new org.ferry.service.model.Option("Багаж", 50));
            if (i % 2 == 0) ticket.addOption(new org.ferry.service.model.Option("Питание", 120));
            try {
                terminal.registerTicket(email, ticket);
                i++;
            } catch (DuplicateTicketException | InvalidEmailException e) {
                // Повторяем попытку: в HashMap попадут ровно count новых валидных email.
            }
        }
    }
}
