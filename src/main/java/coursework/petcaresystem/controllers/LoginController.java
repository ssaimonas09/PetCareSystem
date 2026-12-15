package coursework.petcaresystem.controllers;

import coursework.petcaresystem.HelloApplication;
import coursework.petcaresystem.hibernate.CustomHibernate;
import coursework.petcaresystem.model.User;
import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.security.PasswordUtil;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button firstAdminButton;

    private final CustomHibernate hibernate = new CustomHibernate(HelloApplication.entityManagerFactory);

    @Override
    public void initialize(URL url, ResourceBundle resources) {
        boolean firstAccount = !hibernate.hasUsers();
        firstAdminButton.setVisible(firstAccount);
        firstAdminButton.setManaged(firstAccount);
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        passwordField.clear();
        try {
            User user = hibernate.findUserByUsername(username);
            if (user == null || !PasswordUtil.verify(password, user.getPasswordHash()) || user.isBlocked()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Login failed");
                alert.setHeaderText("Invalid credentials or blocked account");
                alert.showAndWait();
                return;
            }
            if (!desktopRoleAllowed(user.getRole())) {
                new Alert(Alert.AlertType.WARNING, "Desktop access is for administrators and company owners.").showAndWait();
                return;
            }
            Stage stage = (Stage) usernameField.getScene().getWindow();
            HelloApplication.showMain(stage, user);
        } catch (RuntimeException | IOException error) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Login error");
            alert.setHeaderText("Could not open the application");
            alert.setContentText(error.getMessage());
            alert.showAndWait();
        }
    }

    static boolean desktopRoleAllowed(UserRole role) {
        return role == UserRole.ADMIN || role == UserRole.COMPANY_OWNER;
    }

    @FXML
    private void handleFirstAdmin() {
        if (hibernate.hasUsers()) {
            firstAdminButton.setVisible(false);
            firstAdminButton.setManaged(false);
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("user-form.fxml"));
            Parent root = loader.load();
            UserFormController controller = loader.getController();
            controller.setUserId(hibernate.nextId("User"));
            controller.restrictToAdmin();
            Stage dialog = new Stage();
            dialog.setTitle("Create first administrator");
            dialog.setScene(new Scene(root));
            dialog.initOwner(usernameField.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.showAndWait();
            User admin = controller.getUser();
            if (admin != null) {
                if (hibernate.hasUsers()) {
                    throw new IllegalStateException("An account was created while this form was open");
                }
                hibernate.create(admin);
                firstAdminButton.setVisible(false);
                firstAdminButton.setManaged(false);
                usernameField.setText(admin.getUsername());
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Administrator created");
                alert.setHeaderText("Log in with the password you entered");
                alert.showAndWait();
            }
        } catch (IOException | RuntimeException error) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Account creation failed");
            alert.setHeaderText("The administrator was not saved");
            alert.setContentText(error.getMessage());
            alert.showAndWait();
        }
    }
}
