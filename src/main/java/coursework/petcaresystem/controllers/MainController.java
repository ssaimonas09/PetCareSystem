package coursework.petcaresystem.controllers;

import coursework.petcaresystem.HelloApplication;
import coursework.petcaresystem.hibernate.GenericHibernate;
import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.model.Pet;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.model.Service;
import coursework.petcaresystem.model.User;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.Administrator;
import coursework.petcaresystem.model.Reservation;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.CompanyOwner;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    private GenericHibernate genericHibernate =
            new GenericHibernate(HelloApplication.entityManagerFactory);

    @FXML
    private TableView<Reservation> reservationTable;

    @FXML
    private TableColumn<Reservation, Integer> reservationIdColumn;

    @FXML
    private TableColumn<Reservation, String> reservationDateColumn;

    @FXML
    private TableColumn<Reservation, String> reservationTimeColumn;

    @FXML
    private TableColumn<Reservation, String> reservationClientColumn;

    @FXML
    private TableColumn<Reservation, String> reservationPetColumn;

    @FXML
    private TableColumn<Reservation, String> reservationServiceColumn;

    @FXML
    private TableColumn<Reservation, String> reservationEmployeeColumn;

    @FXML
    private TableColumn<Reservation, ReservationStatus> reservationStatusColumn;

    @FXML
    private Button addReservationButton;

    @FXML
    private Button editReservationButton;

    @FXML
    private Button deleteReservationButton;

    @FXML
    private TableView<User> userTable;

    @FXML
    private TableColumn<User, Integer> userIdColumn;

    @FXML
    private TableColumn<User, String> userUsernameColumn;

    @FXML
    private TableColumn<User, String> userFirstNameColumn;

    @FXML
    private TableColumn<User, String> userLastNameColumn;

    @FXML
    private TableColumn<User, String> userEmailColumn;

    @FXML
    private TableColumn<User, String> userPhoneColumn;

    @FXML
    private TableColumn<User, UserRole> userRoleColumn;

    @FXML
    private TableColumn<User, Boolean> userBlockedColumn;

    @FXML
    private Button addUserButton;

    @FXML
    private Button editUserButton;

    @FXML
    private Button deleteUserButton;

    @FXML
    private TableView<Service> serviceTable;

    @FXML
    private TableColumn<Service, Integer> serviceIdColumn;

    @FXML
    private TableColumn<Service, String> serviceNameColumn;

    @FXML
    private TableColumn<Service, String> serviceDescriptionColumn;

    @FXML
    private TableColumn<Service, Double> servicePriceColumn;

    @FXML
    private TableColumn<Service, Integer> serviceDurationColumn;

    @FXML
    private TableColumn<Service, Boolean> serviceActiveColumn;

    @FXML
    private Button addServiceButton;

    @FXML
    private Button editServiceButton;

    @FXML
    private Button deleteServiceButton;

    @FXML
    private TableView<Company> companyTable;

    @FXML
    private TableColumn<Company, Integer> companyIdColumn;

    @FXML
    private TableColumn<Company, String> companyNameColumn;

    @FXML
    private TableColumn<Company, String> companyCityColumn;

    @FXML
    private TableColumn<Company, String> companyAddressColumn;

    @FXML
    private TableColumn<Company, String> companyDescriptionColumn;

    @FXML
    private TableColumn<Company, Boolean> companyActiveColumn;

    @FXML
    private TableColumn<Company, String> companyOwnerColumn;

    @FXML
    private Button addCompanyButton;

    @FXML
    private Button editCompanyButton;

    @FXML
    private Button deleteCompanyButton;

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

    private final ObservableList<Company> companies =
            FXCollections.observableArrayList();

    private final ObservableList<Service> services =
            FXCollections.observableArrayList();

    private final ObservableList<User> users =
            FXCollections.observableArrayList();

    private final ObservableList<Reservation> reservations =
            FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

        // PET LENTELĖ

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


        // COMPANY LENTELĖ

        companyIdColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getId()));

        companyNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getName()));

        companyCityColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getCity()));

        companyAddressColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getAddress()));

        companyDescriptionColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getDescription()));

        companyActiveColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().isActive()));

        companyOwnerColumn.setCellValueFactory(data -> {

            if (data.getValue().getOwner() == null) {
                return new ReadOnlyStringWrapper("-");
            }

            return new ReadOnlyStringWrapper(
                    data.getValue().getOwner().getFirstName()
                            + " "
                            + data.getValue().getOwner().getLastName()
            );
        });

        companyTable.setItems(companies);


        // SERVICE LENTELĖ

        serviceIdColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getId()));

        serviceNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getName()));

        serviceDescriptionColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getDescription()));

        servicePriceColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getPrice()));

        serviceDurationColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getDurationMinutes()));

        serviceActiveColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().isActive()));

        serviceTable.setItems(services);


        // USER LENTELĖ

        userIdColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getId()));

        userUsernameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getUsername()));

        userFirstNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getFirstName()));

        userLastNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getLastName()));

        userEmailColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getEmail()));

        userPhoneColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getPhone()));

        userRoleColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getRole()));

        userBlockedColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().isBlocked()));

        userTable.setItems(users);


        // RESERVATION LENTELĖ

        reservationIdColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getId()));

        reservationDateColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getDate()));

        reservationTimeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getTime()));

        reservationClientColumn.setCellValueFactory(data -> {

            if (data.getValue().getClient() == null) {
                return new ReadOnlyStringWrapper("-");
            }

            return new ReadOnlyStringWrapper(
                    data.getValue().getClient().getFirstName()
                            + " "
                            + data.getValue().getClient().getLastName()
            );
        });

        reservationPetColumn.setCellValueFactory(data -> {

            if (data.getValue().getPet() == null) {
                return new ReadOnlyStringWrapper("-");
            }

            return new ReadOnlyStringWrapper(
                    data.getValue().getPet().getName()
            );
        });

        reservationServiceColumn.setCellValueFactory(data -> {

            if (data.getValue().getService() == null) {
                return new ReadOnlyStringWrapper("-");
            }

            return new ReadOnlyStringWrapper(
                    data.getValue().getService().getName()
            );
        });

        reservationEmployeeColumn.setCellValueFactory(data -> {

            if (data.getValue().getEmployee() == null) {
                return new ReadOnlyStringWrapper("-");
            }

            return new ReadOnlyStringWrapper(
                    data.getValue().getEmployee().getFirstName()
                            + " "
                            + data.getValue().getEmployee().getLastName()
            );
        });

        reservationStatusColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getStatus()));

        reservationTable.setItems(reservations);


        // Testinis klientas
        users.add(new Client(
                1,
                "client1",
                "test-client-hash",
                "Jonas",
                "Jonaitis",
                "client@example.com",
                "+37060000001",
                false
        ));


        // Testinis administratorius
        users.add(new Administrator(
                2,
                "admin1",
                "test-admin-hash",
                "Ona",
                "Onaite",
                "admin@example.com",
                "+37060000002",
                true
        ));


        // Testinė įmonė
        companies.add(new Company(
                1,
                "Happy Paws",
                "Vilnius",
                "Gedimino pr. 1",
                "Pet care company",
                true
        ));


        // Testinis augintinis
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
    private void handleAddReservation() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/reservation-form.fxml"
                    )
            );

            Parent root = loader.load();

            ReservationFormController controller = loader.getController();

            int nextId = 1;

            for (Reservation reservation : reservations) {
                if (reservation.getId() >= nextId) {
                    nextId = reservation.getId() + 1;
                }
            }

            controller.setReservationId(nextId);
            controller.setAvailableData(users, pets, services);

            Stage stage = new Stage();
            stage.setTitle("Add Reservation");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Reservation newReservation = controller.getReservation();

            if (newReservation != null) {
                reservations.add(newReservation);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddUser() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/user-form.fxml"
                    )
            );

            Parent root = loader.load();

            UserFormController controller = loader.getController();

            controller.setAvailableCompanies(companies);

            int nextId = 1;

            for (User user : users) {
                if (user.getId() >= nextId) {
                    nextId = user.getId() + 1;
                }
            }

            controller.setUserId(nextId);

            Stage stage = new Stage();
            stage.setTitle("Add User");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            User newUser = controller.getUser();

            if (newUser != null) {
                if (newUser instanceof Employee employee) {
                    Company company = controller.getSelectedCompany();

                    if (company != null) {
                        company.addEmployee(employee);
                    }
                }

                if (newUser instanceof CompanyOwner companyOwner) {
                    Company company = controller.getSelectedCompany();

                    if (company != null) {
                        if (company.getOwner() != null) {

                            Alert alert = new Alert(Alert.AlertType.WARNING);
                            alert.setTitle("Cannot assign company");
                            alert.setHeaderText("Company already has an owner.");
                            alert.setContentText("Select another company.");
                            alert.showAndWait();

                            return;
                        }

                        companyOwner.assignCompany(company);
                    }

                    companyTable.refresh();
                }

                users.add(newUser);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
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

            controller.setAvailableClients(users);

            int nextId = 1;

            for (Pet pet : pets) {
                if (pet.getId() >= nextId) {
                    nextId = pet.getId() + 1;
                }
            }

            controller.setPetId(nextId);

            Stage stage = new Stage();
            stage.setTitle("Add Pet");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Pet newPet = controller.getPet();

            if (newPet != null) {
                Client owner = controller.getSelectedOwner();

                if (owner != null) {
                    owner.registerPet(newPet);
                }

                pets.add(newPet);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddCompany() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/company-form.fxml"
                    )
            );

            Parent root = loader.load();

            CompanyFormController controller = loader.getController();

            int nextId = 1;

            for (Company company : companies) {
                if (company.getId() >= nextId) {
                    nextId = company.getId() + 1;
                }
            }

            controller.setCompanyId(nextId);

            Stage stage = new Stage();
            stage.setTitle("Add Company");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Company newCompany = controller.getCompany();

            if (newCompany != null) {
                genericHibernate.create(newCompany);
                companies.add(newCompany);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }







    @FXML
    private void handleDeleteReservation() {

        Reservation selectedReservation =
                reservationTable.getSelectionModel().getSelectedItem();

        if (selectedReservation == null) {
            return;
        }

        if (selectedReservation.getClient() != null) {
            selectedReservation.getClient()
                    .getReservations()
                    .remove(selectedReservation);
        }

        if (selectedReservation.getPet() != null) {
            selectedReservation.getPet()
                    .getReservations()
                    .remove(selectedReservation);
        }

        if (selectedReservation.getService() != null) {
            selectedReservation.getService()
                    .getReservations()
                    .remove(selectedReservation);
        }

        if (selectedReservation.getEmployee() != null) {
            selectedReservation.getEmployee()
                    .getReservations()
                    .remove(selectedReservation);
        }

        reservations.remove(selectedReservation);
    }

    @FXML
    private void handleDeleteUser() {

        User selectedUser = userTable.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            return;
        }

        if (selectedUser instanceof Client client) {
            if (!client.getReservations().isEmpty()) {

                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Cannot delete");
                alert.setHeaderText("Client is used by a reservation.");
                alert.setContentText("Delete the related reservation first.");
                alert.showAndWait();

                return;
            }

            if (!client.getPets().isEmpty()) {

                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Cannot delete");
                alert.setHeaderText("Client owns pets.");
                alert.setContentText("Reassign or delete the client's pets first.");
                alert.showAndWait();

                return;
            }
        }

        if (selectedUser instanceof Employee employee) {
            if (!employee.getReservations().isEmpty()) {

                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Cannot delete");
                alert.setHeaderText("Employee is used by a reservation.");
                alert.setContentText("Delete the related reservation first.");
                alert.showAndWait();

                return;
            }

            for (Service service : services) {
                if (service.getEmployees().contains(employee)) {

                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Cannot delete");
                    alert.setHeaderText("Employee is assigned to a service.");
                    alert.setContentText("Remove the employee from the service first.");
                    alert.showAndWait();

                    return;
                }
            }

            if (employee.getCompany() != null) {
                employee.getCompany()
                        .getEmployees()
                        .remove(employee);
            }
        }

        if (selectedUser instanceof CompanyOwner companyOwner) {
            if (companyOwner.getCompany() != null) {
                companyOwner.getCompany().setOwner(null);
                companyOwner.setCompany(null);
            }

            companyTable.refresh();
        }

        users.remove(selectedUser);
    }

    @FXML
    private void handleDeletePet() {

        Pet selectedPet = petTable.getSelectionModel().getSelectedItem();

        if (selectedPet == null) {
            return;
        }

        if (!selectedPet.getReservations().isEmpty()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Cannot delete");
            alert.setHeaderText("Pet is used by a reservation.");
            alert.setContentText("Delete the related reservation first.");
            alert.showAndWait();

            return;
        }

        if (selectedPet.getOwner() != null) {
            selectedPet.getOwner().getPets().remove(selectedPet);
        }

        pets.remove(selectedPet);
    }

    @FXML
    private void handleDeleteCompany() {

        Company selectedCompany = companyTable.getSelectionModel().getSelectedItem();

        if (selectedCompany == null) {
            return;
        }

        if (selectedCompany.getOwner() != null) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Cannot delete");
            alert.setHeaderText("Company has an owner.");
            alert.setContentText("Remove the company from the owner first.");
            alert.showAndWait();

            return;
        }

        if (!selectedCompany.getEmployees().isEmpty()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Cannot delete");
            alert.setHeaderText("Company has employees.");
            alert.setContentText("Reassign or delete the employees first.");
            alert.showAndWait();

            return;
        }

        if (!selectedCompany.getServices().isEmpty()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Cannot delete");
            alert.setHeaderText("Company has services.");
            alert.setContentText("Reassign or delete the services first.");
            alert.showAndWait();

            return;
        }

        companies.remove(selectedCompany);
    }

    @FXML
    private void handleEditReservation() {

        Reservation selectedReservation =
                reservationTable.getSelectionModel().getSelectedItem();

        if (selectedReservation == null) {
            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/reservation-form.fxml"
                    )
            );

            Parent root = loader.load();

            ReservationFormController controller = loader.getController();

            controller.setAvailableData(users, pets, services);
            controller.setReservationToEdit(selectedReservation);

            Stage stage = new Stage();
            stage.setTitle("Edit Reservation");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Reservation editedReservation = controller.getReservation();

            if (editedReservation != null) {

                if (selectedReservation.getClient() != null) {
                    selectedReservation.getClient()
                            .getReservations()
                            .remove(selectedReservation);
                }

                if (selectedReservation.getPet() != null) {
                    selectedReservation.getPet()
                            .getReservations()
                            .remove(selectedReservation);
                }

                if (selectedReservation.getService() != null) {
                    selectedReservation.getService()
                            .getReservations()
                            .remove(selectedReservation);
                }

                if (selectedReservation.getEmployee() != null) {
                    selectedReservation.getEmployee()
                            .getReservations()
                            .remove(selectedReservation);
                }

                int index = reservations.indexOf(selectedReservation);
                reservations.set(index, editedReservation);
            }


        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleEditUser() {

        User selectedUser = userTable.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/user-form.fxml"
                    )
            );

            Parent root = loader.load();

            UserFormController controller = loader.getController();

            controller.setAvailableCompanies(companies);
            controller.setUserToEdit(selectedUser);

            Stage stage = new Stage();
            stage.setTitle("Edit User");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            User editedUser = controller.getUser();

            if (editedUser != null) {
                if (selectedUser instanceof CompanyOwner selectedOwner
                        && editedUser instanceof CompanyOwner) {
                    Company oldCompany = selectedOwner.getCompany();
                    Company newCompany = controller.getSelectedCompany();

                    if (newCompany != null && newCompany != oldCompany
                            && newCompany.getOwner() != null) {

                        Alert alert = new Alert(Alert.AlertType.WARNING);
                        alert.setTitle("Cannot assign company");
                        alert.setHeaderText("Company already has an owner.");
                        alert.setContentText("Select another company.");
                        alert.showAndWait();

                        return;
                    }

                    if (oldCompany != null && oldCompany != newCompany) {
                        oldCompany.setOwner(null);
                    }

                    if (newCompany != null) {
                        selectedOwner.assignCompany(newCompany);
                    } else {
                        selectedOwner.setCompany(null);
                    }
                }

                selectedUser.setUsername(editedUser.getUsername());
                selectedUser.setPasswordHash(editedUser.getPasswordHash());
                selectedUser.setFirstName(editedUser.getFirstName());
                selectedUser.setLastName(editedUser.getLastName());
                selectedUser.setEmail(editedUser.getEmail());
                selectedUser.setPhone(editedUser.getPhone());
                selectedUser.setBlocked(editedUser.isBlocked());

                if (selectedUser instanceof Employee selectedEmployee
                        && editedUser instanceof Employee editedEmployee) {
                    Company newCompany = controller.getSelectedCompany();
                    Company oldCompany = selectedEmployee.getCompany();

                    if (oldCompany != null && oldCompany != newCompany) {
                        oldCompany.getEmployees().remove(selectedEmployee);
                    }

                    selectedEmployee.setDescription(editedEmployee.getDescription());
                    selectedEmployee.setActive(editedEmployee.isActive());

                    if (newCompany != null) {
                        newCompany.addEmployee(selectedEmployee);
                    } else {
                        selectedEmployee.setCompany(null);
                    }
                }

                userTable.refresh();
                reservationTable.refresh();

                if (selectedUser instanceof CompanyOwner) {
                    companyTable.refresh();
                }
            }


        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleEditCompany() {

        Company selectedCompany = companyTable.getSelectionModel().getSelectedItem();

        if (selectedCompany == null) {
            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/company-form.fxml"
                    )
            );

            Parent root = loader.load();

            CompanyFormController controller = loader.getController();

            controller.setCompanyToEdit(selectedCompany);

            Stage stage = new Stage();
            stage.setTitle("Edit Company");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Company editedCompany = controller.getCompany();

            if (editedCompany != null) {
                selectedCompany.setName(editedCompany.getName());
                selectedCompany.setCity(editedCompany.getCity());
                selectedCompany.setAddress(editedCompany.getAddress());
                selectedCompany.setDescription(editedCompany.getDescription());
                selectedCompany.setActive(editedCompany.isActive());

                companyTable.refresh();
            }


        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleEditPet() {

        Pet selectedPet = petTable.getSelectionModel().getSelectedItem();

        if (selectedPet == null) {
            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/pet-form.fxml"
                    )
            );

            Parent root = loader.load();

            PetFormController controller = loader.getController();

            controller.setAvailableClients(users);
            controller.setPetToEdit(selectedPet);

            Stage stage = new Stage();
            stage.setTitle("Edit Pet");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Pet editedPet = controller.getPet();
            Client newOwner = controller.getSelectedOwner();

            if (editedPet != null) {
                Client oldOwner = selectedPet.getOwner();

                if (oldOwner != null && oldOwner != newOwner) {
                    oldOwner.getPets().remove(selectedPet);
                }

                selectedPet.setName(editedPet.getName());
                selectedPet.setSpecies(editedPet.getSpecies());
                selectedPet.setBreed(editedPet.getBreed());
                selectedPet.setSize(editedPet.getSize());
                selectedPet.setDescription(editedPet.getDescription());

                if (newOwner != null) {
                    newOwner.registerPet(selectedPet);
                } else {
                    selectedPet.setOwner(null);
                }

                petTable.refresh();
                reservationTable.refresh();
            }


        } catch (IOException e) {
            e.printStackTrace();
        }
    }




    @FXML
    private void handleAddService() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/service-form.fxml"
                    )
            );

            Parent root = loader.load();

            ServiceFormController controller = loader.getController();

            controller.setAvailableCompanies(companies);
            controller.setAvailableEmployees(users);

            int nextId = 1;

            for (Service service : services) {
                if (service.getId() >= nextId) {
                    nextId = service.getId() + 1;
                }
            }

            controller.setServiceId(nextId);

            Stage stage = new Stage();
            stage.setTitle("Add Service");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Service newService = controller.getService();

            if (newService != null) {
                Company company = controller.getSelectedCompany();

                if (company != null) {
                    company.addService(newService);
                }

                for (Employee employee : controller.getSelectedEmployees()) {
                    newService.assignEmployee(employee);
                }

                services.add(newService);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleDeleteService() {

        Service selectedService = serviceTable.getSelectionModel().getSelectedItem();

        if (selectedService == null) {
            return;
        }

        if (!selectedService.getReservations().isEmpty()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Cannot delete");
            alert.setHeaderText("Service is used by a reservation.");
            alert.setContentText("Delete the related reservation first.");
            alert.showAndWait();

            return;
        }

        if (selectedService.getCompany() != null) {
            selectedService.getCompany()
                    .getServices()
                    .remove(selectedService);
        }

        services.remove(selectedService);
    }

    @FXML
    private void handleEditService() {

        Service selectedService = serviceTable.getSelectionModel().getSelectedItem();

        if (selectedService == null) {
            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/service-form.fxml"
                    )
            );

            Parent root = loader.load();

            ServiceFormController controller = loader.getController();

            controller.setAvailableCompanies(companies);
            controller.setAvailableEmployees(users);
            controller.setServiceToEdit(selectedService);

            Stage stage = new Stage();
            stage.setTitle("Edit Service");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Service editedService = controller.getService();
            Company newCompany = controller.getSelectedCompany();

            if (editedService != null) {
                Company oldCompany = selectedService.getCompany();

                if (oldCompany != null && oldCompany != newCompany) {
                    oldCompany.getServices().remove(selectedService);
                }

                selectedService.setName(editedService.getName());
                selectedService.setDescription(editedService.getDescription());
                selectedService.setPrice(editedService.getPrice());
                selectedService.setDurationMinutes(editedService.getDurationMinutes());
                selectedService.setActive(editedService.isActive());

                if (newCompany != null) {
                    newCompany.addService(selectedService);
                } else {
                    selectedService.setCompany(null);
                }

                selectedService.getEmployees().clear();

                for (Employee employee : controller.getSelectedEmployees()) {
                    selectedService.assignEmployee(employee);
                }

                serviceTable.refresh();
                reservationTable.refresh();
            }


        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}
