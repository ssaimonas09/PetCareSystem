package coursework.petcaresystem.controllers;

import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.model.User;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.CompanyOwner;
import coursework.petcaresystem.model.Administrator;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.security.PasswordUtil;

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
import javafx.scene.layout.VBox;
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
    private VBox companyFields;

    @FXML
    private VBox employeeFields;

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
    private User userToEdit;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

        userRoleComboBox.getItems().setAll(UserRole.values());
        userRoleComboBox.valueProperty().addListener((observable, oldRole, newRole) -> showRelatedFields());
        showRelatedFields();
    }

    @FXML
    public void showRelatedFields() {
        UserRole role = userRoleComboBox.getValue();
        boolean showCompany = role == UserRole.EMPLOYEE || role == UserRole.COMPANY_OWNER;
        boolean showEmployee = role == UserRole.EMPLOYEE;
        companyFields.setVisible(showCompany);
        companyFields.setManaged(showCompany);
        employeeFields.setVisible(showEmployee);
        employeeFields.setManaged(showEmployee);
    }

    public void restrictToAdmin() {
        userRoleComboBox.getItems().setAll(UserRole.ADMIN);
        userRoleComboBox.setValue(UserRole.ADMIN);
        userRoleComboBox.setDisable(true);
        userSaveButton.setText("Create administrator");
    }

    public void restrictToClient() {
        userRoleComboBox.getItems().setAll(UserRole.CLIENT);
        userRoleComboBox.setValue(UserRole.CLIENT);
        userRoleComboBox.setDisable(true);
        userBlockedCheckBox.setSelected(false);
        userBlockedCheckBox.setVisible(false);
        userBlockedCheckBox.setManaged(false);
        userSaveButton.setText("Register");
    }

    public void restrictToEmployee(Company company) {
        userRoleComboBox.getItems().setAll(UserRole.EMPLOYEE);
        userRoleComboBox.setValue(UserRole.EMPLOYEE);
        userRoleComboBox.setDisable(true);
        userCompanyComboBox.getItems().setAll(company);
        userCompanyComboBox.setValue(company);
        userCompanyComboBox.setDisable(true);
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

        this.userToEdit = user;
        this.userId = user.getId();

        userRoleComboBox.setValue(user.getRole());
        userRoleComboBox.setDisable(true);
        showRelatedFields();
        userUsernameField.setText(user.getUsername());
        userPasswordField.clear();
        userPasswordField.setPromptText("Leave blank to keep current password");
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
                || (userToEdit == null && userPasswordField.getText().isBlank())
                || userFirstNameField.getText().isBlank()
                || userLastNameField.getText().isBlank()
                || userEmailField.getText().isBlank()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing data");
            alert.setHeaderText("Please fill in all required fields.");
            alert.setContentText("User type, username, first name, last name and email are required. New users also need a password.");
            alert.showAndWait();

            return;
        }

        UserRole role = userRoleComboBox.getValue();
        if (!userEmailField.getText().trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Invalid email");
            alert.setHeaderText("Enter a valid email address.");
            alert.showAndWait();
            return;
        }
        if ((role == UserRole.EMPLOYEE || role == UserRole.COMPANY_OWNER)
                && userCompanyComboBox.getValue() == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing company");
            alert.setHeaderText("Select a company for this user.");
            alert.showAndWait();
            return;
        }
        String username = userUsernameField.getText().trim();
        String password = userPasswordField.getText().isBlank()
                ? userToEdit.getPasswordHash()
                : PasswordUtil.hash(userPasswordField.getText());
        userPasswordField.clear();
        String firstName = userFirstNameField.getText();
        String lastName = userLastNameField.getText();
        String email = userEmailField.getText().trim();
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
