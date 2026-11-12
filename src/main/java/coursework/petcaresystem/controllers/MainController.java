package coursework.petcaresystem.controllers;

import coursework.petcaresystem.HelloApplication;
import coursework.petcaresystem.hibernate.GenericHibernate;
import coursework.petcaresystem.hibernate.CustomHibernate;
import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.model.Pet;
import coursework.petcaresystem.model.Address;
import coursework.petcaresystem.model.Message;
import coursework.petcaresystem.model.Incident;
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
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.HashMap;
import java.util.Map;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    private GenericHibernate genericHibernate =
            new GenericHibernate(HelloApplication.entityManagerFactory);

    private User currentUser;

    @FXML
    private Label signedInLabel;

    @FXML private TabPane mainTabs;
    @FXML private Tab petTab;
    @FXML private Tab companyTab;
    @FXML private Tab serviceTab;
    @FXML private Tab reservationTab;
    @FXML private Tab userTab;
    @FXML private Tab relatedTab;
    @FXML private RelatedRecordsController relatedRecordsController;

    public void setCurrentUser(User user) {
        if (user == null || user.isBlocked()) {
            throw new IllegalArgumentException("A signed-in, unblocked user is required");
        }
        currentUser = user;
        signedInLabel.setText(user.getRole() + ": " + user.getUsername());
        reloadData();
    }

    @FXML
    private void handleLogout() {
        try {
            Stage stage = (Stage) signedInLabel.getScene().getWindow();
            HelloApplication.showLogin(stage);
        } catch (IOException error) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Logout error");
            alert.setContentText(error.getMessage());
            alert.showAndWait();
        }
    }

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
    private TextField companyFilterField;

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


    }

    @FXML
    private void handleAddReservation() {

        if (currentUser == null || currentUser.getRole() != UserRole.ADMIN) return;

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
                save(() -> genericHibernate.create(newReservation));
            }

        } catch (IOException e) {
            showFormError(e);
        }
    }

    @FXML
    private void handleAddUser() {

        if (currentUser == null || currentUser.getRole() != UserRole.ADMIN
                && !(currentUser instanceof CompanyOwner)) return;

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/user-form.fxml"
                    )
            );

            Parent root = loader.load();

            UserFormController controller = loader.getController();

            controller.setAvailableCompanies(manageableCompanies());
            if (currentUser instanceof CompanyOwner owner) {
                controller.restrictToEmployee(owner.getCompany());
            }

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
                if (currentUser instanceof CompanyOwner
                        && (!(newUser instanceof Employee) || !canManageCompany(controller.getSelectedCompany()))) {
                    return;
                }
                if (usernameTaken(newUser.getUsername(), 0)) {
                    return;
                }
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

                save(() -> genericHibernate.create(newUser));
            }

        } catch (IOException e) {
            showFormError(e);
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

                save(() -> genericHibernate.create(newPet));
            }

        } catch (IOException e) {
            showFormError(e);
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
                save(() -> genericHibernate.create(newCompany));
            }

        } catch (IOException e) {
            showFormError(e);
        }
    }







    @FXML
    private void handleDeleteReservation() {

        if (currentUser == null || currentUser.getRole() != UserRole.ADMIN) return;

        Reservation selectedReservation =
                reservationTable.getSelectionModel().getSelectedItem();

        if (selectedReservation == null) {
            return;
        }

        for (Message message : genericHibernate.readAll(Message.class)) {
            if (message.getReservation().getId() == selectedReservation.getId()) {
                showDeletionWarning("Reservation has messages or reviews. Delete them first.");
                return;
            }
        }
        for (Incident incident : genericHibernate.readAll(Incident.class)) {
            if (incident.getReservation().getId() == selectedReservation.getId()) {
                showDeletionWarning("Reservation has incidents. Delete them first.");
                return;
            }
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

        save(() -> genericHibernate.delete(Reservation.class, selectedReservation.getId()));
    }

    @FXML
    private void handleDeleteUser() {

        User selectedUser = userTable.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            return;
        }

        if (!canManageUser(selectedUser)) return;

        for (Message message : genericHibernate.readAll(Message.class)) {
            if (message.getSender().getId() == selectedUser.getId()) {
                showDeletionWarning("User has messages or reviews. Delete them first.");
                return;
            }
        }
        if (selectedUser instanceof Employee) {
            for (Incident incident : genericHibernate.readAll(Incident.class)) {
                if (incident.getReporter().getId() == selectedUser.getId()) {
                    showDeletionWarning("Employee reported an incident. Delete it first.");
                    return;
                }
            }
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

        save(() -> genericHibernate.delete(User.class, selectedUser.getId()));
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

        save(() -> genericHibernate.delete(Pet.class, selectedPet.getId()));
    }

    @FXML
    private void handleDeleteCompany() {

        Company selectedCompany = companyTable.getSelectionModel().getSelectedItem();

        if (selectedCompany == null) {
            return;
        }

        for (Address address : genericHibernate.readAll(Address.class)) {
            if (address.getCompany().getId() == selectedCompany.getId()) {
                showDeletionWarning("Company has addresses. Delete them first.");
                return;
            }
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

        save(() -> genericHibernate.delete(Company.class, selectedCompany.getId()));
    }

    @FXML
    private void handleEditReservation() {

        Reservation selectedReservation =
                reservationTable.getSelectionModel().getSelectedItem();

        if (selectedReservation == null) {
            return;
        }

        if (!canManageReservation(selectedReservation)) return;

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
            if (currentUser instanceof CompanyOwner) controller.setStatusOnly();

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

                save(() -> genericHibernate.update(editedReservation));
            }


        } catch (IOException e) {
            showFormError(e);
        }
    }

    @FXML
    private void handleEditUser() {

        User selectedUser = userTable.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            return;
        }

        if (!canManageUser(selectedUser)) return;

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/user-form.fxml"
                    )
            );

            Parent root = loader.load();

            UserFormController controller = loader.getController();

            controller.setAvailableCompanies(manageableCompanies());
            controller.setUserToEdit(selectedUser);
            if (currentUser instanceof CompanyOwner owner) {
                controller.restrictToEmployee(owner.getCompany());
            }

            Stage stage = new Stage();
            stage.setTitle("Edit User");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            User editedUser = controller.getUser();

            if (editedUser != null) {
                if (currentUser instanceof CompanyOwner
                        && (!(editedUser instanceof Employee) || !canManageCompany(controller.getSelectedCompany()))) {
                    return;
                }
                if (usernameTaken(editedUser.getUsername(), selectedUser.getId())) {
                    return;
                }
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

                save(() -> genericHibernate.update(selectedUser));
                userTable.refresh();
                reservationTable.refresh();

                if (selectedUser instanceof CompanyOwner) {
                    companyTable.refresh();
                }
            }


        } catch (IOException e) {
            showFormError(e);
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

                save(() -> genericHibernate.update(selectedCompany));
                companyTable.refresh();
            }


        } catch (IOException e) {
            showFormError(e);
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

                save(() -> genericHibernate.update(selectedPet));
                petTable.refresh();
                reservationTable.refresh();
            }


        } catch (IOException e) {
            showFormError(e);
        }
    }




    @FXML
    private void handleAddService() {

        if (!canManageService(null)) return;

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/service-form.fxml"
                    )
            );

            Parent root = loader.load();

            ServiceFormController controller = loader.getController();

            controller.setAvailableCompanies(manageableCompanies());
            controller.setAvailableEmployees(manageableEmployees());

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
                if (!canManageCompany(company)) return;

                if (company != null) {
                    company.addService(newService);
                }

                for (Employee employee : controller.getSelectedEmployees()) {
                    newService.assignEmployee(employee);
                }

                save(() -> genericHibernate.create(newService));
            }

        } catch (IOException e) {
            showFormError(e);
        }
    }

    @FXML
    private void handleDeleteService() {

        Service selectedService = serviceTable.getSelectionModel().getSelectedItem();

        if (selectedService == null) {
            return;
        }

        if (!canManageService(selectedService)) return;

        if (!selectedService.getReservations().isEmpty()) {
            selectedService.setActive(false);
            if (save(() -> genericHibernate.update(selectedService))) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Service deactivated");
                alert.setHeaderText("Reservation history was kept.");
                alert.setContentText("This service has reservations, so it was marked inactive.");
                alert.showAndWait();
            }
            return;
        }

        if (selectedService.getCompany() != null) {
            selectedService.getCompany()
                    .getServices()
                    .remove(selectedService);
        }

        save(() -> genericHibernate.delete(Service.class, selectedService.getId()));
    }

    @FXML
    private void handleEditService() {

        Service selectedService = serviceTable.getSelectionModel().getSelectedItem();

        if (selectedService == null) {
            return;
        }

        if (!canManageService(selectedService)) return;

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/service-form.fxml"
                    )
            );

            Parent root = loader.load();

            ServiceFormController controller = loader.getController();

            controller.setAvailableCompanies(manageableCompanies());
            controller.setAvailableEmployees(manageableEmployees());
            controller.setServiceToEdit(selectedService);

            Stage stage = new Stage();
            stage.setTitle("Edit Service");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Service editedService = controller.getService();
            Company newCompany = controller.getSelectedCompany();

            if (editedService != null) {
                if (!canManageCompany(newCompany)) return;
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

                save(() -> genericHibernate.update(selectedService));
                serviceTable.refresh();
                reservationTable.refresh();
            }


        } catch (IOException e) {
            showFormError(e);
        }
    }


    private void showDeletionWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Cannot delete");
        alert.setHeaderText(message);
        alert.showAndWait();
    }

    private boolean canManageCompany(Company company) {
        if (currentUser == null || company == null) return false;
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        return currentUser instanceof CompanyOwner owner && owner.getCompany() != null
                && owner.getCompany().getId() == company.getId();
    }

    private boolean canManageUser(User user) {
        if (currentUser == null || user == null) return false;
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        return user instanceof Employee employee && canManageCompany(employee.getCompany());
    }

    private boolean canManageReservation(Reservation reservation) {
        if (currentUser == null || reservation == null) return false;
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        return currentUser instanceof CompanyOwner
                && reservation.getService() != null
                && canManageCompany(reservation.getService().getCompany());
    }

    private boolean canManageService(Service service) {
        if (currentUser == null) return false;
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        if (!(currentUser instanceof CompanyOwner owner) || owner.getCompany() == null) return false;
        return service == null || service.getCompany() != null
                && service.getCompany().getId() == owner.getCompany().getId();
    }

    private ObservableList<Company> manageableCompanies() {
        ObservableList<Company> allowed = FXCollections.observableArrayList();
        for (Company company : companies) {
            if (canManageCompany(company)) allowed.add(company);
        }
        return allowed;
    }

    private ObservableList<User> manageableEmployees() {
        ObservableList<User> allowed = FXCollections.observableArrayList();
        for (User user : users) {
            if (user instanceof Employee employee && canManageCompany(employee.getCompany())) {
                allowed.add(employee);
            }
        }
        return allowed;
    }

    private boolean usernameTaken(String username, int currentId) {
        User existing = new CustomHibernate(HelloApplication.entityManagerFactory)
                .findUserByUsername(username.trim());
        if (existing != null && existing.getId() != currentId) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Username already used");
            alert.setHeaderText("Choose a different username");
            alert.showAndWait();
            return true;
        }
        return false;
    }

    private boolean save(Runnable operation) {
        try {
            operation.run();
            reloadData();
            return true;
        } catch (RuntimeException error) {
            showDatabaseError(error);
            reloadData();
            return false;
        }
    }

    private void showDatabaseError(RuntimeException error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Database error");
        alert.setHeaderText("The change was not saved.");
        alert.setContentText(error.getMessage() == null ? error.toString() : error.getMessage());
        alert.showAndWait();
    }

    private void showFormError(IOException error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Form error");
        alert.setHeaderText("Could not open the form.");
        alert.setContentText(error.getMessage() == null ? error.toString() : error.getMessage());
        alert.showAndWait();
    }

    private void reloadData() {
        try {
            users.setAll(genericHibernate.readAll(User.class));
            companies.setAll(genericHibernate.readAll(Company.class));
            pets.setAll(genericHibernate.readAll(Pet.class));
            services.setAll(genericHibernate.readAll(Service.class));
            reservations.setAll(genericHibernate.readAll(Reservation.class));

            Map<Integer, User> userById = new HashMap<>();
            Map<Integer, Company> companyById = new HashMap<>();
            Map<Integer, Pet> petById = new HashMap<>();
            Map<Integer, Service> serviceById = new HashMap<>();

            for (User user : users) {
                userById.put(user.getId(), user);
            }
            for (Company company : companies) {
                companyById.put(company.getId(), company);
            }
            for (Pet pet : pets) {
                petById.put(pet.getId(), pet);
            }
            for (Service service : services) {
                serviceById.put(service.getId(), service);
            }

            for (User user : users) {
                if (user instanceof Employee employee && employee.getCompany() != null) {
                    Company company = companyById.get(employee.getCompany().getId());
                    employee.setCompany(company);
                    if (company != null) {
                        company.getEmployees().add(employee);
                    }
                }
                if (user instanceof CompanyOwner owner && owner.getCompany() != null) {
                    Company company = companyById.get(owner.getCompany().getId());
                    owner.setCompany(company);
                    if (company != null) {
                        company.setOwner(owner);
                    }
                }
            }
            for (Pet pet : pets) {
                if (pet.getOwner() != null) {
                    Client owner = (Client) userById.get(pet.getOwner().getId());
                    pet.setOwner(owner);
                    if (owner != null) {
                        owner.getPets().add(pet);
                    }
                }
            }
            for (Service service : services) {
                if (service.getCompany() != null) {
                    Company company = companyById.get(service.getCompany().getId());
                    service.setCompany(company);
                    if (company != null) {
                        company.getServices().add(service);
                    }
                }
                for (int i = 0; i < service.getEmployees().size(); i++) {
                    Employee employee = service.getEmployees().get(i);
                    service.getEmployees().set(i, (Employee) userById.get(employee.getId()));
                }
            }
            for (Reservation reservation : reservations) {
                Client client = (Client) userById.get(reservation.getClient().getId());
                Pet pet = petById.get(reservation.getPet().getId());
                Service service = serviceById.get(reservation.getService().getId());
                Employee employee = (Employee) userById.get(reservation.getEmployee().getId());
                if (client != null) {
                    client.getReservations().add(reservation);
                }
                if (pet != null) {
                    pet.getReservations().add(reservation);
                }
                if (service != null) {
                    service.getReservations().add(reservation);
                }
                if (employee != null) {
                    employee.getReservations().add(reservation);
                }
            }
            applyRoleView();
            companyTable.refresh();
            petTable.refresh();
            serviceTable.refresh();
            userTable.refresh();
            reservationTable.refresh();
            if (currentUser != null && currentUser.getRole() == UserRole.ADMIN) {
                relatedRecordsController.reload();
            }
        } catch (RuntimeException error) {
            showDatabaseError(error);
        }
    }

    private void applyRoleView() {
        if (currentUser == null || currentUser.getRole() == UserRole.ADMIN) {
            userTable.setItems(users);
            companyTable.setItems(companies);
            petTable.setItems(pets);
            serviceTable.setItems(services);
            reservationTable.setItems(reservations);
            return;
        }

        if (!(currentUser instanceof CompanyOwner)) mainTabs.getTabs().remove(userTab);
        mainTabs.getTabs().remove(relatedTab);
        companyOwnerColumn.setVisible(false);
        boolean managesEmployees = currentUser instanceof CompanyOwner owner && owner.getCompany() != null;
        addUserButton.setDisable(!managesEmployees);
        editUserButton.setDisable(!managesEmployees);
        deleteUserButton.setDisable(!managesEmployees);
        addCompanyButton.setDisable(true);
        editCompanyButton.setDisable(true);
        deleteCompanyButton.setDisable(true);
        addPetButton.setDisable(true);
        editPetButton.setDisable(true);
        deletePetButton.setDisable(true);
        boolean managesServices = currentUser instanceof CompanyOwner owner && owner.getCompany() != null;
        addServiceButton.setDisable(!managesServices);
        editServiceButton.setDisable(!managesServices);
        deleteServiceButton.setDisable(!managesServices);
        addReservationButton.setDisable(true);
        editReservationButton.setDisable(!managesEmployees);
        deleteReservationButton.setDisable(true);

        ObservableList<Company> visibleCompanies = FXCollections.observableArrayList();
        ObservableList<Pet> visiblePets = FXCollections.observableArrayList();
        ObservableList<Service> visibleServices = FXCollections.observableArrayList();
        ObservableList<Reservation> visibleReservations = FXCollections.observableArrayList();
        ObservableList<User> visibleUsers = FXCollections.observableArrayList();

        if (currentUser instanceof Client) {
            visibleCompanies.addAll(companies);
            visibleServices.addAll(services);
            for (Pet pet : pets) {
                if (pet.getOwner() != null && pet.getOwner().getId() == currentUser.getId()) {
                    visiblePets.add(pet);
                }
            }
            for (Reservation reservation : reservations) {
                if (reservation.getClient() != null && reservation.getClient().getId() == currentUser.getId()) {
                    visibleReservations.add(reservation);
                }
            }
        } else if (currentUser instanceof Employee employee) {
            mainTabs.getTabs().remove(petTab);
            for (Company company : companies) {
                if (employee.getCompany() != null && company.getId() == employee.getCompany().getId()) {
                    visibleCompanies.add(company);
                }
            }
            for (Service service : services) {
                for (Employee assigned : service.getEmployees()) {
                    if (assigned != null && assigned.getId() == currentUser.getId()) {
                        visibleServices.add(service);
                        break;
                    }
                }
            }
            for (Reservation reservation : reservations) {
                if (reservation.getEmployee() != null && reservation.getEmployee().getId() == currentUser.getId()) {
                    visibleReservations.add(reservation);
                }
            }
        } else if (currentUser instanceof CompanyOwner owner) {
            mainTabs.getTabs().remove(petTab);
            int companyId = owner.getCompany() == null ? -1 : owner.getCompany().getId();
            for (Company company : companies) {
                if (company.getId() == companyId) {
                    visibleCompanies.add(company);
                }
            }
            for (User user : users) {
                if (user instanceof Employee employee && employee.getCompany() != null
                        && employee.getCompany().getId() == companyId) {
                    visibleUsers.add(employee);
                }
            }
            for (Service service : services) {
                if (service.getCompany() != null && service.getCompany().getId() == companyId) {
                    visibleServices.add(service);
                }
            }
            for (Reservation reservation : reservations) {
                if (reservation.getService() != null && reservation.getService().getCompany() != null
                        && reservation.getService().getCompany().getId() == companyId) {
                    visibleReservations.add(reservation);
                }
            }
        }

        companyTable.setItems(visibleCompanies);
        userTable.setItems(visibleUsers);
        petTable.setItems(visiblePets);
        serviceTable.setItems(visibleServices);
        reservationTable.setItems(visibleReservations);
    }

    private ObservableList<Company> permittedCompanies() {
        ObservableList<Company> allowed = FXCollections.observableArrayList();
        for (Company company : companies) {
            if (currentUser.getRole() == UserRole.ADMIN || currentUser instanceof Client
                    || (currentUser instanceof Employee employee && employee.getCompany() != null
                    && employee.getCompany().getId() == company.getId())
                    || (currentUser instanceof CompanyOwner owner && owner.getCompany() != null
                    && owner.getCompany().getId() == company.getId())) {
                allowed.add(company);
            }
        }
        return allowed;
    }

    @FXML
    private void handleFilterCompanies() {
        try {
            String text = companyFilterField.getText().trim();
            if (text.isEmpty()) {
                applyRoleView();
            } else {
                ObservableList<Company> matches = FXCollections.observableArrayList();
                for (Company result : genericHibernate.searchByText(Company.class, "name", text)) {
                    for (Company company : permittedCompanies()) {
                        if (company.getId() == result.getId()) {
                            matches.add(company);
                        }
                    }
                }
                companyTable.setItems(matches);
            }
        } catch (RuntimeException error) {
            showDatabaseError(error);
        }
    }

}
