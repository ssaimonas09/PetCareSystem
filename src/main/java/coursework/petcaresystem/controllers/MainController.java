package coursework.petcaresystem.controllers;

import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.model.Pet;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    @FXML
    private TableView<Pet> petTable;

    @FXML
    private TableColumn<Pet, Integer> idColumn;

    @FXML
    private TableColumn<Pet, String> nameColumn;

    @FXML
    private TableColumn<Pet, PetSpecies> speciesColumn;

    @FXML
    private TableColumn<Pet, String> breedColumn;

    @FXML
    private TableColumn<Pet, PetSize> sizeColumn;

    @FXML
    private TableColumn<Pet, String> ownerColumn;

    @FXML
    private Button addPetButton;

    @FXML
    private Button editPetButton;

    @FXML
    private Button deletePetButton;


    private final ObservableList<Pet> pets =
            FXCollections.observableArrayList();


    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

        idColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getId()));

        nameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getName()));

        speciesColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getSpecies()));

        breedColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getBreed()));

        sizeColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getSize()));

        ownerColumn.setCellValueFactory(data -> {

            if (data.getValue().getOwner() == null) {
                return new ReadOnlyStringWrapper("-");
            }

            return new ReadOnlyStringWrapper(
                    data.getValue().getOwner().getFirstName()
                            + " "
                            + data.getValue().getOwner().getLastName()
            );
        });

        petTable.setItems(pets);


        // Kol kas testinis augintinis
        pets.add(new Pet(
                1,
                "Reksas",
                PetSpecies.DOG,
                "Labrador",
                PetSize.LARGE,
                "Testinis augintinis"
        ));
    }


    @FXML
    private void handleAddPet() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/pet-form.fxml"
                    )
            );

            Parent root = loader.load();

            PetFormController controller = loader.getController();

            int nextId = pets.size() + 1;
            controller.setPetId(nextId);

            Stage stage = new Stage();
            stage.setTitle("Add Pet");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Pet newPet = controller.getPet();

            if (newPet != null) {
                pets.add(newPet);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    @FXML
    private void handleDeletePet() {

        Pet selectedPet = petTable.getSelectionModel().getSelectedItem();

        if (selectedPet == null) {
            return;
        }

        pets.remove(selectedPet);
    }
}