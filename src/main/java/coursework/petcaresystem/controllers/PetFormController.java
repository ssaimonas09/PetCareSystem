package coursework.petcaresystem.controllers;

import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.model.Pet;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.User;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class PetFormController implements Initializable {

    @FXML
    private TextField nameField;

    @FXML
    private ComboBox<PetSpecies> speciesComboBox;

    @FXML
    private TextField breedField;

    @FXML
    private ComboBox<PetSize> sizeComboBox;

    @FXML
    private ComboBox<Client> petOwnerComboBox;

    @FXML
    private TextArea descriptionArea;

    @FXML
    private Button saveButton;

    @FXML
    private Button cancelButton;

    private Pet pet;
    private int petId;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

        speciesComboBox.getItems().setAll(PetSpecies.values());
        sizeComboBox.getItems().setAll(PetSize.values());
    }

    public void setPetId(int petId) {
        this.petId = petId;
    }

    public Pet getPet() {
        return pet;
    }

    public Client getSelectedOwner() {
        return petOwnerComboBox.getValue();
    }

    public void setAvailableClients(ObservableList<User> users) {

        petOwnerComboBox.getItems().clear();

        for (User user : users) {
            if (user instanceof Client client) {
                petOwnerComboBox.getItems().add(client);
            }
        }
    }

    public void restrictToClient(Client currentClient) {
        Client owner = null;
        for (Client client : petOwnerComboBox.getItems()) {
            if (client.getId() == currentClient.getId()) {
                owner = client;
            }
        }
        petOwnerComboBox.getItems().clear();
        if (owner != null) {
            petOwnerComboBox.getItems().add(owner);
            petOwnerComboBox.setValue(owner);
        }
        petOwnerComboBox.setDisable(true);
    }

    public void setPetToEdit(Pet pet) {

        this.petId = pet.getId();

        nameField.setText(pet.getName());
        speciesComboBox.setValue(pet.getSpecies());
        breedField.setText(pet.getBreed());
        sizeComboBox.setValue(pet.getSize());
        petOwnerComboBox.setValue(pet.getOwner());
        descriptionArea.setText(pet.getDescription());
    }

    @FXML
    private void handleSave() {

        if (nameField.getText().isBlank()
                || speciesComboBox.getValue() == null
                || breedField.getText().isBlank()
                || sizeComboBox.getValue() == null
                || petOwnerComboBox.getValue() == null) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing data");
            alert.setHeaderText("Please fill in all required fields.");
            alert.setContentText("Name, species, breed, size and owner are required.");
            alert.showAndWait();

            return;
        }

        pet = new Pet(
                petId,
                nameField.getText(),
                speciesComboBox.getValue(),
                breedField.getText(),
                sizeComboBox.getValue(),
                descriptionArea.getText()
        );

        Stage stage = (Stage) saveButton.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}
