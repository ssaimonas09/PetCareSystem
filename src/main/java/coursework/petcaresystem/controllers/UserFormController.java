package coursework.petcaresystem.controllers;

import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.model.User;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.CompanyOwner;
import coursework.petcaresystem.model.Administrator;
import coursework.petcaresystem.model.Company;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class UserFormController implements Initializable {

    @FXML
    private ComboBox<UserRole> userRoleComboBox;

    @FXML
    private TextField userUsernameField;

    @FXML
    private PasswordField userPasswordField;

    @FXML
    private TextField userFirstNameField;

    @FXML
    private TextField userLastNameField;

    @FXML
    private TextField userEmailField;

    @FXML
    private TextField userPhoneField;

    @FXML
    private ComboBox<Company> userCompanyComboBox;

    @FXML
    private TextArea userDescriptionArea;

    @FXML
    private CheckBox userActiveCheckBox;

    @FXML
    private CheckBox userBlockedCheckBox;

    @FXML
    private Button userSaveButton;

    @FXML
    private Button userCancelButton;

    private User user;
    private int userId;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

        userRoleComboBox.getItems().setAll(UserRole.values());
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public User getUser() {
        return user;
    }

    public void setAvailableCompanies(ObservableList<Company> companies) {
        userCompanyComboBox.getItems().setAll(companies);
    }

    public Company getSelectedCompany() {
        return userCompanyComboBox.getValue();
    }

    public void setUserToEdit(User user) {

        this.userId = user.getId();

        userRoleComboBox.setValue(user.getRole());
        userRoleComboBox.setDisable(true);
        userUsernameField.setText(user.getUsername());
        userPasswordField.setText(user.getPasswordHash());
        userFirstNameField.setText(user.getFirstName());
        userLastNameField.setText(user.getLastName());
        userEmailField.setText(user.getEmail());
        userPhoneField.setText(user.getPhone());
        userBlockedCheckBox.setSelected(user.isBlocked());

        userDescriptionArea.setText("");
        userActiveCheckBox.setSelected(false);
        userCompanyComboBox.setValue(null);

        if (user instanceof Employee employee) {
            userDescriptionArea.setText(employee.getDescription());
            userActiveCheckBox.setSelected(employee.isActive());
            userCompanyComboBox.setValue(employee.getCompany());
        }

        if (user instanceof CompanyOwner companyOwner) {
            userCompanyComboBox.setValue(companyOwner.getCompany());
        }
    }

    @FXML
    private void handleSave() {

        if (userRoleComboBox.getValue() == null
                || userUsernameField.getText().isBlank()
                || userPasswordField.getText().isBlank()
                || userFirstNameField.getText().isBlank()
                || userLastNameField.getText().isBlank()
                || userEmailField.getText().isBlank()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing data");
            alert.setHeaderText("Please fill in all required fields.");
            alert.setContentText("User type, username, password, first name, last name and email are required.");
            alert.showAndWait();

            return;
        }

        UserRole role = userRoleComboBox.getValue();
        String username = userUsernameField.getText();
        String password = userPasswordField.getText();
        String firstName = userFirstNameField.getText();
        String lastName = userLastNameField.getText();
        String email = userEmailField.getText();
        String phone = userPhoneField.getText();
        boolean blocked = userBlockedCheckBox.isSelected();

        if (role == UserRole.CLIENT) {

            user = new Client(
                    userId,
                    username,
                    password,
                    firstName,
                    lastName,
                    email,
                    phone,
                    blocked
            );

        } else if (role == UserRole.EMPLOYEE) {

            user = new Employee(
                    userId,
                    username,
                    password,
                    firstName,
                    lastName,
                    email,
                    phone,
                    userDescriptionArea.getText(),
                    userActiveCheckBox.isSelected(),
                    blocked
            );

        } else if (role == UserRole.COMPANY_OWNER) {

            user = new CompanyOwner(
                    userId,
                    username,
                    password,
                    firstName,
                    lastName,
                    email,
                    phone,
                    blocked
            );

        } else if (role == UserRole.ADMIN) {

            user = new Administrator(
                    userId,
                    username,
                    password,
                    firstName,
                    lastName,
                    email,
                    phone,
                    blocked
            );
        }

        Stage stage = (Stage) userSaveButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) userCancelButton.getScene().getWindow();
        stage.close();
    }
}
