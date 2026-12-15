package coursework.petcaresystem.controllers;

import coursework.petcaresystem.HelloApplication;
import coursework.petcaresystem.enums.IncidentStatus;
import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.hibernate.GenericHibernate;
import coursework.petcaresystem.model.*;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.net.URL;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ResourceBundle;

public class RelatedRecordsController implements Initializable {
    @FXML private TabPane relatedTabs;
    @FXML private Tab addressTab;
    @FXML private Tab messageTab;
    @FXML private Tab reviewTab;
    @FXML private TableView<Address> addressTable;
    @FXML private TableView<Message> messageTable;
    @FXML private TableView<Incident> incidentTable;
    @FXML private TableView<Review> reviewTable;
    @FXML private TextField addressFilterField;
    @FXML private TextField messageFilterField;
    @FXML private TextField incidentFilterField;
    @FXML private TextField reviewFilterField;
    @FXML private Button markReadButton;
    @FXML private Button editMessageButton;
    @FXML private Button deleteMessageButton;
    @FXML private Button editReviewButton;
    @FXML private Button deleteReviewButton;

    private User currentUser;

    private final GenericHibernate hibernate = new GenericHibernate(HelloApplication.entityManagerFactory);
    private final ObservableList<Address> addresses = FXCollections.observableArrayList();
    private final ObservableList<Message> messages = FXCollections.observableArrayList();
    private final ObservableList<Incident> incidents = FXCollections.observableArrayList();
    private final ObservableList<Review> reviews = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resources) {
        TableColumn<Address, Integer> addressId = new TableColumn<>("ID");
        addressId.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getId()));
        TableColumn<Address, String> addressStreet = new TableColumn<>("Street");
        addressStreet.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getCompany() == null ? data.getValue().getStreetAddressLine1() : data.getValue().getCompany().getAddress()));
        TableColumn<Address, String> addressCity = new TableColumn<>("City");
        addressCity.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getCompany() == null ? data.getValue().getCity() : data.getValue().getCompany().getCity()));
        TableColumn<Address, String> addressCompany = new TableColumn<>("Company");
        addressCompany.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getCompany() == null ? "" : data.getValue().getCompany().getName()));
        addressTable.getColumns().addAll(addressId, addressStreet, addressCity, addressCompany);
        addressTable.setItems(addresses);

        TableColumn<Message, Integer> messageId = new TableColumn<>("ID");
        messageId.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getId()));
        TableColumn<Message, String> messageReservation = new TableColumn<>("Reservation");
        messageReservation.setCellValueFactory(data -> new ReadOnlyStringWrapper(Integer.toString(data.getValue().getReservation().getId())));
        TableColumn<Message, String> messageSender = new TableColumn<>("Sender");
        messageSender.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getSender().toString()));
        TableColumn<Message, String> messageText = new TableColumn<>("Text");
        messageText.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getMessageBody()));
        TableColumn<Message, Boolean> messageUnread = new TableColumn<>("Unread");
        messageUnread.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().isUnreadFor(currentUser)));
        TableColumn<Message, String> recipient = new TableColumn<>("Recipient");
        recipient.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getRecipient() == null
                ? "Reservation participants" : d.getValue().getRecipient().toString()));
        TableColumn<Message, LocalDateTime> sent = new TableColumn<>("Sent");
        sent.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getDateCreated()));
        TableColumn<Message, LocalDateTime> readTime = new TableColumn<>("Read at");
        readTime.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getReadAt()));
        TableColumn<Message, Boolean> edited = new TableColumn<>("Edited");
        edited.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().isEdited()));
        messageTable.getColumns().addAll(messageId, messageReservation, messageSender, recipient, messageText, messageUnread, sent, readTime, edited);
        messageTable.setItems(messages);
        markReadButton.setDisable(true);
        messageTable.getSelectionModel().selectedItemProperty().addListener((o, previous, selected) -> {
            markReadButton.setDisable(selected == null || !selected.isUnreadFor(currentUser)
                    || !selected.getReservation().hasParticipant(currentUser));
            editMessageButton.setDisable(selected == null || (!(currentUser instanceof Administrator)
                    && !selected.getSender().sameUser(currentUser)));
        });
        messageTable.setRowFactory(table -> new TableRow<>() {
            @Override protected void updateItem(Message item, boolean empty) {
                super.updateItem(item, empty);
                setStyle(!empty && item != null && item.isUnreadFor(currentUser) ? "-fx-font-weight: bold;" : "");
            }
        });

        TableColumn<Incident, Integer> incidentId = new TableColumn<>("ID");
        incidentId.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getId()));
        TableColumn<Incident, String> incidentReservation = new TableColumn<>("Reservation");
        incidentReservation.setCellValueFactory(data -> new ReadOnlyStringWrapper(Integer.toString(data.getValue().getReservation().getId())));
        TableColumn<Incident, IncidentStatus> incidentStatus = new TableColumn<>("Status");
        incidentStatus.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getIncidentStatus()));
        TableColumn<Incident, String> incidentText = new TableColumn<>("Description");
        incidentText.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getIncidentMessage()));
        incidentTable.getColumns().addAll(incidentId, incidentReservation, incidentStatus, incidentText);
        incidentTable.setItems(incidents);

        TableColumn<Review, Integer> reviewId = new TableColumn<>("ID");
        reviewId.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getId()));
        TableColumn<Review, String> reviewReservation = new TableColumn<>("Reservation");
        reviewReservation.setCellValueFactory(data -> new ReadOnlyStringWrapper(Integer.toString(data.getValue().getReservation().getId())));
        TableColumn<Review, String> reviewSender = new TableColumn<>("Reviewer");
        reviewSender.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getSender().toString()));
        TableColumn<Review, Integer> reviewRating = new TableColumn<>("Rating");
        reviewRating.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getRating()));
        TableColumn<Review, String> reviewText = new TableColumn<>("Comment");
        reviewText.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getMessageBody()));
        reviewTable.getColumns().addAll(reviewId, reviewReservation, reviewSender, reviewRating, reviewText);
        reviewTable.setItems(reviews);

    }

    public void setCurrentUser(User user) {
        currentUser = user;
        if (user instanceof Client) {
            relatedTabs.getTabs().setAll(messageTab, reviewTab);
            relatedTabs.getSelectionModel().select(messageTab);
            editMessageButton.setDisable(true);
            deleteMessageButton.setDisable(true);
            editReviewButton.setDisable(true);
            deleteReviewButton.setDisable(true);
        } else if (user instanceof CompanyOwner) {
            relatedTabs.getTabs().setAll(messageTab);
            editMessageButton.setDisable(true);
            deleteMessageButton.setDisable(true);
        }
    }
    public javafx.scene.Parent detachAddressPane() {
        if (addressTab == null || !relatedTabs.getTabs().contains(addressTab)) return null;
        javafx.scene.Parent content = (javafx.scene.Parent) addressTab.getContent();
        addressTab.setContent(null);
        relatedTabs.getTabs().remove(addressTab);
        return content;
    }

    public void reload() {
        try {
            addresses.clear();
            incidents.clear();
            messages.clear();
            reviews.clear();
            if (currentUser instanceof Administrator) {
                addresses.setAll(hibernate.readAll(Address.class));
                incidents.setAll(hibernate.readAll(Incident.class));
                for (Message message : hibernate.readAll(Message.class)) {
                    if (message instanceof Review review) reviews.add(review);
                    else messages.add(message);
                }
            } else if (currentUser instanceof CompanyOwner || currentUser instanceof Client) {
                String scope = currentUser instanceof CompanyOwner
                        ? "m.reservation.service.company.id in (select o.company.id from CompanyOwner o where o.id = :id)"
                        : "m.reservation.client.id = :id";
                messages.setAll(hibernate.findByIdParameter(Message.class,
                        "from Message m where type(m) = Message and " + scope
                                + " and (m.recipient is null or m.recipient.id = :id or m.sender.id = :id) order by m.dateCreated, m.id",
                        currentUser.getId()));
                if (currentUser instanceof Client)
                    reviews.setAll(hibernate.findByIdParameter(Review.class, "from Review r where r.sender.id = :id", currentUser.getId()));
            }
        } catch (RuntimeException error) {
            error("Could not load related records", error);
        }
    }

    private boolean showForm(String title, String[] labels, Control[] fields, Control... required) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        for (int i = 0; i < fields.length; i++) {
            grid.add(new Label(labels[i]), 0, i);
            grid.add(fields[i], 1, i);
        }
        dialog.getDialogPane().setContent(grid);
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            for (Control field : required) {
                boolean empty = field instanceof TextInputControl input && (input.getText() == null || input.getText().isBlank())
                        || field instanceof ComboBox<?> choice && choice.getValue() == null;
                if (empty) {
                    warning("Fill in all required fields");
                    event.consume();
                    return;
                }
            }
        });
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void warning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Check data");
        alert.setHeaderText(message);
        alert.showAndWait();
    }

    private void error(String message, RuntimeException cause) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Database error");
        alert.setHeaderText(message);
        alert.setContentText(cause.getMessage());
        alert.showAndWait();
    }

    private boolean write(Runnable operation) {
        try {
            operation.run();
            return true;
        } catch (RuntimeException error) {
            error("The change was not saved", error);
            return false;
        } finally {
            reload();
        }
    }

    private int nextAddressId() {
        return hibernate.nextId("Address");
    }

    private int nextIncidentId() {
        return hibernate.nextId("Incident");
    }

    private int nextMessageId() {
        return hibernate.nextId("Message");
    }

    private boolean addressForm(Address current) {
        TextField street = new TextField(current == null ? "" : current.getCompany() == null ? current.getStreetAddressLine1() : current.getCompany().getAddress());
        TextField line2 = new TextField(current == null ? "" : current.getStreetAddressLine2());
        TextField city = new TextField(current == null ? "" : current.getCompany() == null ? current.getCity() : current.getCompany().getCity());
        TextField province = new TextField(current == null ? "" : current.getStateOrProvince());
        TextField postal = new TextField(current == null ? "" : current.getPostalCode());
        TextField country = new TextField(current == null ? "" : current.getCountry());
        ComboBox<Company> company = new ComboBox<>(FXCollections.observableArrayList(hibernate.readAll(Company.class)));
        company.setValue(current == null ? null : current.getCompany());
        company.setDisable(current != null && current.getCompany() != null);
        company.setOnAction(event -> {
            if (company.getValue() != null) {
                street.setText(company.getValue().getAddress());
                city.setText(company.getValue().getCity());
            }
        });
        if (!showForm(current == null ? "Add address" : "Edit address",
                new String[]{"Street", "Line 2", "City", "Province", "Postal code", "Country", "Company"},
                new Control[]{street, line2, city, province, postal, country, company},
                street, city, country, company)) return false;
        Address address = new Address(current == null ? nextAddressId() : current.getId(),
                street.getText().trim(), line2.getText(), city.getText().trim(), province.getText(), postal.getText(),
                country.getText().trim(), company.getValue());
        return write(() -> hibernate.saveAddress(address, current == null));
    }

    @FXML private void addAddress() { addressForm(null); }
    @FXML private void editAddress() {
        Address selected = addressTable.getSelectionModel().getSelectedItem();
        if (selected != null) addressForm(selected);
    }
    @FXML private void deleteAddress() {
        Address selected = addressTable.getSelectionModel().getSelectedItem();
        if (selected != null) write(() -> hibernate.delete(Address.class, selected.getId()));
    }

    private boolean isParticipant(Reservation reservation, User sender) {
        return reservation != null && reservation.hasParticipant(sender);
    }

    private void messageForm(Message current, boolean reviewMode) {
        ComboBox<Reservation> reservation = new ComboBox<>();
        reservation.setPrefWidth(520);
        ComboBox<User> sender = new ComboBox<>();
        if (currentUser instanceof Client || currentUser instanceof CompanyOwner) {
            for (Reservation available : hibernate.reservationsFor(currentUser)) {
                if (isParticipant(available, currentUser)
                        && (!reviewMode || available.getStatus() == ReservationStatus.COMPLETED)) {
                    reservation.getItems().add(available);
                }
            }
            sender.getItems().add(currentUser);
            if (reservation.getItems().isEmpty()) {
                warning(reviewMode ? "You have no completed reservations to review"
                        : "You have no reservations to message");
                return;
            }
        } else {
            reservation.getItems().setAll(hibernate.readAll(Reservation.class));
            sender.getItems().setAll(hibernate.readAll(User.class));
        }
        TextField title = new TextField(current == null ? "" : current.getMessageTitle());
        TextArea body = new TextArea(current == null ? "" : current.getMessageBody());
        CheckBox read = new CheckBox("Read");
        read.setSelected(current != null && current.getReadAt() != null);
        Spinner<Integer> rating = new Spinner<>(1, 5, current instanceof Review review ? review.getRating() : 5);
        Spinner<Integer> petBehavior = new Spinner<>(1, 5,
                current instanceof Review review && review.getPetBehaviorRating() != null ? review.getPetBehaviorRating() : 5);
        CheckBox activeReview = new CheckBox("Active in rating averages");
        activeReview.setSelected(!(current instanceof Review review) || review.isReviewActive());
        ComboBox<Object> target = new ComboBox<>();
        target.setPrefWidth(520);
        Runnable updateTargets = () -> {
            target.getItems().clear();
            Reservation selected = reservation.getValue();
            User reviewer = sender.getValue();
            if (selected == null || reviewer == null) return;
            if (reviewer instanceof Client) {
                target.getItems().add(selected.getEmployee());
                target.getItems().add(selected.getService().getCompany());
            } else if (reviewer instanceof Employee) {
                target.getItems().add(selected.getClient());
            }
            if (current instanceof Review review) {
                Object savedTarget = review.getTargetUser() != null ? review.getTargetUser() : review.getTargetCompany();
                Object matchingTarget = target.getItems().stream().filter(candidate ->
                        candidate instanceof User user && savedTarget instanceof User savedUser
                                && user.getId() == savedUser.getId()
                                || candidate instanceof Company company && savedTarget instanceof Company savedCompany
                                && company.getId() == savedCompany.getId()).findFirst().orElse(null);
                target.setValue(matchingTarget != null ? matchingTarget
                        : target.getItems().isEmpty() ? null : target.getItems().getFirst());
            } else if (!target.getItems().isEmpty()) target.setValue(target.getItems().getFirst());
            petBehavior.setDisable(!(reviewer instanceof Employee));
        };
        reservation.valueProperty().addListener((o, oldValue, newValue) -> updateTargets.run());
        sender.valueProperty().addListener((o, oldValue, newValue) -> updateTargets.run());
        reservation.setValue(current == null ? null : current.getReservation());
        sender.setValue(current == null ? null : current.getSender());
        if (currentUser instanceof Client || currentUser instanceof CompanyOwner) {
            sender.setValue(currentUser);
            sender.setDisable(true);
        }
        if (reviewMode && current != null) {
            reservation.setDisable(true);
            sender.setDisable(true);
        }
        if (reviewMode) updateTargets.run();
        ComboBox<User> recipient = new ComboBox<>();
        recipient.setPrefWidth(520);
        Runnable updateRecipients = () -> {
            recipient.getItems().clear();
            Reservation selected = reservation.getValue();
            if (selected == null) return;
            recipient.getItems().addAll(selected.getClient(), selected.getEmployee());
            recipient.getItems().addAll(hibernate.findByIdParameter(CompanyOwner.class,
                    "from CompanyOwner o where o.company.id = :id", selected.getService().getCompany().getId()));
            if (!(currentUser instanceof Administrator))
                recipient.getItems().removeIf(u -> u.getId() == currentUser.getId());
            if (current != null) recipient.setValue(current.getRecipient());
        };
        reservation.valueProperty().addListener((observed, old, selected) -> updateRecipients.run());
        updateRecipients.run();
        if (!reviewMode && current == null && currentUser instanceof Administrator) {
            sender.getItems().setAll(currentUser);
            sender.setValue(currentUser);
            sender.setDisable(true);
        }
        String[] labels;
        Control[] fields;
        if (reviewMode) {
            labels = new String[]{"Reservation", "Reviewer", "Target", "Title", "Text", "Rating", "Pet behavior", "Active"};
            fields = new Control[]{reservation, sender, target, title, body, rating, petBehavior, activeReview};
        } else if (currentUser instanceof Client || currentUser instanceof CompanyOwner) {
            labels = new String[]{"Reservation", "Sender", "Recipient", "Title", "Text"};
            fields = new Control[]{reservation, sender, recipient, title, body};
        } else {
            labels = new String[]{"Reservation", "Sender", "Recipient", "Title", "Text", "Read"};
            fields = new Control[]{reservation, sender, recipient, title, body, read};
        }
        if (!showForm(current == null ? (reviewMode ? "Add review" : "Add message")
                        : (reviewMode ? "Edit review" : "Edit message"),
                labels, fields, reservation, sender, title, body)) return;
        if (!reviewMode && (recipient.getValue() == null || recipient.getValue().getId() == sender.getValue().getId()
                || !isParticipant(reservation.getValue(), recipient.getValue()))) {
            warning("Choose another reservation participant as recipient");
            return;
        }
        if (currentUser instanceof Client client
                && (reservation.getValue().getClient() == null
                || reservation.getValue().getClient().getId() != client.getId()
                || sender.getValue() == null || sender.getValue().getId() != client.getId())) {
            warning("Choose your own reservation");
            return;
        }
        if (!isParticipant(reservation.getValue(), sender.getValue())
                && !(currentUser instanceof Administrator && !reviewMode
                && sender.getValue().getId() == currentUser.getId())) {
            warning("Sender must participate in the reservation");
            return;
        }
        if (reviewMode && reservation.getValue().getStatus() != ReservationStatus.COMPLETED) {
            warning("A review requires a completed reservation");
            return;
        }
        if (reviewMode && (!(sender.getValue() instanceof Client || sender.getValue() instanceof Employee)
                || !target.getItems().contains(target.getValue()))) {
            warning("Choose a participating client or employee and a valid review target");
            return;
        }
        if (reviewMode) {
            for (Review existing : reviews) {
                if (existing != current && existing.getReservation().getId() == reservation.getValue().getId()
                        && existing.getSender().getId() == sender.getValue().getId()) {
                    warning("This participant already reviewed the reservation");
                    return;
                }
            }
        }
        if (current == null) {
            Message value = reviewMode
                    ? new Review(nextMessageId(), title.getText(), body.getText(), reservation.getValue(), sender.getValue(), rating.getValue())
                    : new Message(nextMessageId(), title.getText(), body.getText(), reservation.getValue(), sender.getValue());
            if (value instanceof Review review) {
                if (target.getValue() instanceof Company company) review.setTargetCompany(company);
                else review.setTargetUser((User) target.getValue());
                if (sender.getValue() instanceof Employee) review.setPetBehaviorRating(petBehavior.getValue());
                review.setReviewActive(activeReview.isSelected());
            }
            if (!reviewMode) value.setRecipient(recipient.getValue());
            if (read.isSelected() && !reviewMode) value.markReadNow();
            write(() -> hibernate.create(value));
        } else {
            current.setReservation(reservation.getValue());
            current.setSender(sender.getValue());
            if (!reviewMode) current.setRecipient(recipient.getValue());
            current.setMessageTitle(title.getText());
            current.setMessageBody(body.getText());
            if (!reviewMode) {
                if (read.isSelected()) current.markReadNow();
                else current.setReadAt(null);
            }
            if (current instanceof Review review) {
                review.setRating(rating.getValue());
                review.setTargetCompany(target.getValue() instanceof Company company ? company : null);
                review.setTargetUser(target.getValue() instanceof User user ? user : null);
                review.setPetBehaviorRating(sender.getValue() instanceof Employee ? petBehavior.getValue() : null);
                review.setReviewActive(activeReview.isSelected());
                review.setReviewSlot(reservation.getValue().getId() + ":" + sender.getValue().getId());
            }
            write(() -> hibernate.update(current));
        }
    }

    @FXML private void markMessageRead() {
        Message selected = messageTable.getSelectionModel().getSelectedItem();
        if (selected != null && selected.isUnreadFor(currentUser))
            write(() -> hibernate.markMessageRead(selected.getId(), currentUser));
    }

    @FXML private void addMessage() {
        if (currentUser != null) messageForm(null, false);
    }
    @FXML private void editMessage() {
        Message selected = messageTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        if (currentUser instanceof Administrator) { messageForm(selected, false); return; }
        if (!selected.getSender().sameUser(currentUser) || !selected.getReservation().hasParticipant(currentUser)) return;
        TextField title = new TextField(selected.getMessageTitle());
        TextArea text = new TextArea(selected.getMessageBody());
        if (showForm("Edit my message", new String[]{"Title", "Text"}, new Control[]{title, text}, text))
            write(() -> hibernate.editOwnMessage(selected.getId(), currentUser, title.getText(), text.getText()));
    }
    @FXML private void deleteMessage() {
        if (!(currentUser instanceof Administrator)) return;
        Message selected = messageTable.getSelectionModel().getSelectedItem();
        if (selected != null) write(() -> hibernate.delete(Message.class, selected.getId()));
    }
    @FXML private void addReview() {
        if (currentUser != null) messageForm(null, true);
    }
    @FXML private void editReview() {
        if (currentUser instanceof Client) return;
        Review selected = reviewTable.getSelectionModel().getSelectedItem();
        if (selected != null) messageForm(selected, true);
    }
    @FXML private void deleteReview() {
        if (currentUser instanceof Client) return;
        Review selected = reviewTable.getSelectionModel().getSelectedItem();
        if (selected != null) write(() -> hibernate.delete(Review.class, selected.getId()));
    }

    private void incidentForm(Incident current) {
        ComboBox<Reservation> reservation = new ComboBox<>(FXCollections.observableArrayList(hibernate.readAll(Reservation.class)));
        reservation.setPrefWidth(520);
        ComboBox<Employee> reporter = new ComboBox<>();
        for (User user : hibernate.readAll(User.class)) {
            if (user instanceof Employee employee) reporter.getItems().add(employee);
        }
        ComboBox<IncidentStatus> status = new ComboBox<>(FXCollections.observableArrayList(IncidentStatus.values()));
        TextArea description = new TextArea(current == null ? "" : current.getIncidentMessage());
        reservation.setValue(current == null ? null : current.getReservation());
        reporter.setValue(current == null ? null : current.getReporter());
        status.setValue(current == null ? IncidentStatus.CREATED : current.getIncidentStatus());
        if (!showForm(current == null ? "Add incident" : "Edit incident",
                new String[]{"Reservation", "Reporter", "Status", "Description"},
                new Control[]{reservation, reporter, status, description},
                reservation, reporter, status, description)) return;
        if (reservation.getValue().getEmployee().getId() != reporter.getValue().getId()) {
            warning("Reporter must be the assigned employee");
            return;
        }
        if (current == null) {
            Incident value = new Incident(nextIncidentId(), description.getText(), reservation.getValue(), reporter.getValue());
            value.setIncidentStatus(status.getValue());
            write(() -> hibernate.create(value));
        } else {
            current.setReservation(reservation.getValue());
            current.setReporter(reporter.getValue());
            current.setIncidentStatus(status.getValue());
            current.setIncidentMessage(description.getText());
            write(() -> hibernate.update(current));
        }
    }

    @FXML private void addIncident() { incidentForm(null); }
    @FXML private void editIncident() {
        Incident selected = incidentTable.getSelectionModel().getSelectedItem();
        if (selected != null) incidentForm(selected);
    }
    @FXML private void deleteIncident() {
        Incident selected = incidentTable.getSelectionModel().getSelectedItem();
        if (selected != null) write(() -> hibernate.delete(Incident.class, selected.getId()));
    }

    private boolean matchesSearch(String text, Object... values) {
        for (Object value : values) {
            if (value != null && value.toString().toLowerCase().contains(text.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    @FXML private void filterAddresses() {
        try {
            String text = addressFilterField.getText().trim();
            reload();
            if (!text.isEmpty()) {
                ObservableList<Address> matches = FXCollections.observableArrayList();
                for (Address address : addresses) {
                    if (matchesSearch(text, address.getStreetAddressLine1(),
                            address.getStreetAddressLine2(), address.getCity(),
                            address.getStateOrProvince(), address.getPostalCode(),
                            address.getCountry(), address.getCompany() == null
                                    ? null : address.getCompany().getName())) {
                        matches.add(address);
                    }
                }
                addresses.setAll(matches);
            }
        } catch (RuntimeException error) {
            error("Could not search addresses", error);
        }
    }

    @FXML private void filterMessages() {
        try {
            String text = messageFilterField.getText().trim();
            reload();
            if (!text.isEmpty()) {
                ObservableList<Message> matches = FXCollections.observableArrayList();
                for (Message message : messages) {
                    if (matchesSearch(text, message.getMessageTitle(), message.getMessageBody(),
                            message.getSender(), message.getReservation() == null
                                    ? null : message.getReservation().getId())) {
                        matches.add(message);
                    }
                }
                messages.setAll(matches);
            }
        } catch (RuntimeException error) {
            error("Could not search messages", error);
        }
    }

    @FXML private void filterIncidents() {
        try {
            String text = incidentFilterField.getText().trim();
            reload();
            if (!text.isEmpty()) {
                ObservableList<Incident> matches = FXCollections.observableArrayList();
                for (Incident incident : incidents) {
                    if (matchesSearch(text, incident.getIncidentMessage(), incident.getIncidentStatus(),
                            incident.getReporter(), incident.getReservation() == null
                                    ? null : incident.getReservation().getId())) {
                        matches.add(incident);
                    }
                }
                incidents.setAll(matches);
            }
        } catch (RuntimeException error) {
            error("Could not search incidents", error);
        }
    }

    @FXML private void filterReviews() {
        try {
            String text = reviewFilterField.getText().trim();
            reload();
            if (!text.isEmpty()) {
                ObservableList<Review> matches = FXCollections.observableArrayList();
                for (Review review : reviews) {
                    if (matchesSearch(text, review.getMessageTitle(), review.getMessageBody(),
                            review.getRating(), review.getSender(), review.getReservation() == null
                                    ? null : review.getReservation().getId())) {
                        matches.add(review);
                    }
                }
                reviews.setAll(matches);
            }
        } catch (RuntimeException error) {
            error("Could not search reviews", error);
        }
    }
}
