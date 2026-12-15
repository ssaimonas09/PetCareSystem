package coursework.petcaresystem;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import coursework.petcaresystem.controllers.MainController;
import coursework.petcaresystem.model.User;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {

    public static EntityManagerFactory entityManagerFactory;

    @Override
    public void start(Stage stage) throws IOException {
        entityManagerFactory =
                Persistence.createEntityManagerFactory("PetCare");

        showLogin(stage);
    }

    public static void showLogin(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("login-view.fxml"));
        stage.setScene(new Scene(loader.load()));
        stage.setTitle("Pet Care System - Login");
        stage.show();
    }

    public static void showMain(Stage stage, User user) throws IOException {
        if (user == null || user.isBlocked() ||
                user.getRole() != coursework.petcaresystem.enums.UserRole.ADMIN &&
                user.getRole() != coursework.petcaresystem.enums.UserRole.COMPANY_OWNER) {
            throw new IllegalArgumentException("Desktop access is for administrators and company owners.");
        }
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(loader.load(), 900, 600);
        MainController controller = loader.getController();
        controller.setCurrentUser(user);
        stage.setScene(scene);
        stage.setTitle("Pet Care System");
        stage.show();
    }

    @Override
    public void stop() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
    }

    public static void main(String[] args) {
        launch();
    }
}
