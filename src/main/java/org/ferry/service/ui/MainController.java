package org.ferry.service.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.ferry.service.billing.FerryTerminal;
import org.ferry.service.model.*;
import org.ferry.service.exception.PromoCodeExpiredException;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MainController {
    private final FerryTerminal terminal;
    @FXML private TextField owner, email, phone, route, price, balance, quantity;
    @FXML private ComboBox<String> kind, fare, vehicle;
    @FXML private CheckBox meal, bag, wifi;
    @FXML private TableView<FerryTicket> table;
    @FXML private Label stats;

    public MainController(FerryTerminal terminal) {
        this.terminal = terminal;
    }

    // ЗАЩИТА. FXMLLoader сначала связывает поля с fx:id, потом вызывает initialize.
    @FXML private void initialize() {
        kind.getItems().addAll("Пассажирский", "Транспортный");
        fare.getItems().addAll("эконом", "обычный", "комфорт");
        vehicle.getItems().addAll("Автомобиль", "Мотоцикл");
        vehicle.disableProperty().bind(kind.valueProperty().isNotEqualTo("Транспортный"));
        quantity.disableProperty().bind(vehicle.disableProperty());
        clearForm();

        var number = new TableColumn<FerryTicket, Void>("№");
        number.setPrefWidth(42);
        number.setSortable(false);
        number.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : String.valueOf(getIndex() + 1));
            }
        });
        table.getColumns().add(number);
        column("Владелец", 130, FerryTicket::getOwnerName);
        column("Email", 165, FerryTicket::getEmail);
        column("Телефон", 120, FerryTicket::getPhone);
        column("Тип", 125, t -> t instanceof VehicleTicket v
                ? ("car".equals(v.getCarPlace().getVehicleType()) ? "Авто" : "Мото") + " × " + v.getVehicleCount()
                : "Пассажирский");
        column("Класс", 90, FerryTicket::getTicketClass);
        column("Цена, ₽", 95, t -> {
            try {
                return money(t.calculateFinalPrice());
            } catch (PromoCodeExpiredException e) {
                return "Скидка истекла";
            }
        });
        var status = column("Статус", 112, t -> t.isPaid() ? "Оплачено" : "Не оплачено");
        status.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty ? null : value);
                setStyle(empty ? "" : "-fx-text-fill: " + ("Оплачено".equals(value) ? "#137343" : "#b33532"));
            }
        });
        column("Услуги", 155, t -> t.getOptions().isEmpty() ? "–" :
                t.getOptions().stream().map(Option::name).collect(Collectors.joining(", ")));
        column("Маршрут", 175, FerryTicket::getRouteName);
        column("Баланс, ₽", 110, t -> money(t.getBalance()));
        refresh();
    }

    private TableColumn<FerryTicket, String> column(String title, int width, Function<FerryTicket, String> read) {
        var col = new TableColumn<FerryTicket, String>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(row -> new SimpleStringProperty(read.apply(row.getValue())));
        table.getColumns().add(col);
        return col;
    }

    private String money(double value) {
        return String.format("%.2f", value);
    }

    private void clearForm() {
        for (var field : List.of(owner, email, phone, route, price, balance, quantity)) field.clear();
        for (var box : List.of(meal, bag, wifi)) box.setSelected(false);
        kind.getSelectionModel().selectFirst();
        fare.getSelectionModel().select("обычный");
        vehicle.getSelectionModel().selectFirst();
    }

    // ЗАЩИТА. Контроллер собирает данные формы. Расчёт цены остаётся в модели.
    @FXML private void register() {
        try {
            double cost = Double.parseDouble(price.getText().strip().replace(',', '.'));
            double funds = Double.parseDouble(balance.getText().strip().replace(',', '.'));
            FerryTicket ticket;
            if (vehicle.isDisabled()) {
                ticket = new PassengerTicket(owner.getText(), route.getText(), cost, fare.getValue(), funds);
            } else {
                String type = "Автомобиль".equals(vehicle.getValue()) ? "car" : "motorcycle";
                ticket = new VehicleTicket(owner.getText(), route.getText(), cost, fare.getValue(),
                        new CarPlace(type, 0), Integer.parseInt(quantity.getText().strip()), funds);
            }
            ticket.setPhone(phone.getText().strip());
            if (meal.isSelected()) ticket.addOption(new Option("Питание", 300));
            if (bag.isSelected()) ticket.addOption(new Option("Багаж", 150));
            if (wifi.isSelected()) ticket.addOption(new Option("Wi-Fi", 100));
            terminal.registerTicket(email.getText().strip(), ticket);
            clearForm();
            refresh();
        } catch (NumberFormatException e) {
            error("Введите цену и баланс числами, количество транспорта целым числом.");
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    @FXML private void pay() {
        var ticket = table.getSelectionModel().getSelectedItem();
        if (ticket == null) {
            error("Выберите билет в таблице.");
            return;
        }
        try {
            double amount = terminal.processPaymentByEmail(ticket.getEmail());
            refresh();
            new Alert(Alert.AlertType.INFORMATION, "Списано " + money(amount)
                    + " ₽. Уведомление для " + ticket.getEmail() + " выведено в журнал (имитация email).").showAndWait();
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    // ObservableList передаёт таблице обновлённые данные после записи в H2.
    @FXML private void refresh() {
        try {
            table.setItems(FXCollections.observableArrayList(terminal.getTickets()));
            table.sort();
            stats.setText("Клиентов: " + terminal.getRegisteredCount() + "     Прогноз выручки: "
                    + money(terminal.calculateTotalRevenue()) + " ₽");
        } catch (Exception e) {
            stats.setText("Статистика недоступна");
            error(e.getMessage());
        }
    }

    private void error(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
