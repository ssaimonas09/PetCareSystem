package coursework.petcaresystem.controllers;

import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.model.Reservation;
import coursework.petcaresystem.model.User;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.Pet;
import coursework.petcaresystem.model.Service;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.validation.ReservationRules;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class ReservationFormController implements Initializable {

    @FXML
    private TextField reservationDateField;

    @FXML
    private TextField reservationTimeField;

    @FXML
    private ComboBox<Client> reservationClientComboBox;

    @FXML
    private ComboBox<Pet> reservationPetComboBox;

    @FXML
    private ComboBox<Service> reservationServiceComboBox;

    @FXML
    private ComboBox<Employee> reservationEmployeeComboBox;

    @FXML
    private ComboBox<ReservationStatus> reservationStatusComboBox;

    @FXML
    private Button reservationSaveButton;

    @FXML
    private Button reservationCancelButton;

    private Reservation reservation;
    private Reservation reservationToEdit;
    private int reservationId;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        reservationStatusComboBox.getItems().setAll(ReservationStatus.values());
        reservationStatusComboBox.setValue(ReservationStatus.PENDING);
    }

    public void setReservationId(int reservationId) {
        this.reservationId = reservationId;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public void setReservationToEdit(Reservation reservation) {
        this.reservationToEdit = reservation;
        this.reservationId = reservation.getId();

        reservationDateField.setText(reservation.getDate());
        reservationTimeField.setText(reservation.getTime());
        reservationClientComboBox.setValue(reservation.getClient());
        reservationPetComboBox.setValue(reservation.getPet());
        reservationServiceComboBox.setValue(reservation.getService());
        reservationEmployeeComboBox.setValue(reservation.getEmployee());
        reservationStatusComboBox.setValue(reservation.getStatus());
        reservationStatusComboBox.getItems().removeIf(status ->
                !ReservationRules.canTransition(reservation.getStatus(), status));
    }

    public void setStatusOnly() {
        reservationDateField.setDisable(true);
        reservationTimeField.setDisable(true);
        reservationClientComboBox.setDisable(true);
        reservationPetComboBox.setDisable(true);
        reservationServiceComboBox.setDisable(true);
        reservationEmployeeComboBox.setDisable(true);
    }

    public void setAvailableData(ObservableList<User> users,
                                 ObservableList<Pet> pets,
                                 ObservableList<Service> services) {

        reservationPetComboBox.getItems().setAll(pets);
        reservationServiceComboBox.getItems().setAll(services);

        reservationClientComboBox.getItems().clear();
        reservationEmployeeComboBox.getItems().clear();

        for (User user : users) {

            if (user instanceof Client client) {
                reservationClientComboBox.getItems().add(client);
            }

            if (user instanceof Employee employee) {
                reservationEmployeeComboBox.getItems().add(employee);
            }
        }
    }

    @FXML
    private void handleSave() {

        if (reservationDateField.getText().isBlank()
                || reservationTimeField.getText().isBlank()
                || reservationClientComboBox.getValue() == null
                || reservationPetComboBox.getValue() == null
                || reservationServiceComboBox.getValue() == null
                || reservationEmployeeComboBox.getValue() == null) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing data");
            alert.setHeaderText("Please fill in all required fields.");
            alert.setContentText("Date, time, client, pet, service and employee are required.");
            alert.showAndWait();

            return;
        }

        String date = reservationDateField.getText();
        String time = reservationTimeField.getText();
        Client selectedClient = reservationClientComboBox.getValue();
        Pet selectedPet = reservationPetComboBox.getValue();
        Service selectedService = reservationServiceComboBox.getValue();
        Employee selectedEmployee = reservationEmployeeComboBox.getValue();

        try {
            ReservationRules.validate(date, time, selectedClient, selectedPet, selectedService,
                    selectedEmployee, reservationToEdit == null,
                    reservationToEdit == null ? null : reservationToEdit.getStatus(),
                    reservationStatusComboBox.getValue());
        } catch (IllegalArgumentException error) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Invalid reservation");
            alert.setHeaderText(error.getMessage());
            alert.showAndWait();
            return;
        }

        reservation = new Reservation(
                reservationId,
                date,
                time,
                selectedClient,
                selectedPet,
                selectedService,
                selectedEmployee
        );

        reservation.setStatus(reservationStatusComboBox.getValue());

        Stage stage = (Stage) reservationSaveButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) reservationCancelButton.getScene().getWindow();
        stage.close();
    }
}
