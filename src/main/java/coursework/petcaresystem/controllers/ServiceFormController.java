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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

public class ServiceFormController implements Initializable {

    @FXML
    private ScrollPane serviceScrollPane;

    @FXML
    private TextField serviceNameField;

    @FXML
    private TextArea serviceDescriptionArea;
    @FXML private TextField serviceTypeField;
    @FXML private TextField serviceSpeciesField;
    @FXML private TextField serviceSizesField;
    @FXML private TextField serviceLocationField;

    @FXML
    private TextField servicePriceField;

    @FXML
    private TextField serviceDurationField;

    @FXML
    private ComboBox<String> serviceDurationUnitComboBox;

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
        serviceTypeField.setText(Objects.toString(service.getServiceType(), ""));
        serviceSpeciesField.setText(Objects.toString(service.getAllowedSpecies(), ""));
        serviceSizesField.setText(Objects.toString(service.getAllowedSizes(), ""));
        serviceLocationField.setText(Objects.toString(service.getLocationType(), ""));
        servicePriceField.setText(String.format(Locale.ROOT, "%.2f", service.getPrice()));
        if (service.getDurationMinutes() % 60 == 0) {
            serviceDurationField.setText(Integer.toString(service.getDurationMinutes() / 60));
            serviceDurationUnitComboBox.setValue("Hours");
        } else {
            serviceDurationField.setText(Integer.toString(service.getDurationMinutes()));
            serviceDurationUnitComboBox.setValue("Minutes");
        }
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
        serviceDurationUnitComboBox.getItems().addAll("Minutes", "Hours");
        serviceDurationUnitComboBox.setValue("Minutes");
    }

    @FXML
    private void handleSave() {
        try {
            saveService();
        } catch (RuntimeException error) {
            showWarning("Save failed", "The service was not saved.",
                    error.getMessage() == null ? error.toString() : error.getMessage());
        }
    }

    private void saveService() {

        if (serviceNameField.getText().isBlank()
                || servicePriceField.getText().isBlank()
                || serviceDurationField.getText().isBlank()
                || serviceCompanyComboBox.getValue() == null) {

            if (serviceNameField.getText().isBlank()) {
                serviceScrollPane.setVvalue(0.0);
                serviceNameField.requestFocus();
            } else if (servicePriceField.getText().isBlank()) {
                servicePriceField.requestFocus();
            } else if (serviceDurationField.getText().isBlank()) {
                serviceDurationField.requestFocus();
            } else {
                serviceCompanyComboBox.requestFocus();
            }

            showWarning("Missing data", "Please fill in all required fields.",
                    "Name, price, duration and company are required.");

            return;
        }

        double price;
        int durationInput;

        try {
            price = Double.parseDouble(servicePriceField.getText());
            durationInput = Integer.parseInt(serviceDurationField.getText().trim());
        } catch (NumberFormatException e) {

            showWarning("Invalid data", "Please enter valid numbers.",
                    "Price must be a number in euros; duration must be a whole number of minutes or hours.");

            return;
        }

        if (!Double.isFinite(price) || price < 0 || price > 999_999.99) {
            showWarning("Invalid data", "Invalid price.",
                    "Enter a price from 0 to 999999.99 euros.");
            return;
        }

        long durationInMinutes = "Hours".equals(serviceDurationUnitComboBox.getValue())
                ? (long) durationInput * 60 : durationInput;
        if (durationInMinutes <= 0 || durationInMinutes > 10_080) {
            showWarning("Invalid data", "Invalid duration.",
                    "Enter 1–10080 minutes or 1–168 hours (up to 7 days).");
            return;
        }
        int durationMinutes = (int) durationInMinutes;
        String serviceType = fieldText(serviceTypeField);
        String species = fieldText(serviceSpeciesField).toUpperCase(Locale.ROOT).replace(" ", "");
        String sizes = fieldText(serviceSizesField).toUpperCase(Locale.ROOT).replace(" ", "");
        String location = fieldText(serviceLocationField);
        try {
            if (!species.isEmpty()) for (String entry : species.split(",")) coursework.petcaresystem.enums.PetSpecies.valueOf(entry);
            if (!sizes.isEmpty()) for (String entry : sizes.split(",")) coursework.petcaresystem.enums.PetSize.valueOf(entry);
        } catch (IllegalArgumentException error) {
            showWarning("Invalid data", "Invalid species or size.",
                    "Use valid species and sizes separated by commas.");
            return;
        }
        if (serviceType.length() > 80 || location.length() > 80) {
            showWarning("Invalid data", "Text is too long.",
                    "Service type and location must be at most 80 characters.");
            return;
        }

        for (Employee employee : getSelectedEmployees()) {
            if (employee.getCompany() == null
                    || employee.getCompany().getId() != serviceCompanyComboBox.getValue().getId()) {
                showWarning("Invalid employee",
                        "Assigned employees must work for the selected company.",
                        "Clear the employee selection or select an employee from "
                                + serviceCompanyComboBox.getValue().getName() + ".");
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
        service.setServiceType(serviceType);
        service.setAllowedSpecies(species.isEmpty() ? null : species);
        service.setAllowedSizes(sizes.isEmpty() ? null : sizes);
        service.setLocationType(location);

        Stage stage = (Stage) serviceSaveButton.getScene().getWindow();
        stage.close();
    }

    private String fieldText(TextField field) {
        return Objects.toString(field.getText(), "").trim();
    }

    private void showWarning(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.initOwner(serviceSaveButton.getScene().getWindow());
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) serviceCancelButton.getScene().getWindow();
        stage.close();
    }
}
