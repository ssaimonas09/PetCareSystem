package coursework.petcaresystem.controllers;

import coursework.petcaresystem.HelloApplication;
import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.hibernate.GenericHibernate;
import coursework.petcaresystem.model.*;
import coursework.petcaresystem.security.PasswordUtil;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class JavaFxCompanyOwnerAndRolesIntegrationTest {

    private static boolean fxStarted;

    private static synchronized void ensureFxStarted() throws Exception {
        if (fxStarted) return;
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
            assertTrue(latch.await(15, TimeUnit.SECONDS), "JavaFX toolkit failed to start");
        } catch (IllegalStateException alreadyInitialized) {
            // Toolkit already running
        }
        Platform.setImplicitExit(false);
        fxStarted = true;
    }

    private static void runOnFxThread(ThrowingRunnable action) throws Exception {
        ensureFxStarted();
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                error.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS), "FX action timed out");
        if (error.get() != null) {
            if (error.get() instanceof Exception ex) throw ex;
            if (error.get() instanceof Error err) throw err;
            throw new RuntimeException(error.get());
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(target);
    }

    private static Object invokeMethod(Object target, String name, Class<?>[] types, Object... args) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    @Test
    void companyOwnerWorkflowAndRoleIsolationInJavaFx() throws Exception {
        assumeTrue(Boolean.getBoolean("petcare.db.it"));
        String schema = "petcare_jfx_verify";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/", "root", "");
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DROP DATABASE IF EXISTS " + schema);
            stmt.executeUpdate("CREATE DATABASE " + schema + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            stmt.executeUpdate("CREATE TABLE " + schema + ".EntityIdCounter ("
                    + "entity_name VARCHAR(64) PRIMARY KEY, last_id INT NOT NULL)");
            stmt.executeUpdate("INSERT INTO " + schema + ".EntityIdCounter (entity_name, last_id) VALUES "
                    + "('Company',0),('User',0),('Pet',0),('Service',0),('Reservation',0),"
                    + "('Message',0),('Address',0),('Incident',0),('WorkSchedule',0),('ScheduleBlock',0),"
                    + "('CareLog',0),('CarePhoto',0),('PublicComment',0)");
        }

        EntityManagerFactory previousFactory = HelloApplication.entityManagerFactory;
        EntityManagerFactory testFactory = Persistence.createEntityManagerFactory("PetCare", Map.of(
                "jakarta.persistence.jdbc.url", "jdbc:mysql://localhost:3306/" + schema,
                "hibernate.hbm2ddl.auto", "update"
        ));
        HelloApplication.entityManagerFactory = testFactory;
        GenericHibernate db = new GenericHibernate(testFactory);

        try {
            Company company1 = new Company(db.nextId("Company"), "Alfa Care", "Vilnius", "Gedimino 1", "Company 1", true);
            Company company2 = new Company(db.nextId("Company"), "Beta Care", "Kaunas", "Laisves 2", "Company 2", true);
            db.create(company1);
            db.create(company2);

            Administrator admin = new Administrator(db.nextId("User"), "admin_jfx", PasswordUtil.hash("pass"),
                    "Admin", "One", "admin@jfx.lt", "+37060000001", false);
            CompanyOwner owner1 = new CompanyOwner(db.nextId("User"), "owner1_jfx", PasswordUtil.hash("pass"),
                    "Vadovas", "Alfa", "owner1@jfx.lt", "+37060000002", false);
            owner1.assignCompany(company1);
            CompanyOwner owner2 = new CompanyOwner(db.nextId("User"), "owner2_jfx", PasswordUtil.hash("pass"),
                    "Vadovas", "Beta", "owner2@jfx.lt", "+37060000003", false);
            owner2.assignCompany(company2);

            Employee emp1 = new Employee(db.nextId("User"), "emp1_jfx", PasswordUtil.hash("pass"),
                    "Ona", "Alfa", "emp1@jfx.lt", "+37060000004", "Vet", true, false);
            emp1.setCompany(company1);
            Employee emp2 = new Employee(db.nextId("User"), "emp2_jfx", PasswordUtil.hash("pass"),
                    "Petras", "Beta", "emp2@jfx.lt", "+37060000005", "Groomer", true, false);
            emp2.setCompany(company2);

            Client client1 = new Client(db.nextId("User"), "client1_jfx", PasswordUtil.hash("pass"),
                    "Jonas", "Klientas", "c1@jfx.lt", "+37060000006", false);
            Client client2 = new Client(db.nextId("User"), "client2_jfx", PasswordUtil.hash("pass"),
                    "Tomas", "Kitas", "c2@jfx.lt", "+37060000007", false);
            Client blockedClient = new Client(db.nextId("User"), "blocked_jfx", PasswordUtil.hash("pass"),
                    "Blokuotas", "Vartotojas", "b@jfx.lt", "+37060000008", true);

            db.create(admin);
            db.create(owner1);
            db.create(owner2);
            db.create(emp1);
            db.create(emp2);
            db.create(client1);
            db.create(client2);
            db.create(blockedClient);

            Pet pet1 = new Pet(db.nextId("Pet"), "Rikis", PetSpecies.DOG, "Misrunas", PetSize.MEDIUM, "");
            pet1.setOwner(client1);
            Pet pet2 = new Pet(db.nextId("Pet"), "Murkis", PetSpecies.CAT, "Siamo", PetSize.SMALL, "");
            pet2.setOwner(client2);
            db.create(pet1);
            db.create(pet2);

            Service service1 = new Service(db.nextId("Service"), "Vedziojimas Alfa", "Parke", 20.0, 60, true);
            service1.setCompany(company1);
            service1.assignEmployee(emp1);
            Service service2 = new Service(db.nextId("Service"), "Kirpimas Beta", "Salone", 35.0, 90, true);
            service2.setCompany(company2);
            service2.assignEmployee(emp2);
            db.create(service1);
            db.create(service2);

            Reservation res1 = new Reservation(db.nextId("Reservation"), "2026-11-21", "10:00", client1, pet1, service1, emp1);
            Reservation res2 = new Reservation(db.nextId("Reservation"), "2026-11-22", "11:00", client2, pet2, service2, emp2);
            db.create(res1);
            db.create(res2);

            Message msg1 = new Message(db.nextId("Message"), "Klausimas Alfa", "Ar galite 10 val?", res1, client1);
            Message msg2 = new Message(db.nextId("Message"), "Klausimas Beta", "Ar kirpsite?", res2, client2);
            msg1.setRecipient(owner1);
            db.create(msg1);
            db.create(msg2);

            Review desktopReview = new Review(db.nextId("Message"), "Review", "Good care", res1, client1, 5);
            desktopReview.setTargetUser(emp1);
            db.create(desktopReview);
            Review storedReview = db.read(Review.class, desktopReview.getId());
            assertEquals(emp1.getId(), storedReview.getTargetUser().getId());
            assertEquals(res1.getId() + ":" + client1.getId(), storedReview.getReviewSlot());
            assertTrue(storedReview.isReviewActive());

            CareLog careLog = new CareLog(db.nextId("CareLog"), res1, emp1);
            careLog.setStartedAt(LocalDateTime.of(2026, 11, 21, 10, 0));
            careLog.setActions("Walked");
            db.create(careLog);
            careLog.setFed(true);
            db.update(careLog);
            assertTrue(db.read(CareLog.class, careLog.getId()).isFed());
            CarePhoto carePhoto = new CarePhoto(db.nextId("CarePhoto"), careLog, "https://example.test/pet.jpg");
            db.create(carePhoto);
            carePhoto.setUrl("https://example.test/pet-2.jpg");
            db.update(carePhoto);
            assertEquals("https://example.test/pet-2.jpg", db.read(CarePhoto.class, carePhoto.getId()).getUrl());
            CarePhoto removablePhoto = new CarePhoto(db.nextId("CarePhoto"), careLog, "https://example.test/remove.jpg");
            db.create(removablePhoto);
            db.delete(CarePhoto.class, removablePhoto.getId());
            assertNull(db.read(CarePhoto.class, removablePhoto.getId()));
            CareLog removableLog = new CareLog(db.nextId("CareLog"), res2, emp2);
            db.create(removableLog);
            CarePhoto logPhoto = new CarePhoto(db.nextId("CarePhoto"), removableLog, "https://example.test/removable-log.jpg");
            db.create(logPhoto);
            db.delete(CareLog.class, removableLog.getId());
            assertNull(db.read(CareLog.class, removableLog.getId()));
            assertNull(db.read(CarePhoto.class, logPhoto.getId()));
            PublicComment rootComment = new PublicComment(db.nextId("PublicComment"), company1, admin, null, "Question");
            db.create(rootComment);
            PublicComment reply = new PublicComment(db.nextId("PublicComment"), company1, admin, rootComment, "Answer");
            db.create(reply);
            reply.setBody("Edited answer");
            db.update(reply);
            assertEquals(rootComment.getId(), db.read(PublicComment.class, reply.getId()).getParent().getId());
            assertEquals("Edited answer", db.read(PublicComment.class, reply.getId()).getBody());
            reply.setDeleted(true);
            db.update(reply);
            assertTrue(db.read(PublicComment.class, reply.getId()).isDeleted());

            runOnFxThread(() -> {
                // 1. Blocked user rejection
                FXMLLoader blockedLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
                blockedLoader.load();
                MainController blockedController = blockedLoader.getController();
                assertThrows(IllegalArgumentException.class, () -> blockedController.setCurrentUser(blockedClient));

                // 2. CompanyOwner #1 login & role isolation in MainController
                FXMLLoader ownerLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
                Parent ownerRoot = ownerLoader.load();
                Stage ownerStage = new Stage();
                ownerStage.setScene(new Scene(ownerRoot, 900, 600));
                MainController ownerController = ownerLoader.getController();
                ownerController.setCurrentUser(owner1);

                Button scheduleButton = getField(ownerController, "scheduleButton");
                Button serviceHistoryButton = getField(ownerController, "serviceHistoryButton");
                Button companyAddressesButton = getField(ownerController, "companyAddressesButton");
                Button adminRecordsButton = getField(ownerController, "adminRecordsButton");
                assertTrue(scheduleButton.isVisible(), "CompanyOwner must see Employee schedule button");
                assertTrue(serviceHistoryButton.isVisible(), "CompanyOwner must see Service reservations button");
                assertFalse(companyAddressesButton.isVisible(), "CompanyOwner must not see Admin company addresses button");
                assertFalse(adminRecordsButton.isVisible(), "CompanyOwner must not see administrator care and comments");

                FXMLLoader adminLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
                Parent adminRoot = adminLoader.load();
                Scene adminScene = new Scene(adminRoot, 920, 600);
                MainController adminController = adminLoader.getController();
                adminController.setCurrentUser(admin);
                assertTrue(((Button) getField(adminController, "adminRecordsButton")).isVisible());
                Stage addressStage = getField(adminController, "companyAddressesStage");
                assertNotNull(addressStage, "Admin address window must be attached after login");
                java.util.concurrent.atomic.AtomicInteger openings = new java.util.concurrent.atomic.AtomicInteger();
                addressStage.setOnShown(event -> { openings.incrementAndGet(); Platform.runLater(addressStage::close); });
                Button openAddresses = getField(adminController, "companyAddressesButton");
                openAddresses.fire();
                openAddresses.fire();
                assertEquals(2, openings.get());
                AdminRecordsWindow recordsWindow = new AdminRecordsWindow(db, admin);
                invokeMethod(recordsWindow, "refresh", new Class<?>[0]);
                assertEquals(1, ((ListView<CareLog>) getField(recordsWindow, "careLogs")).getItems().size());
                assertEquals(1, ((ListView<CarePhoto>) getField(recordsWindow, "photos")).getItems().size());
                assertEquals(2, ((ListView<PublicComment>) getField(recordsWindow, "comments")).getItems().size());

                TabPane mainTabs = getField(ownerController, "mainTabs");
                Tab petTab = getField(ownerController, "petTab");
                Tab userTab = getField(ownerController, "userTab");
                Tab relatedTab = getField(ownerController, "relatedTab");
                assertFalse(mainTabs.getTabs().contains(petTab), "Pet tab must be hidden for CompanyOwner");
                assertTrue(mainTabs.getTabs().contains(userTab), "User tab must be visible for CompanyOwner to manage employees");
                assertTrue(mainTabs.getTabs().contains(relatedTab), "Related records tab must be visible for CompanyOwner");

                TableView<Company> companyTable = getField(ownerController, "companyTable");
                TableView<User> userTable = getField(ownerController, "userTable");
                TableView<Service> serviceTable = getField(ownerController, "serviceTable");
                TableView<Reservation> reservationTable = getField(ownerController, "reservationTable");

                assertEquals(List.of(company1.getId()), companyTable.getItems().stream().map(Company::getId).toList());
                assertEquals(List.of(emp1.getId()), userTable.getItems().stream().map(User::getId).toList());
                assertEquals(List.of(service1.getId()), serviceTable.getItems().stream().map(Service::getId).toList());
                assertEquals(List.of(res1.getId()), reservationTable.getItems().stream().map(Reservation::getId).toList());

                // Permission helpers enforce company boundaries
                assertTrue((Boolean) invokeMethod(ownerController, "canManageCompany", new Class<?>[]{Company.class}, company1));
                assertFalse((Boolean) invokeMethod(ownerController, "canManageCompany", new Class<?>[]{Company.class}, company2));
                assertTrue((Boolean) invokeMethod(ownerController, "canManageUser", new Class<?>[]{User.class}, emp1));
                assertFalse((Boolean) invokeMethod(ownerController, "canManageUser", new Class<?>[]{User.class}, emp2));
                assertFalse((Boolean) invokeMethod(ownerController, "canManageUser", new Class<?>[]{User.class}, client1));
                assertTrue((Boolean) invokeMethod(ownerController, "canManageService", new Class<?>[]{Service.class}, service1));
                assertFalse((Boolean) invokeMethod(ownerController, "canManageService", new Class<?>[]{Service.class}, service2));
                assertTrue((Boolean) invokeMethod(ownerController, "canManageReservation", new Class<?>[]{Reservation.class}, res1));
                assertFalse((Boolean) invokeMethod(ownerController, "canManageReservation", new Class<?>[]{Reservation.class}, res2));

                // RelatedRecordsController filters messages to CompanyOwner's company reservations only
                RelatedRecordsController relatedController = getField(ownerController, "relatedRecordsController");
                TableView<Message> messageTable = getField(relatedController, "messageTable");
                assertEquals(List.of(msg1.getId()), messageTable.getItems().stream().map(Message::getId).toList());

                assertTrue(messageTable.getItems().getFirst().isUnreadFor(owner1));
                assertFalse(messageTable.getItems().getFirst().isUnreadFor(client1));
                db.markMessageRead(msg1.getId(), owner2);
                assertNull(db.read(Message.class, msg1.getId()).getReadAt());
                messageTable.getSelectionModel().selectFirst();
                Button markRead = getField(relatedController, "markReadButton");
                assertFalse(markRead.isDisabled());
                markRead.fire();
                LocalDateTime readAt = db.read(Message.class, msg1.getId()).getReadAt();
                assertNotNull(readAt);
                db.markMessageRead(msg1.getId(), owner1);
                assertEquals(readAt, db.read(Message.class, msg1.getId()).getReadAt());
                assertFalse(messageTable.getItems().getFirst().isUnreadFor(owner1));

                // 3. CompanyOwner creates an Employee via UserFormController restricted to owner1's company
                FXMLLoader userFormLoader = new FXMLLoader(HelloApplication.class.getResource("user-form.fxml"));
                Parent userFormRoot = userFormLoader.load();
                Stage userFormStage = new Stage();
                userFormStage.setScene(new Scene(userFormRoot));
                UserFormController userForm = userFormLoader.getController();
                userForm.setUserId(db.nextId("User"));
                userForm.setAvailableCompanies(FXCollections.observableArrayList(company1));
                userForm.restrictToEmployee(company1);

                ComboBox<UserRole> roleBox = getField(userForm, "userRoleComboBox");
                ComboBox<Company> companyBox = getField(userForm, "userCompanyComboBox");
                assertTrue(roleBox.isDisabled());
                assertEquals(UserRole.EMPLOYEE, roleBox.getValue());
                assertTrue(companyBox.isDisabled());
                assertEquals(company1.getId(), companyBox.getValue().getId());

                ((TextField) getField(userForm, "userUsernameField")).setText("emp1_new_jfx");
                ((PasswordField) getField(userForm, "userPasswordField")).setText("pass123");
                ((TextField) getField(userForm, "userFirstNameField")).setText("Rasa");
                ((TextField) getField(userForm, "userLastNameField")).setText("Alfiene");
                ((TextField) getField(userForm, "userEmailField")).setText("rasa@jfx.lt");
                ((TextField) getField(userForm, "userPhoneField")).setText("+37060000099");
                ((TextArea) getField(userForm, "userDescriptionArea")).setText("Trainee");
                ((CheckBox) getField(userForm, "userActiveCheckBox")).setSelected(true);
                invokeMethod(userForm, "handleSave", new Class<?>[0]);

                User createdUser = userForm.getUser();
                assertNotNull(createdUser);
                assertInstanceOf(Employee.class, createdUser);
                Employee createdEmployee = (Employee) createdUser;
                company1.addEmployee(createdEmployee);
                db.create(createdEmployee);

                // 4. CompanyOwner creates & edits a Service via ServiceFormController
                FXMLLoader serviceFormLoader = new FXMLLoader(HelloApplication.class.getResource("service-form.fxml"));
                Parent serviceFormRoot = serviceFormLoader.load();
                Stage serviceFormStage = new Stage();
                serviceFormStage.setScene(new Scene(serviceFormRoot));
                serviceFormRoot.applyCss();
                serviceFormRoot.layout();
                ServiceFormController serviceForm = serviceFormLoader.getController();
                int newServiceId = db.nextId("Service");
                serviceForm.setServiceId(newServiceId);
                serviceForm.setAvailableCompanies(FXCollections.observableArrayList(company1));
                serviceForm.setAvailableEmployees(FXCollections.observableArrayList(emp1, createdEmployee));

                ((TextField) getField(serviceForm, "serviceNameField")).setText("Maudymas Alfa");
                ((TextArea) getField(serviceForm, "serviceDescriptionArea")).setText("Su sampunu");
                ((TextField) getField(serviceForm, "serviceTypeField")).setText("GROOMING");
                ((TextField) getField(serviceForm, "serviceSpeciesField")).setText("DOG,CAT");
                ((TextField) getField(serviceForm, "serviceSizesField")).setText("SMALL,MEDIUM");
                ((TextField) getField(serviceForm, "serviceLocationField")).setText("SALON");
                ((TextField) getField(serviceForm, "servicePriceField")).setText("28.50");
                ((TextField) getField(serviceForm, "serviceDurationField")).setText("2");
                ((ComboBox<String>) getField(serviceForm, "serviceDurationUnitComboBox")).setValue("Hours");
                ((ComboBox<Company>) getField(serviceForm, "serviceCompanyComboBox")).setValue(company1);
                ((CheckBox) getField(serviceForm, "serviceActiveCheckBox")).setSelected(true);
                ListView<Employee> empListView = getField(serviceForm, "serviceEmployeeListView");
                empListView.getSelectionModel().selectAll();
                invokeMethod(serviceForm, "handleSave", new Class<?>[0]);

                Service createdService = serviceForm.getService();
                assertNotNull(createdService);
                assertEquals(120, createdService.getDurationMinutes());
                assertEquals(28.50, createdService.getPrice(), 0.001);
                assertEquals("DOG,CAT", createdService.getAllowedSpecies());
                assertEquals("SMALL,MEDIUM", createdService.getAllowedSizes());
                company1.addService(createdService);
                for (Employee selectedEmp : serviceForm.getSelectedEmployees()) {
                    createdService.assignEmployee(selectedEmp);
                }
                db.create(createdService);

                // 5. CompanyOwner manages employee WorkSchedule and ScheduleBlock (as in ScheduleWindow)
                WorkSchedule schedule = new WorkSchedule(db.nextId("WorkSchedule"), emp1, 5,
                        LocalTime.of(9, 0), LocalTime.of(17, 0), 2);
                db.create(schedule);
                ScheduleBlock block = new ScheduleBlock(db.nextId("ScheduleBlock"), emp1,
                        LocalDateTime.of(LocalDate.of(2026, 11, 21), LocalTime.of(12, 0)),
                        LocalDateTime.of(LocalDate.of(2026, 11, 21), LocalTime.of(13, 0)), "Pietus");
                db.create(block);
                assertEquals(1, db.readAll(WorkSchedule.class).stream()
                        .filter(s -> s.getEmployee().getId() == emp1.getId()).count());
                assertEquals(1, db.readAll(ScheduleBlock.class).stream()
                        .filter(s -> s.getEmployee().getId() == emp1.getId()).count());

                // 6. CompanyOwner updates Reservation status via ReservationFormController (setStatusOnly)
                FXMLLoader resFormLoader = new FXMLLoader(HelloApplication.class.getResource("reservation-form.fxml"));
                Parent resFormRoot = resFormLoader.load();
                Stage resFormStage = new Stage();
                resFormStage.setScene(new Scene(resFormRoot));
                ReservationFormController resForm = resFormLoader.getController();
                resForm.setAvailableData(
                        FXCollections.observableArrayList(client1, emp1),
                        FXCollections.observableArrayList(pet1),
                        FXCollections.observableArrayList(service1)
                );
                resForm.setReservationToEdit(res1);
                resForm.setStatusOnly();

                assertTrue(((DatePicker) getField(resForm, "reservationDatePicker")).isDisabled());
                assertTrue(((ComboBox<?>) getField(resForm, "reservationClientComboBox")).isDisabled());
                assertTrue(((ComboBox<?>) getField(resForm, "reservationServiceComboBox")).isDisabled());
                ComboBox<ReservationStatus> statusBox = getField(resForm, "reservationStatusComboBox");
                assertFalse(statusBox.isDisabled());
                statusBox.setValue(ReservationStatus.CONFIRMED);
                invokeMethod(resForm, "handleSave", new Class<?>[0]);

                Reservation updatedRes = resForm.getReservation();
                assertNotNull(updatedRes);
                assertEquals(ReservationStatus.CONFIRMED, updatedRes.getStatus());
                db.saveReservation(updatedRes, false);
                assertEquals(ReservationStatus.CONFIRMED, db.read(Reservation.class, res1.getId()).getStatus());

                // Reload ownerController and verify new employee, new service, and updated reservation status
                invokeMethod(ownerController, "reloadData", new Class<?>[0]);
                assertEquals(2, userTable.getItems().size(), "CompanyOwner should see 2 employees in their company");
                assertEquals(2, serviceTable.getItems().size(), "CompanyOwner should see 2 services in their company");
                assertEquals(ReservationStatus.CONFIRMED, reservationTable.getItems().get(0).getStatus());

                // 7. Client #1 vs Client #2 isolation in MainController
                FXMLLoader clientLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
                clientLoader.load();
                MainController clientController = clientLoader.getController();
                clientController.setCurrentUser(client1);

                TableView<Pet> clientPets = getField(clientController, "petTable");
                TableView<Reservation> clientRes = getField(clientController, "reservationTable");
                TabPane clientTabs = getField(clientController, "mainTabs");
                assertFalse(clientTabs.getTabs().contains((Tab) getField(clientController, "userTab")));
                assertEquals(List.of(pet1.getId()), clientPets.getItems().stream().map(Pet::getId).toList());
                assertEquals(List.of(res1.getId()), clientRes.getItems().stream().map(Reservation::getId).toList());

                // 8. Employee #1 isolation in MainController
                FXMLLoader empLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
                empLoader.load();
                MainController empController = empLoader.getController();
                empController.setCurrentUser(emp1);

                TableView<Company> empCompanies = getField(empController, "companyTable");
                TableView<Service> empServices = getField(empController, "serviceTable");
                TableView<Reservation> empReservations = getField(empController, "reservationTable");
                assertEquals(List.of(company1.getId()), empCompanies.getItems().stream().map(Company::getId).toList());
                assertEquals(List.of(service1.getId(), createdService.getId()),
                        empServices.getItems().stream().map(Service::getId).sorted().toList());
                assertEquals(List.of(res1.getId()), empReservations.getItems().stream().map(Reservation::getId).toList());

                // 9. Administrator CRUD dialogs: CompanyFormController, PetFormController, ReservationFormController, and AdminRecordsWindow dialog interactions
                FXMLLoader companyFormLoader = new FXMLLoader(HelloApplication.class.getResource("company-form.fxml"));
                Parent companyFormRoot = companyFormLoader.load();
                Stage companyFormStage = new Stage();
                companyFormStage.setScene(new Scene(companyFormRoot));
                CompanyFormController companyForm = companyFormLoader.getController();
                int newCompanyId = db.nextId("Company");
                companyForm.setCompanyId(newCompanyId);
                ((TextField) getField(companyForm, "companyNameField")).setText("Gamma Vet");
                ((TextField) getField(companyForm, "companyCityField")).setText("Klaipeda");
                ((TextField) getField(companyForm, "companyAddressField")).setText("Tiltu 5");
                ((TextArea) getField(companyForm, "companyDescriptionArea")).setText("24/7 Vet Clinic");
                ((CheckBox) getField(companyForm, "companyActiveCheckBox")).setSelected(true);
                invokeMethod(companyForm, "handleSave", new Class<?>[0]);
                Company createdCompany = companyForm.getCompany();
                assertNotNull(createdCompany);
                db.create(createdCompany);

                companyForm.setCompanyToEdit(createdCompany);
                ((TextField) getField(companyForm, "companyCityField")).setText("Palanga");
                invokeMethod(companyForm, "handleSave", new Class<?>[0]);
                Company editedCompany = companyForm.getCompany();
                db.update(editedCompany);
                assertEquals("Palanga", db.read(Company.class, newCompanyId).getCity());

                FXMLLoader petFormLoader = new FXMLLoader(HelloApplication.class.getResource("pet-form.fxml"));
                Parent petFormRoot = petFormLoader.load();
                Stage petFormStage = new Stage();
                petFormStage.setScene(new Scene(petFormRoot));
                PetFormController petForm = petFormLoader.getController();
                int newPetId = db.nextId("Pet");
                petForm.setPetId(newPetId);
                petForm.setAvailableClients(FXCollections.observableArrayList(client1, client2));
                ((TextField) getField(petForm, "nameField")).setText("Bela");
                ((ComboBox<PetSpecies>) getField(petForm, "speciesComboBox")).setValue(PetSpecies.DOG);
                ((TextField) getField(petForm, "breedField")).setText("Biglis");
                ((ComboBox<PetSize>) getField(petForm, "sizeComboBox")).setValue(PetSize.SMALL);
                ((ComboBox<Client>) getField(petForm, "petOwnerComboBox")).setValue(client1);
                ((TextArea) getField(petForm, "descriptionArea")).setText("Draugiska");
                invokeMethod(petForm, "handleSave", new Class<?>[0]);
                Pet createdPet = petForm.getPet();
                assertNotNull(createdPet);
                createdPet.setOwner(petForm.getSelectedOwner());
                db.create(createdPet);
                assertEquals("Bela", db.read(Pet.class, newPetId).getName());

                // Admin full ReservationFormController create & edit dialog
                FXMLLoader adminResFormLoader = new FXMLLoader(HelloApplication.class.getResource("reservation-form.fxml"));
                Parent adminResFormRoot = adminResFormLoader.load();
                Stage adminResFormStage = new Stage();
                adminResFormStage.setScene(new Scene(adminResFormRoot));
                ReservationFormController adminResForm = adminResFormLoader.getController();
                int newResId = db.nextId("Reservation");
                adminResForm.setReservationId(newResId);
                adminResForm.setAvailableData(
                        FXCollections.observableArrayList(client1, client2, emp1, emp2),
                        FXCollections.observableArrayList(pet1, pet2, createdPet),
                        FXCollections.observableArrayList(service1, service2)
                );
                LocalDate futureResDate = LocalDate.now().plusDays(7);
                ((DatePicker) getField(adminResForm, "reservationDatePicker")).setValue(futureResDate);
                ((ComboBox<String>) getField(adminResForm, "reservationHourComboBox")).setValue("14");
                ((ComboBox<String>) getField(adminResForm, "reservationMinuteComboBox")).setValue("00");
                ((ComboBox<Client>) getField(adminResForm, "reservationClientComboBox")).setValue(client1);
                ((ComboBox<Pet>) getField(adminResForm, "reservationPetComboBox")).setValue(createdPet);
                ((ComboBox<Service>) getField(adminResForm, "reservationServiceComboBox")).setValue(service1);
                ((ComboBox<Employee>) getField(adminResForm, "reservationEmployeeComboBox")).setValue(emp1);
                ((ComboBox<ReservationStatus>) getField(adminResForm, "reservationStatusComboBox")).setValue(ReservationStatus.PENDING);
                invokeMethod(adminResForm, "handleSave", new Class<?>[0]);
                Reservation adminCreatedRes = adminResForm.getReservation();
                assertNotNull(adminCreatedRes);
                LocalTime bookedStart = LocalTime.parse(adminCreatedRes.getTime());
                db.create(new WorkSchedule(db.nextId("WorkSchedule"), emp1, futureResDate.getDayOfWeek().getValue(),
                        futureResDate, bookedStart, bookedStart.plusHours(3), 1));
                db.saveReservation(adminCreatedRes, true);
                Reservation overlapping = new Reservation(db.nextId("Reservation"), futureResDate.toString(),
                        adminCreatedRes.getTime(), client1, createdPet, service1, emp1);
                assertThrows(IllegalArgumentException.class, () -> db.saveReservation(overlapping, true));
                adminCreatedRes.setTime("03:00");
                assertThrows(IllegalArgumentException.class, () -> db.saveReservation(adminCreatedRes, false));
                assertEquals(bookedStart.toString(), db.read(Reservation.class, adminCreatedRes.getId()).getTime());
                adminCreatedRes.setTime(bookedStart.toString());
                assertEquals("14:00", db.read(Reservation.class, newResId).getTime());

                // AdminRecordsWindow modal dialog driving (Add CareLog, Add CarePhoto, Add PublicComment, Edit PublicComment, Delete CarePhoto)
                scheduleModalDialogDriver(() -> {
                    for (javafx.stage.Window w : new java.util.ArrayList<>(javafx.stage.Window.getWindows())) {
                        if (w instanceof Stage s && s.isShowing() && "Add care record".equals(s.getTitle())) {
                            DialogPane pane = (DialogPane) s.getScene().getRoot();
                            javafx.scene.layout.GridPane grid = (javafx.scene.layout.GridPane) pane.getContent();
                            for (javafx.scene.Node node : grid.getChildren()) {
                                if (node instanceof ComboBox<?> cb) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<Reservation> rBox = (ComboBox<Reservation>) cb;
                                    rBox.setValue(adminCreatedRes);
                                } else if (node instanceof TextField tf) {
                                    Integer row = javafx.scene.layout.GridPane.getRowIndex(node);
                                    if (row != null && row == 1) tf.setText(futureResDate + "T14:00");
                                    if (row != null && row == 2) tf.setText(futureResDate + "T15:00");
                                    if (row != null && row == 4) tf.setText("2.4");
                                } else if (node instanceof TextArea ta) {
                                    ta.setText("Admin dialog care record");
                                } else if (node instanceof CheckBox chk) {
                                    chk.setSelected(true);
                                }
                            }
                            ((Button) pane.lookupButton(ButtonType.OK)).fire();
                        }
                    }
                });
                invokeMethod(recordsWindow, "careForm", new Class<?>[]{CareLog.class}, new Object[]{null});
                ListView<CareLog> careLogsList = getField(recordsWindow, "careLogs");
                assertEquals(2, careLogsList.getItems().size(), "Admin dialog should have added second CareLog");
                CareLog dialogCareLog = careLogsList.getItems().stream()
                        .filter(c -> c.getReservation().getId() == adminCreatedRes.getId()).findFirst().orElseThrow();
                assertEquals("Admin dialog care record", dialogCareLog.getActions());
                assertTrue(dialogCareLog.isFed());

                scheduleModalDialogDriver(() -> {
                    for (javafx.stage.Window w : new java.util.ArrayList<>(javafx.stage.Window.getWindows())) {
                        if (w instanceof Stage s && s.isShowing() && "Add photo link".equals(s.getTitle())) {
                            DialogPane pane = (DialogPane) s.getScene().getRoot();
                            javafx.scene.layout.GridPane grid = (javafx.scene.layout.GridPane) pane.getContent();
                            for (javafx.scene.Node node : grid.getChildren()) {
                                if (node instanceof ComboBox<?> cb) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<CareLog> cBox = (ComboBox<CareLog>) cb;
                                    cBox.setValue(dialogCareLog);
                                } else if (node instanceof TextField tf) {
                                    tf.setText("https://example.test/admin-dialog-photo.png");
                                }
                            }
                            ((Button) pane.lookupButton(ButtonType.OK)).fire();
                        }
                    }
                });
                invokeMethod(recordsWindow, "photoForm", new Class<?>[]{CarePhoto.class}, new Object[]{null});
                ListView<CarePhoto> photosList = getField(recordsWindow, "photos");
                assertEquals(2, photosList.getItems().size(), "Admin dialog should have added second CarePhoto");

                scheduleModalDialogDriver(() -> {
                    for (javafx.stage.Window w : new java.util.ArrayList<>(javafx.stage.Window.getWindows())) {
                        if (w instanceof Stage s && s.isShowing() && "Add public comment".equals(s.getTitle())) {
                            DialogPane pane = (DialogPane) s.getScene().getRoot();
                            javafx.scene.layout.GridPane grid = (javafx.scene.layout.GridPane) pane.getContent();
                            for (javafx.scene.Node node : grid.getChildren()) {
                                Integer row = javafx.scene.layout.GridPane.getRowIndex(node);
                                if (node instanceof ComboBox<?> cb && row != null && row == 0) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<Company> compBox = (ComboBox<Company>) cb;
                                    compBox.setValue(company1);
                                } else if (node instanceof TextArea ta) {
                                    ta.setText("Admin dialog comment");
                                }
                            }
                            ((Button) pane.lookupButton(ButtonType.OK)).fire();
                        }
                    }
                });
                invokeMethod(recordsWindow, "commentForm", new Class<?>[]{PublicComment.class}, new Object[]{null});
                ListView<PublicComment> commentsList = getField(recordsWindow, "comments");
                assertEquals(3, commentsList.getItems().size(), "Admin dialog should have added third PublicComment");

                // RelatedRecordsController modal dialogs: Add Address, Add Incident, Add Message, Add Review
                RelatedRecordsController adminRelatedController = getField(adminController, "relatedRecordsController");
                adminRelatedController.setCurrentUser(admin);
                adminRelatedController.reload();

                scheduleModalDialogDriver(() -> {
                    for (javafx.stage.Window w : new java.util.ArrayList<>(javafx.stage.Window.getWindows())) {
                        if (w instanceof Stage s && s.isShowing() && "Add address".equals(s.getTitle())) {
                            DialogPane pane = (DialogPane) s.getScene().getRoot();
                            javafx.scene.layout.GridPane grid = (javafx.scene.layout.GridPane) pane.getContent();
                            for (javafx.scene.Node node : grid.getChildren()) {
                                Integer row = javafx.scene.layout.GridPane.getRowIndex(node);
                                if (node instanceof ComboBox<?> cb && row != null && row == 6) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<Company> compBox = (ComboBox<Company>) cb;
                                    compBox.setValue(createdCompany);
                                    compBox.getOnAction().handle(new javafx.event.ActionEvent());
                                } else if (node instanceof TextField tf && row != null && row == 5) {
                                    tf.setText("Lithuania");
                                }
                            }
                            ((Button) pane.lookupButton(ButtonType.OK)).fire();
                        }
                    }
                });
                assertTrue((Boolean) invokeMethod(adminRelatedController, "addressForm", new Class<?>[]{Address.class}, new Object[]{null}));
                TableView<Address> addressTable = getField(adminRelatedController, "addressTable");
                assertEquals(1, addressTable.getItems().size());
                Address savedAddress = addressTable.getItems().getFirst();
                savedAddress.setStreetAddressLine1("Nauja g. 9");
                savedAddress.setCity("Klaipėda");
                db.saveAddress(savedAddress, false);
                assertEquals("Nauja g. 9", db.read(Company.class, createdCompany.getId()).getAddress());
                assertEquals("Klaipėda", db.read(Address.class, savedAddress.getId()).getCity());

                scheduleModalDialogDriver(() -> {
                    for (javafx.stage.Window w : new java.util.ArrayList<>(javafx.stage.Window.getWindows())) {
                        if (w instanceof Stage s && s.isShowing() && "Add incident".equals(s.getTitle())) {
                            DialogPane pane = (DialogPane) s.getScene().getRoot();
                            javafx.scene.layout.GridPane grid = (javafx.scene.layout.GridPane) pane.getContent();
                            for (javafx.scene.Node node : grid.getChildren()) {
                                Integer row = javafx.scene.layout.GridPane.getRowIndex(node);
                                if (node instanceof ComboBox<?> cb && row != null && row == 0) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<Reservation> resBox = (ComboBox<Reservation>) cb;
                                    resBox.setValue(res1);
                                } else if (node instanceof ComboBox<?> cb && row != null && row == 1) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<Employee> empBox = (ComboBox<Employee>) cb;
                                    empBox.setValue(emp1);
                                } else if (node instanceof TextArea ta) {
                                    ta.setText("Admin dialog incident");
                                }
                            }
                            ((Button) pane.lookupButton(ButtonType.OK)).fire();
                        }
                    }
                });
                invokeMethod(adminRelatedController, "incidentForm", new Class<?>[]{Incident.class}, new Object[]{null});
                assertEquals(1, ((TableView<Incident>) getField(adminRelatedController, "incidentTable")).getItems().size());

                scheduleModalDialogDriver(() -> {
                    for (javafx.stage.Window w : new java.util.ArrayList<>(javafx.stage.Window.getWindows())) {
                        if (w instanceof Stage s && s.isShowing() && "Add message".equals(s.getTitle())) {
                            DialogPane pane = (DialogPane) s.getScene().getRoot();
                            javafx.scene.layout.GridPane grid = (javafx.scene.layout.GridPane) pane.getContent();
                            for (javafx.scene.Node node : grid.getChildren()) {
                                Integer row = javafx.scene.layout.GridPane.getRowIndex(node);
                                if (node instanceof ComboBox<?> cb && row != null && row == 0) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<Reservation> resBox = (ComboBox<Reservation>) cb;
                                    resBox.setValue(res1);
                                } else if (node instanceof ComboBox<?> cb && row != null && row == 2) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<User> recBox = (ComboBox<User>) cb;
                                    recBox.setValue(client1);
                                } else if (node instanceof TextField tf && row != null && row == 3) {
                                    tf.setText("Admin msg");
                                } else if (node instanceof TextArea ta) {
                                    ta.setText("Admin dialog message body");
                                }
                            }
                            ((Button) pane.lookupButton(ButtonType.OK)).fire();
                        }
                    }
                });
                invokeMethod(adminRelatedController, "messageForm", new Class<?>[]{Message.class, boolean.class}, null, false);
                assertEquals(3, ((TableView<Message>) getField(adminRelatedController, "messageTable")).getItems().size());

                res1.setStatus(ReservationStatus.COMPLETED);
                db.update(res1);
                scheduleModalDialogDriver(() -> {
                    for (javafx.stage.Window w : new java.util.ArrayList<>(javafx.stage.Window.getWindows())) {
                        if (w instanceof Stage s && s.isShowing() && "Add review".equals(s.getTitle())) {
                            DialogPane pane = (DialogPane) s.getScene().getRoot();
                            javafx.scene.layout.GridPane grid = (javafx.scene.layout.GridPane) pane.getContent();
                            for (javafx.scene.Node node : grid.getChildren()) {
                                Integer row = javafx.scene.layout.GridPane.getRowIndex(node);
                                if (node instanceof ComboBox<?> cb && row != null && row == 0) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<Reservation> resBox = (ComboBox<Reservation>) cb;
                                    resBox.setValue(res1);
                                } else if (node instanceof ComboBox<?> cb && row != null && row == 1) {
                                    @SuppressWarnings("unchecked")
                                    ComboBox<User> senderBox = (ComboBox<User>) cb;
                                    senderBox.setValue(emp1);
                                } else if (node instanceof TextField tf && row != null && row == 3) {
                                    tf.setText("Admin review");
                                } else if (node instanceof TextArea ta) {
                                    ta.setText("Admin dialog review body");
                                }
                            }
                            ((Button) pane.lookupButton(ButtonType.OK)).fire();
                        }
                    }
                });
                invokeMethod(adminRelatedController, "messageForm", new Class<?>[]{Message.class, boolean.class}, null, true);
                assertEquals(2, ((TableView<Review>) getField(adminRelatedController, "reviewTable")).getItems().size());

                Message outgoing = new Message(db.nextId("Message"), "Reply", "Original", res1, owner1);
                outgoing.setRecipient(client1);
                db.create(outgoing);
                db.markMessageRead(outgoing.getId(), client1);
                LocalDateTime originalRead = db.read(Message.class, outgoing.getId()).getReadAt();
                assertNotNull(originalRead);
                relatedController.reload();
                messageTable.getSelectionModel().select(messageTable.getItems().stream()
                        .filter(m -> m.getId() == outgoing.getId()).findFirst().orElseThrow());
                Button editOwn = getField(relatedController, "editMessageButton");
                assertFalse(editOwn.isDisabled());
                Platform.runLater(() -> {
                    Stage modal = javafx.stage.Window.getWindows().stream().filter(w -> w instanceof Stage s
                            && s.isShowing() && "Edit my message".equals(s.getTitle())).map(Stage.class::cast).findFirst().orElseThrow();
                    DialogPane pane = (DialogPane) modal.getScene().getRoot();
                    ((TextArea) pane.lookup(".text-area")).setText("Edited response");
                    ((Button) pane.lookupButton(ButtonType.OK)).fire();
                });
                editOwn.fire();
                Message revised = db.read(Message.class, outgoing.getId());
                assertTrue(revised.isEdited());
                assertEquals("Edited response", revised.getMessageBody());
                assertEquals(originalRead, revised.getReadAt());
                assertTrue(revised.getRecipient().sameUser(client1));

                Button discussion = getField(ownerController, "profileCommentsButton");
                assertTrue(discussion.isVisible());
                AtomicReference<Throwable> dialogFailure = new AtomicReference<>();
                Platform.runLater(() -> {
                    Stage window = javafx.stage.Window.getWindows().stream().filter(w -> w instanceof Stage s
                            && "Profile comments".equals(s.getTitle()) && s.isShowing()).map(Stage.class::cast).findFirst().orElseThrow();
                    try {
                        ComboBox<CommentProfile> profiles = (ComboBox<CommentProfile>) window.getScene().lookup(".combo-box");
                        assertTrue(profiles.getItems().stream().anyMatch(p -> p instanceof Employee e && e.sameUser(emp1)));
                        assertFalse(profiles.getItems().stream().anyMatch(p -> p instanceof Employee e && e.sameUser(emp2)));
                        ListView<PublicComment> thread = (ListView<PublicComment>) window.getScene().lookup("#profileCommentList");
                        thread.getSelectionModel().select(thread.getItems().stream().filter(c -> c.getId() == rootComment.getId())
                                .findFirst().orElseThrow());
                        Button replyButton = window.getScene().getRoot().lookupAll(".button").stream()
                                .filter(b -> b instanceof Button button && "Reply".equals(button.getText()))
                                .map(Button.class::cast).findFirst().orElseThrow();
                        Platform.runLater(() -> {
                            Stage modal = javafx.stage.Window.getWindows().stream().filter(w -> w instanceof Stage s
                                    && s.isShowing() && "Reply".equals(s.getTitle())).map(Stage.class::cast).findFirst().orElseThrow();
                            DialogPane pane = (DialogPane) modal.getScene().getRoot();
                            ((TextField) pane.lookup(".text-field")).setText("Company owner reply");
                            ((Button) pane.lookupButton(ButtonType.OK)).fire();
                        });
                        replyButton.fire();
                        assertTrue(thread.getItems().stream().anyMatch(c -> c.getAuthor().sameUser(owner1) && c.getParent() != null
                                && c.getParent().getId() == rootComment.getId() && "Company owner reply".equals(c.getBody())));
                    } catch (Throwable failure) { dialogFailure.set(failure); }
                    finally { window.close(); }
                });
                discussion.fire();
                if (dialogFailure.get() != null) throw new AssertionError(dialogFailure.get());

                serviceTable.getSelectionModel().select(serviceTable.getItems().stream()
                        .filter(s -> s.getId() == service1.getId()).findFirst().orElseThrow());
                Platform.runLater(() -> {
                    Stage window = javafx.stage.Window.getWindows().stream().filter(w -> w instanceof Stage s
                            && "Edit Service".equals(s.getTitle()) && s.isShowing()).map(Stage.class::cast).findFirst().orElseThrow();
                    ((TextField) window.getScene().lookup("#servicePriceField")).setText("5.50");
                    ((Button) window.getScene().lookup("#serviceSaveButton")).fire();
                });
                invokeMethod(ownerController, "handleEditService", new Class<?>[0]);
                Service repriced = db.read(Service.class, service1.getId());
                assertEquals(5.5, repriced.getPrice(), 0.0001);
                assertTrue(repriced.getEmployees().stream().anyMatch(e -> e.sameUser(emp1)));

                addressTable.getSelectionModel().select(savedAddress);
                invokeMethod(adminRelatedController, "deleteAddress", new Class<?>[0]);
                assertNull(db.read(Address.class, savedAddress.getId()));

                if (Boolean.getBoolean("petcare.capture.report")) {
                    admin.setUsername("admin");
                    adminController.setCurrentUser(admin);
                    careLog.setEndedAt(LocalDateTime.of(2026, 11, 21, 12, 0));
                    careLog.setActions("Pasivaikščiojimas parke (3.2 km), pamaitintas");
                    db.update(careLog);
                    dialogCareLog.setActions("Kailio priežiūra ir patikra");
                    db.update(dialogCareLog);
                    invokeMethod(recordsWindow, "refresh", new Class<?>[0]);

                    TabPane adminTabs = getField(adminController, "mainTabs");
                    Tab resTab = getField(adminController, "reservationTab");
                    adminTabs.getSelectionModel().select(resTab);
                    adminRoot.applyCss();
                    adminRoot.layout();
                    saveSceneSnapshotPpm(adminScene, java.nio.file.Path.of("/tmp/preview/desktop-reservations.ppm"));

                    Stage recordsStage = getField(recordsWindow, "stage");
                    recordsStage.getScene().getRoot().applyCss();
                    recordsStage.getScene().getRoot().layout();
                    saveSceneSnapshotPpm(recordsStage.getScene(), java.nio.file.Path.of("/tmp/preview/desktop-care-comments.ppm"));
                }
            });
        } finally {
            HelloApplication.entityManagerFactory = previousFactory;
            testFactory.close();
            try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/", "root", "");
                 Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("DROP DATABASE IF EXISTS " + schema);
            }
        }
    }

    private static void saveSceneSnapshotPpm(Scene scene, java.nio.file.Path target) throws Exception {
        javafx.scene.image.WritableImage fxImage = scene.snapshot(null);
        int width = (int) fxImage.getWidth();
        int height = (int) fxImage.getHeight();
        javafx.scene.image.PixelReader reader = fxImage.getPixelReader();
        try (java.io.BufferedOutputStream out = new java.io.BufferedOutputStream(java.nio.file.Files.newOutputStream(target))) {
            out.write(("P6\n" + width + " " + height + "\n255\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = reader.getArgb(x, y);
                    out.write((argb >> 16) & 0xFF);
                    out.write((argb >> 8) & 0xFF);
                    out.write(argb & 0xFF);
                }
            }
        }
    }

    private static void scheduleModalDialogDriver(Runnable action) {
        Thread driver = new Thread(() -> {
            try {
                Thread.sleep(150);
                Platform.runLater(action);
            } catch (InterruptedException ignored) {
            }
        });
        driver.setDaemon(true);
        driver.start();
    }
}
