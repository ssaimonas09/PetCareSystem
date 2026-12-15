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
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class ReservationFormController implements Initializable {

    @FXML
    private DatePicker reservationDatePicker;

    @FXML
    private ComboBox<String> reservationHourComboBox;

    @FXML
    private ComboBox<String> reservationMinuteComboBox;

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

        for (int hour = 0; hour < 24; hour++) {
            if (hour < 10) {
                reservationHourComboBox.getItems().add("0" + hour);
            } else {
                reservationHourComboBox.getItems().add(Integer.toString(hour));
            }
        }

        for (int minute = 0; minute < 60; minute++) {
            if (minute < 10) {
                reservationMinuteComboBox.getItems().add("0" + minute);
            } else {
                reservationMinuteComboBox.getItems().add(Integer.toString(minute));
            }
        }
        reservationHourComboBox.setValue("10");
        reservationMinuteComboBox.setValue("00");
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

        reservationDatePicker.setValue(LocalDate.parse(reservation.getDate()));
        reservationHourComboBox.setValue(reservation.getTime().substring(0, 2));
        reservationMinuteComboBox.setValue(reservation.getTime().substring(3, 5));
        reservationClientComboBox.setValue(reservation.getClient());
        reservationPetComboBox.setValue(reservation.getPet());
        reservationServiceComboBox.setValue(reservation.getService());
        reservationEmployeeComboBox.setValue(reservation.getEmployee());
        reservationStatusComboBox.setValue(reservation.getStatus());
        reservationStatusComboBox.getItems().removeIf(status ->
                !ReservationRules.canTransition(reservation.getStatus(), status));
    }

    public void setStatusOnly() {
        reservationDatePicker.setDisable(true);
        reservationHourComboBox.setDisable(true);
        reservationMinuteComboBox.setDisable(true);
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

    public void restrictToClient(Client currentClient) {
        Client clientToSelect = null;
        for (Client client : reservationClientComboBox.getItems()) {
            if (client.getId() == currentClient.getId()) {
                clientToSelect = client;
            }
        }
        reservationClientComboBox.getItems().clear();
        if (clientToSelect != null) {
            reservationClientComboBox.getItems().add(clientToSelect);
            reservationClientComboBox.setValue(clientToSelect);
        }
        reservationClientComboBox.setDisable(true);

        ObservableList<Pet> ownPets = FXCollections.observableArrayList();
        for (Pet pet : reservationPetComboBox.getItems()) {
            if (pet.getOwner() != null && pet.getOwner().getId() == currentClient.getId()) {
                ownPets.add(pet);
            }
        }
        reservationPetComboBox.getItems().setAll(ownPets);
        reservationStatusComboBox.setDisable(true);
    }

    @FXML
    private void handleSave() {

        if (reservationDatePicker.getValue() == null
                || reservationHourComboBox.getValue() == null
                || reservationMinuteComboBox.getValue() == null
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

        String date = reservationDatePicker.getValue().toString();
        String time = reservationHourComboBox.getValue() + ":" + reservationMinuteComboBox.getValue();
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

        ReservationStatus nextStatus = reservationStatusComboBox.getValue();
        reservation.setStatus(nextStatus);
        if (reservationToEdit != null
                && (nextStatus == ReservationStatus.REJECTED || nextStatus == ReservationStatus.CANCELLED)) {
            reservation.setStatusReason(reservationToEdit.getStatusReason());
        }

        Stage stage = (Stage) reservationSaveButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) reservationCancelButton.getScene().getWindow();
        stage.close();
    }
}
