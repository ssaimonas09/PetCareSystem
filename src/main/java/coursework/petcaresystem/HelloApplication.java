package coursework.petcaresystem;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {

    public static EntityManagerFactory entityManagerFactory;

    @Override
    public void start(Stage stage) throws IOException {
        entityManagerFactory =
                Persistence.createEntityManagerFactory("PetCare");

        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 900, 600);
        stage.setTitle("Pet Care System");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
