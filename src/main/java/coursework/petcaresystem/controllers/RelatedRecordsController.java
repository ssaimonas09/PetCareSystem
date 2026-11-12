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
    @FXML private TableView<Address> addressTable;
    @FXML private TableView<Message> messageTable;
    @FXML private TableView<Incident> incidentTable;
    @FXML private TableView<Review> reviewTable;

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
        addressStreet.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getStreetAddressLine1()));
        TableColumn<Address, String> addressCity = new TableColumn<>("City");
        addressCity.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getCity()));
        TableColumn<Address, String> addressCompany = new TableColumn<>("Company");
        addressCompany.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getCompany().getName()));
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
        messageUnread.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getReadAt() == null));
        messageTable.getColumns().addAll(messageId, messageReservation, messageSender, messageText, messageUnread);
        messageTable.setItems(messages);
        messageTable.setRowFactory(table -> new TableRow<>() {
            @Override protected void updateItem(Message item, boolean empty) {
                super.updateItem(item, empty);
                setStyle(!empty && item != null && item.getReadAt() == null ? "-fx-font-weight: bold;" : "");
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

        reload();
    }

    public void reload() {
        try {
            addresses.setAll(hibernate.readAll(Address.class));
            messages.clear();
            reviews.clear();
            for (Message message : hibernate.readAll(Message.class)) {
                if (message instanceof Review review) {
                    reviews.add(review);
                } else {
                    messages.add(message);
                }
            }
            incidents.setAll(hibernate.readAll(Incident.class));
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
                boolean empty = field instanceof TextInputControl input && input.getText().isBlank()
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

    private void write(Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            error("The change was not saved", error);
        } finally {
            reload();
        }
    }

    private int nextAddressId() {
        int next = 1;
        for (Address address : addresses) next = Math.max(next, address.getId() + 1);
        return next;
    }

    private int nextIncidentId() {
        int next = 1;
        for (Incident incident : incidents) next = Math.max(next, incident.getId() + 1);
        return next;
    }

    private int nextMessageId() {
        int next = 1;
        for (Message message : messages) next = Math.max(next, message.getId() + 1);
        for (Review review : reviews) next = Math.max(next, review.getId() + 1);
        return next;
    }

    private boolean addressForm(Address current) {
        TextField street = new TextField(current == null ? "" : current.getStreetAddressLine1());
        TextField line2 = new TextField(current == null ? "" : current.getStreetAddressLine2());
        TextField city = new TextField(current == null ? "" : current.getCity());
        TextField province = new TextField(current == null ? "" : current.getStateOrProvince());
        TextField postal = new TextField(current == null ? "" : current.getPostalCode());
        TextField country = new TextField(current == null ? "" : current.getCountry());
        ComboBox<Company> company = new ComboBox<>(FXCollections.observableArrayList(hibernate.readAll(Company.class)));
        company.setValue(current == null ? null : current.getCompany());
        if (!showForm(current == null ? "Add address" : "Edit address",
                new String[]{"Street", "Line 2", "City", "Province", "Postal code", "Country", "Company"},
                new Control[]{street, line2, city, province, postal, country, company},
                street, city, country, company)) return false;
        if (current == null) {
            Address address = new Address(nextAddressId(), street.getText(), line2.getText(), city.getText(),
                    province.getText(), postal.getText(), country.getText(), company.getValue());
            write(() -> hibernate.create(address));
        } else {
            current.setStreetAddressLine1(street.getText());
            current.setStreetAddressLine2(line2.getText());
            current.setCity(city.getText());
            current.setStateOrProvince(province.getText());
            current.setPostalCode(postal.getText());
            current.setCountry(country.getText());
            current.setCompany(company.getValue());
            write(() -> hibernate.update(current));
        }
        return true;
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
        if (reservation == null || sender == null) return false;
        if (reservation.getClient().getId() == sender.getId()
                || reservation.getEmployee().getId() == sender.getId()) return true;
        if (sender instanceof CompanyOwner owner && owner.getCompany() != null
                && reservation.getService().getCompany() != null) {
            return owner.getCompany().getId() == reservation.getService().getCompany().getId();
        }
        return false;
    }

    private void messageForm(Message current, boolean reviewMode) {
        ComboBox<Reservation> reservation = new ComboBox<>(FXCollections.observableArrayList(hibernate.readAll(Reservation.class)));
        ComboBox<User> sender = new ComboBox<>(FXCollections.observableArrayList(hibernate.readAll(User.class)));
        TextField title = new TextField(current == null ? "" : current.getMessageTitle());
        TextArea body = new TextArea(current == null ? "" : current.getMessageBody());
        CheckBox read = new CheckBox("Read");
        read.setSelected(current != null && current.getReadAt() != null);
        Spinner<Integer> rating = new Spinner<>(1, 5, current instanceof Review review ? review.getRating() : 5);
        reservation.setValue(current == null ? null : current.getReservation());
        sender.setValue(current == null ? null : current.getSender());
        String[] labels = reviewMode
                ? new String[]{"Reservation", "Reviewer", "Title", "Text", "Rating"}
                : new String[]{"Reservation", "Sender", "Title", "Text", "Read"};
        Control[] fields = reviewMode
                ? new Control[]{reservation, sender, title, body, rating}
                : new Control[]{reservation, sender, title, body, read};
        if (!showForm(current == null ? (reviewMode ? "Add review" : "Add message")
                        : (reviewMode ? "Edit review" : "Edit message"),
                labels, fields, reservation, sender, title, body)) return;
        if (!isParticipant(reservation.getValue(), sender.getValue())) {
            warning("Sender must participate in the reservation");
            return;
        }
        if (reviewMode && reservation.getValue().getStatus() != ReservationStatus.COMPLETED) {
            warning("A review requires a completed reservation");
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
            if (read.isSelected() && !reviewMode) value.setReadAt(LocalDateTime.now());
            write(() -> hibernate.create(value));
        } else {
            current.setReservation(reservation.getValue());
            current.setSender(sender.getValue());
            current.setMessageTitle(title.getText());
            current.setMessageBody(body.getText());
            if (!reviewMode) current.setReadAt(read.isSelected() ? LocalDateTime.now() : null);
            if (current instanceof Review review) review.setRating(rating.getValue());
            write(() -> hibernate.update(current));
        }
    }

    @FXML private void addMessage() { messageForm(null, false); }
    @FXML private void editMessage() {
        Message selected = messageTable.getSelectionModel().getSelectedItem();
        if (selected != null) messageForm(selected, false);
    }
    @FXML private void deleteMessage() {
        Message selected = messageTable.getSelectionModel().getSelectedItem();
        if (selected != null) write(() -> hibernate.delete(Message.class, selected.getId()));
    }
    @FXML private void addReview() { messageForm(null, true); }
    @FXML private void editReview() {
        Review selected = reviewTable.getSelectionModel().getSelectedItem();
        if (selected != null) messageForm(selected, true);
    }
    @FXML private void deleteReview() {
        Review selected = reviewTable.getSelectionModel().getSelectedItem();
        if (selected != null) write(() -> hibernate.delete(Review.class, selected.getId()));
    }

    private void incidentForm(Incident current) {
        ComboBox<Reservation> reservation = new ComboBox<>(FXCollections.observableArrayList(hibernate.readAll(Reservation.class)));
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
}
