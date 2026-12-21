package org.ferry.service;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import org.ferry.service.billing.FerryTerminal;
import org.ferry.service.repository.TicketRepository;
import org.ferry.service.service.EmailNotification;
import org.ferry.service.ui.MainController;

public class FerryApp extends Application {
    // ЗАЩИТА 4.2. После init() JavaFX вызывает start() в потоке интерфейса.
    // После закрытия окна вызывается stop(). JDBC-соединения закрывает сам репозиторий.
    @Override
    public void start(Stage stage) {
        try {
            var repo = new TicketRepository("jdbc:h2:./data/skyservice_db");
            repo.initDatabase();
            var loader = new FXMLLoader(getClass().getResource("/view/main_view.fxml"));
            loader.setController(new MainController(new FerryTerminal(repo, new EmailNotification())));
            stage.setScene(new Scene(loader.load()));
            stage.setTitle("Ferry Service | Касса");
            stage.setMinWidth(890);
            stage.setMinHeight(560);
            stage.show();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Не удалось открыть кассу. " + e.getMessage()).showAndWait();
        }
    }
}
