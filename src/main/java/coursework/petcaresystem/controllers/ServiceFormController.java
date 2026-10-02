package coursework.petcaresystem.controllers;

import coursework.petcaresystem.model.Service;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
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

    public void setServiceToEdit(Service service) {

        this.serviceId = service.getId();

        serviceNameField.setText(service.getName());
        serviceDescriptionArea.setText(service.getDescription());
        servicePriceField.setText(Double.toString(service.getPrice()));
        serviceDurationField.setText(Integer.toString(service.getDurationMinutes()));
        serviceActiveCheckBox.setSelected(service.isActive());
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

    }

    @FXML
    private void handleSave() {

        if (serviceNameField.getText().isBlank()
                || servicePriceField.getText().isBlank()
                || serviceDurationField.getText().isBlank()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing data");
            alert.setHeaderText("Please fill in all required fields.");
            alert.setContentText("Name, price and duration are required.");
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
