package coursework.petcaresystem.controllers;

import coursework.petcaresystem.model.Service;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.User;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class ServiceFormController implements Initializable {

    @FXML
    private TextField serviceNameField;

    @FXML
    private TextArea serviceDescriptionArea;

    @FXML
    private TextField servicePriceField;

    @FXML
    private TextField serviceDurationField;

    @FXML
    private ComboBox<Company> serviceCompanyComboBox;

    @FXML
    private ListView<Employee> serviceEmployeeListView;

    @FXML
    private CheckBox serviceActiveCheckBox;

    @FXML
    private Button serviceSaveButton;

    @FXML
    private Button serviceCancelButton;

    private Service service;
    private int serviceId;

    public void setServiceId(int serviceId) {
        this.serviceId = serviceId;
    }

    public Service getService() {
        return service;
    }

    public void setAvailableCompanies(ObservableList<Company> companies) {
        serviceCompanyComboBox.getItems().setAll(companies);
    }

    public Company getSelectedCompany() {
        return serviceCompanyComboBox.getValue();
    }

    public void setAvailableEmployees(ObservableList<User> users) {
        serviceEmployeeListView.getItems().clear();

        for (User user : users) {
            if (user instanceof Employee employee) {
                serviceEmployeeListView.getItems().add(employee);
            }
        }
    }

    public ObservableList<Employee> getSelectedEmployees() {
        return serviceEmployeeListView.getSelectionModel().getSelectedItems();
    }

    public void setServiceToEdit(Service service) {

        this.serviceId = service.getId();

        serviceNameField.setText(service.getName());
        serviceDescriptionArea.setText(service.getDescription());
        servicePriceField.setText(Double.toString(service.getPrice()));
        serviceDurationField.setText(Integer.toString(service.getDurationMinutes()));
        serviceCompanyComboBox.setValue(service.getCompany());
        serviceActiveCheckBox.setSelected(service.isActive());

        serviceEmployeeListView.getSelectionModel().clearSelection();

        for (Employee employee : service.getEmployees()) {
            serviceEmployeeListView.getSelectionModel().select(employee);
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        serviceEmployeeListView.getSelectionModel()
                .setSelectionMode(SelectionMode.MULTIPLE);
    }

    @FXML
    private void handleSave() {

        if (serviceNameField.getText().isBlank()
                || servicePriceField.getText().isBlank()
                || serviceDurationField.getText().isBlank()
                || serviceCompanyComboBox.getValue() == null) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing data");
            alert.setHeaderText("Please fill in all required fields.");
            alert.setContentText("Name, price, duration and company are required.");
            alert.showAndWait();

            return;
        }

        double price;
        int durationMinutes;

        try {
            price = Double.parseDouble(servicePriceField.getText());
            durationMinutes = Integer.parseInt(serviceDurationField.getText());
        } catch (NumberFormatException e) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Invalid data");
            alert.setHeaderText("Please enter valid numbers.");
            alert.setContentText("Price must be a number and duration must be a whole number.");
            alert.showAndWait();

            return;
        }

        if (!Double.isFinite(price) || price < 0 || durationMinutes <= 0) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Invalid data");
            alert.setHeaderText("Price must be nonnegative and duration must be positive.");
            alert.showAndWait();
            return;
        }

        for (Employee employee : getSelectedEmployees()) {
            if (employee.getCompany() == null
                    || employee.getCompany().getId() != serviceCompanyComboBox.getValue().getId()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Invalid employee");
                alert.setHeaderText("Assigned employees must work for the selected company.");
                alert.showAndWait();
                return;
            }
        }

        service = new Service(
                serviceId,
                serviceNameField.getText(),
                serviceDescriptionArea.getText(),
                price,
                durationMinutes,
                serviceActiveCheckBox.isSelected()
        );

        Stage stage = (Stage) serviceSaveButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) serviceCancelButton.getScene().getWindow();
        stage.close();
    }
}
