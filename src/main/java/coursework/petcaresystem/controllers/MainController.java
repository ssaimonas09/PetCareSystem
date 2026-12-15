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
import java.util.Locale;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    private GenericHibernate genericHibernate =
            new GenericHibernate(HelloApplication.entityManagerFactory);

    private User currentUser;

    @FXML
    private Label signedInLabel;
    @FXML private Button scheduleButton;
    @FXML private Button adminRecordsButton;
    @FXML private Button serviceHistoryButton;
    @FXML private Button companyAddressesButton;
    private Stage companyAddressesStage;

    @FXML private TabPane mainTabs;
    @FXML private Tab petTab;
    @FXML private Tab companyTab;
    @FXML private Tab serviceTab;
    @FXML private Tab reservationTab;
    @FXML private Tab userTab;
    @FXML private Tab relatedTab;
    @FXML private RelatedRecordsController relatedRecordsController;
    @FXML private Button profileCommentsButton;

    public void setCurrentUser(User user) {
        if (user == null || user.isBlocked()) {
            throw new IllegalArgumentException("A signed-in, unblocked user is required");
        }
        currentUser = user;
        signedInLabel.setText(user.getRole() + ": " + user.getUsername());
        boolean canSchedule = user instanceof Administrator || user instanceof CompanyOwner;
        scheduleButton.setVisible(canSchedule);
        scheduleButton.setManaged(canSchedule);
        serviceHistoryButton.setVisible(canSchedule);
        serviceHistoryButton.setManaged(canSchedule);
        boolean hasCompany = user instanceof CompanyOwner owner && owner.getCompany() != null;
        profileCommentsButton.setVisible(hasCompany);
        profileCommentsButton.setManaged(hasCompany);
        boolean admin = user instanceof Administrator;
        adminRecordsButton.setVisible(admin);
        adminRecordsButton.setManaged(admin);
        companyAddressesButton.setVisible(admin);
        companyAddressesButton.setManaged(admin);
        if (admin && companyAddressesStage == null) {
            Parent addresses = relatedRecordsController.detachAddressPane();
            if (addresses != null) {
                companyAddressesStage = new Stage();
                companyAddressesStage.setTitle("Company addresses");
                companyAddressesStage.setScene(new Scene(addresses, 850, 500));
                companyAddressesStage.initModality(Modality.APPLICATION_MODAL);
            }
        }
        relatedRecordsController.setCurrentUser(user);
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
    @FXML private void handleSchedule() {
        if (currentUser instanceof Administrator || currentUser instanceof CompanyOwner)
            new ScheduleWindow(genericHibernate, currentUser).show();
    }
    @FXML private void handleAdminRecords() {
        if (currentUser instanceof Administrator admin)
            new AdminRecordsWindow(genericHibernate, admin).show();
    }
    @FXML private void handleProfileComments() {
        if (currentUser instanceof CompanyOwner owner && owner.getCompany() != null)
            new ProfileCommentsWindow(genericHibernate, owner).show();
    }
    @FXML private void handleCompanyAddresses() {
        if (currentUser instanceof Administrator && companyAddressesStage != null) {
            relatedRecordsController.reload();
            companyAddressesStage.showAndWait();
            reloadData();
        }
    }
    @FXML private void handleServiceHistory() {
        Service selected = serviceTable.getSelectionModel().getSelectedItem();
        if (selected == null || !canManageService(selected)) return;
        StringBuilder history = new StringBuilder();
        for (Reservation reservation : genericHibernate.findByIdParameter(Reservation.class,
                "from Reservation r where r.service.id = :id order by r.date, r.time", selected.getId())) {
            if (reservation.getService() != null && reservation.getService().getId() == selected.getId()) {
                history.append("#").append(reservation.getId()).append("  ")
                        .append(reservation.getDate()).append(" ").append(reservation.getTime())
                        .append("  ").append(reservation.getStatus()).append("\n");
            }
        }
        new Alert(Alert.AlertType.INFORMATION, history.length() == 0 ? "No reservations yet." : history.toString()).showAndWait();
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
    private TextField reservationFilterField;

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
    private TextField userFilterField;

    @FXML
    private TableView<Service> serviceTable;

    @FXML
    private TableColumn<Service, Integer> serviceIdColumn;

    @FXML
    private TableColumn<Service, String> serviceNameColumn;

    @FXML
    private TableColumn<Service, String> serviceDescriptionColumn;

    @FXML
    private TableColumn<Service, String> servicePriceColumn;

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
    private TextField serviceFilterField;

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

    @FXML
    private TextField petFilterField;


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
                new ReadOnlyStringWrapper(String.format(Locale.ROOT, "%,.2f", data.getValue().getPrice())));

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

        if (currentUser == null || currentUser.getRole() != UserRole.ADMIN
                && !(currentUser instanceof Client)) return;

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/reservation-form.fxml"
                    )
            );

            Parent root = loader.load();

            ReservationFormController controller = loader.getController();

            controller.setReservationId(genericHibernate.nextId("Reservation"));
            controller.setAvailableData(users, pets, services);
            if (currentUser instanceof Client client) {
                controller.restrictToClient(client);
            }

            Stage stage = new Stage();
            stage.setTitle("Add Reservation");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Reservation newReservation = controller.getReservation();

            if (newReservation != null) {
                save(() -> genericHibernate.saveReservation(newReservation, true));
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

            controller.setUserId(genericHibernate.nextId("User"));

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

        if (currentUser == null || currentUser.getRole() != UserRole.ADMIN
                && !(currentUser instanceof Client)) return;

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/coursework/petcaresystem/pet-form.fxml"
                    )
            );

            Parent root = loader.load();

            PetFormController controller = loader.getController();

            controller.setAvailableClients(users);
            if (currentUser instanceof Client client) {
                controller.restrictToClient(client);
            }

            controller.setPetId(genericHibernate.nextId("Pet"));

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

            controller.setCompanyId(genericHibernate.nextId("Company"));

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

        if (currentUser == null || currentUser.getRole() != UserRole.ADMIN
                && !(currentUser instanceof Client)) return;

        Reservation selectedReservation =
                reservationTable.getSelectionModel().getSelectedItem();

        if (selectedReservation == null) {
            return;
        }

        if (currentUser instanceof Client
                && (selectedReservation.getClient() == null
                || selectedReservation.getClient().getId() != currentUser.getId())) return;

        if (!genericHibernate.findByIdParameter(Integer.class, "select m.id from Message m where m.reservation.id = :id",
                selectedReservation.getId()).isEmpty()) {
            showDeletionWarning("Reservation has messages or reviews. Delete them first.");
            return;
        }
        if (!genericHibernate.findByIdParameter(Integer.class, "select i.id from Incident i where i.reservation.id = :id",
                selectedReservation.getId()).isEmpty()) {
            showDeletionWarning("Reservation has incidents. Delete them first.");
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

        save(() -> genericHibernate.delete(Reservation.class, selectedReservation.getId()));
    }

    @FXML
    private void handleDeleteUser() {

        User selectedUser = userTable.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            return;
        }

        if (!canManageUser(selectedUser)) return;

        if (!genericHibernate.findByIdParameter(Integer.class, "select m.id from Message m where m.sender.id = :id", selectedUser.getId()).isEmpty()) {
            showDeletionWarning("User has messages or reviews. Delete them first.");
            return;
        }
        if (selectedUser instanceof Employee && !genericHibernate.findByIdParameter(Integer.class,
                "select i.id from Incident i where i.reporter.id = :id", selectedUser.getId()).isEmpty()) {
            showDeletionWarning("Employee reported an incident. Delete it first.");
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

        save(() -> genericHibernate.delete(User.class, selectedUser.getId()));
    }

    @FXML
    private void handleDeletePet() {

        Pet selectedPet = petTable.getSelectionModel().getSelectedItem();

        if (selectedPet == null) {
            return;
        }

        if (currentUser == null || currentUser.getRole() != UserRole.ADMIN
                && (!(currentUser instanceof Client) || selectedPet.getOwner() == null
                || selectedPet.getOwner().getId() != currentUser.getId())) return;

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

        for (Address address : genericHibernate.findByIdParameter(Address.class, "from Address a where a.company.id = :id", selectedCompany.getId())) {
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
            if (currentUser instanceof Client client) {
                controller.restrictToClient(client);
            }
            controller.setReservationToEdit(selectedReservation);
            if (currentUser instanceof CompanyOwner) controller.setStatusOnly();

            Stage stage = new Stage();
            stage.setTitle("Edit Reservation");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

            Reservation editedReservation = controller.getReservation();

            if (editedReservation != null) {

                save(() -> genericHibernate.saveReservation(editedReservation, false));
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

        if (currentUser == null || currentUser.getRole() != UserRole.ADMIN
                && (!(currentUser instanceof Client) || selectedPet.getOwner() == null
                || selectedPet.getOwner().getId() != currentUser.getId())) return;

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
            if (currentUser instanceof Client client) {
                controller.restrictToClient(client);
            }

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

            controller.setServiceId(genericHibernate.nextId("Service"));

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
                selectedService.setServiceType(editedService.getServiceType());
                selectedService.setAllowedSpecies(editedService.getAllowedSpecies());
                selectedService.setAllowedSizes(editedService.getAllowedSizes());
                selectedService.setLocationType(editedService.getLocationType());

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
        return MainAccessPolicy.canManageCompany(currentUser, company);
    }

    private boolean canManageUser(User user) {
        return MainAccessPolicy.canManageUser(currentUser, user);
    }

    private boolean canManageReservation(Reservation reservation) {
        return MainAccessPolicy.canManageReservation(currentUser, reservation);
    }

    private boolean canManageService(Service service) {
        return MainAccessPolicy.canManageService(currentUser, service);
    }

    private ObservableList<Company> manageableCompanies() {
        return MainAccessPolicy.manageableCompanies(currentUser, companies);
    }

    private ObservableList<User> manageableEmployees() {
        return MainAccessPolicy.manageableEmployees(currentUser, users);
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
            MainDataGraphLoader.reloadAll(genericHibernate, currentUser, users, companies, pets, services, reservations);
            applyRoleView();
            companyTable.refresh();
            petTable.refresh();
            serviceTable.refresh();
            userTable.refresh();
            reservationTable.refresh();
            if (currentUser != null && (currentUser.getRole() == UserRole.ADMIN
                    || currentUser instanceof Client || currentUser instanceof CompanyOwner)) {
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
        if (!(currentUser instanceof Client) && !(currentUser instanceof CompanyOwner)) mainTabs.getTabs().remove(relatedTab);
        if (currentUser instanceof Employee || currentUser instanceof CompanyOwner) mainTabs.getTabs().remove(petTab);
        companyOwnerColumn.setVisible(false);
        boolean managesCompany = currentUser instanceof CompanyOwner owner && owner.getCompany() != null;
        boolean isClient = currentUser instanceof Client;
        addUserButton.setDisable(!managesCompany);
        editUserButton.setDisable(!managesCompany);
        deleteUserButton.setDisable(!managesCompany);
        addCompanyButton.setDisable(true);
        editCompanyButton.setDisable(true);
        deleteCompanyButton.setDisable(true);
        addPetButton.setDisable(!isClient);
        editPetButton.setDisable(!isClient);
        deletePetButton.setDisable(!isClient);
        addServiceButton.setDisable(!managesCompany);
        editServiceButton.setDisable(!managesCompany);
        deleteServiceButton.setDisable(!managesCompany);
        addReservationButton.setDisable(!isClient);
        editReservationButton.setDisable(!managesCompany && !isClient);
        deleteReservationButton.setDisable(!isClient);

        MainAccessPolicy.ScopedData scoped = MainAccessPolicy.scopeForRole(
                currentUser, companies, users, pets, services, reservations);
        companyTable.setItems(scoped.companies());
        userTable.setItems(scoped.users());
        petTable.setItems(scoped.pets());
        serviceTable.setItems(scoped.services());
        reservationTable.setItems(scoped.reservations());
    }

    private ObservableList<Company> permittedCompanies() {
        return MainAccessPolicy.permittedCompanies(currentUser, companies);
    }

    @FXML
    private void handleFilterCompanies() {
        try {
            String text = companyFilterField.getText().trim();
            reloadData();
            if (!text.isEmpty()) companyTable.setItems(MainTableFilter.filterCompanies(companyTable.getItems(), text));
        } catch (RuntimeException error) {
            showDatabaseError(error);
        }
    }

    @FXML
    private void handleFilterPets() {
        try {
            String text = petFilterField.getText().trim();
            reloadData();
            if (!text.isEmpty()) petTable.setItems(MainTableFilter.filterPets(petTable.getItems(), text));
        } catch (RuntimeException error) {
            showDatabaseError(error);
        }
    }

    @FXML
    private void handleFilterServices() {
        try {
            String text = serviceFilterField.getText().trim();
            reloadData();
            if (!text.isEmpty()) serviceTable.setItems(MainTableFilter.filterServices(serviceTable.getItems(), text));
        } catch (RuntimeException error) {
            showDatabaseError(error);
        }
    }

    @FXML
    private void handleFilterReservations() {
        try {
            String text = reservationFilterField.getText().trim();
            reloadData();
            if (!text.isEmpty()) reservationTable.setItems(MainTableFilter.filterReservations(reservationTable.getItems(), text));
        } catch (RuntimeException error) {
            showDatabaseError(error);
        }
    }

    @FXML
    private void handleFilterUsers() {
        try {
            String text = userFilterField.getText().trim();
            reloadData();
            if (!text.isEmpty()) userTable.setItems(MainTableFilter.filterUsers(userTable.getItems(), text));
        } catch (RuntimeException error) {
            showDatabaseError(error);
        }
    }

}
