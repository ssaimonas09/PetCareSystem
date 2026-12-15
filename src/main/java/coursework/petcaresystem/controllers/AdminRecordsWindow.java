package coursework.petcaresystem.controllers;

import coursework.petcaresystem.hibernate.GenericHibernate;
import coursework.petcaresystem.model.*;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/** Administrator CRUD for records shared with the Android REST backend. */
public final class AdminRecordsWindow {
    private final GenericHibernate db;
    private final Administrator admin;
    private final Stage stage = new Stage();
    private final ListView<CareLog> careLogs = new ListView<>();
    private final ListView<CarePhoto> photos = new ListView<>();
    private final ListView<PublicComment> comments = new ListView<>();

    public AdminRecordsWindow(GenericHibernate db, Administrator admin) {
        this.db = Objects.requireNonNull(db);
        this.admin = Objects.requireNonNull(admin);
        careLogs.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(CareLog item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : "#" + item.getId() + " • reservation #"
                        + item.getReservation().getId() + " • employee #" + item.getEmployee().getId()
                        + " • " + item.getStartedAt() + " → " + item.getEndedAt()
                        + " • fed: " + item.isFed() + " • " + snippet(item.getActions()));
            }
        });
        photos.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(CarePhoto item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : "#" + item.getId() + " • care #"
                        + item.getCareLog().getId() + " • " + item.getUrl());
            }
        });
        comments.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(PublicComment item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : "#" + item.getId() + " • " + item.getProfile() + " • author #" + item.getAuthor().getId()
                        + (item.getParent() == null ? "" : " • reply to #" + item.getParent().getId())
                        + (item.isDeleted() ? " • removed" : "") + " • " + snippet(item.getBody()));
            }
        });
        TabPane tabs = new TabPane(
                tab("Care records", careLogs, () -> careForm(null), () -> careForm(careLogs.getSelectionModel().getSelectedItem()),
                        () -> deleteCare(careLogs.getSelectionModel().getSelectedItem())),
                tab("Care photos", photos, () -> photoForm(null), () -> photoForm(photos.getSelectionModel().getSelectedItem()),
                        () -> deletePhoto(photos.getSelectionModel().getSelectedItem())),
                tab("Public comments", comments, () -> commentForm(null), () -> commentForm(comments.getSelectionModel().getSelectedItem()),
                        () -> deleteComment(comments.getSelectionModel().getSelectedItem())));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        stage.setTitle("Administrator • care and comments");
        stage.setScene(new Scene(tabs, 1000, 550));
        stage.initModality(Modality.APPLICATION_MODAL);
    }

    public void show() {
        refresh();
        stage.showAndWait();
    }

    private <T> Tab tab(String title, ListView<T> list, Runnable add, Runnable edit, Runnable delete) {
        Button addButton = new Button("Add"); addButton.setOnAction(event -> add.run());
        Button editButton = new Button("Edit"); editButton.setOnAction(event -> edit.run());
        Button deleteButton = new Button("Delete"); deleteButton.setOnAction(event -> delete.run());
        Button reloadButton = new Button("Refresh"); reloadButton.setOnAction(event -> run(this::refresh));
        HBox buttons = new HBox(8, addButton, editButton, deleteButton, reloadButton);
        VBox root = new VBox(8, list, buttons);
        root.setPadding(new Insets(12));
        VBox.setVgrow(list, javafx.scene.layout.Priority.ALWAYS);
        return new Tab(title, root);
    }

    private void refresh() {
        careLogs.getItems().setAll(db.readAll(CareLog.class));
        photos.getItems().setAll(db.readAll(CarePhoto.class));
        comments.getItems().setAll(db.readAll(PublicComment.class));
    }

    private void run(Runnable action) {
        try { action.run(); refresh(); }
        catch (RuntimeException error) { alert(Alert.AlertType.ERROR, error.getMessage()); }
    }

    private static void alert(Alert.AlertType type, String message) {
        new Alert(type, message == null ? "Operation failed." : message, ButtonType.OK).showAndWait();
    }

    private static boolean confirm(String message) {
        return new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL)
                .showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private static String snippet(String value) {
        if (value == null) return "";
        return value.length() > 90 ? value.substring(0, 90) + "…" : value;
    }

    private static boolean showForm(String title, String[] labels, Control[] controls) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        GridPane grid = new GridPane(); grid.setHgap(10); grid.setVgap(8); grid.setPadding(new Insets(12));
        for (int i = 0; i < labels.length; i++) {
            controls[i].setPrefWidth(540);
            grid.addRow(i, new Label(labels[i]), controls[i]);
        }
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        return dialog.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private static LocalDateTime optionalTime(String value) {
        if (value == null || value.isBlank()) return null;
        try { return LocalDateTime.parse(value.trim()); }
        catch (DateTimeParseException error) { throw new IllegalArgumentException("Use YYYY-MM-DDTHH:mm for date and time."); }
    }

    private void careForm(CareLog current) {
        ComboBox<Reservation> reservation = new ComboBox<>(FXCollections.observableArrayList(db.readAll(Reservation.class)));
        if (current != null) {
            reservation.getItems().stream().filter(r -> r.getId() == current.getReservation().getId())
                    .findFirst().ifPresent(reservation::setValue);
            reservation.setDisable(true);
        }
        TextField started = new TextField(current == null || current.getStartedAt() == null ? "" : current.getStartedAt().toString());
        TextField ended = new TextField(current == null || current.getEndedAt() == null ? "" : current.getEndedAt().toString());
        TextArea actions = new TextArea(current == null ? "" : current.getActions()); actions.setPrefRowCount(3);
        TextField distance = new TextField(current == null || current.getDistanceKm() == null ? "" : current.getDistanceKm().toString());
        CheckBox fed = new CheckBox(); fed.setSelected(current != null && current.isFed());
        if (!showForm(current == null ? "Add care record" : "Edit care record",
                new String[]{"Reservation", "Started (YYYY-MM-DDTHH:mm)", "Ended (YYYY-MM-DDTHH:mm)", "Actions", "Distance km", "Fed"},
                new Control[]{reservation, started, ended, actions, distance, fed})) return;
        run(() -> {
            Reservation selected = reservation.getValue();
            if (selected == null) throw new IllegalArgumentException("Choose a reservation.");
            LocalDateTime start = optionalTime(started.getText()), end = optionalTime(ended.getText());
            if (start != null && end != null && end.isBefore(start)) throw new IllegalArgumentException("End precedes start.");
            if (actions.getText().length() > 4000) throw new IllegalArgumentException("Actions exceed 4000 characters.");
            Double km = distance.getText().isBlank() ? null : Double.parseDouble(distance.getText().trim());
            if (km != null && (!Double.isFinite(km) || km < 0)) throw new IllegalArgumentException("Distance must be nonnegative.");
            if (current == null && db.readAll(CareLog.class).stream().anyMatch(log -> log.getReservation().getId() == selected.getId()))
                throw new IllegalArgumentException("This reservation already has a care record.");
            CareLog value = current == null ? new CareLog(db.nextId("CareLog"), selected, selected.getEmployee()) : current;
            value.setStartedAt(start); value.setEndedAt(end); value.setActions(actions.getText());
            value.setDistanceKm(km); value.setFed(fed.isSelected());
            if (current == null) db.create(value); else db.update(value);
        });
    }

    private void deleteCare(CareLog current) {
        if (current != null && confirm("Delete care record #" + current.getId() + " and its photo records?"))
            run(() -> db.delete(CareLog.class, current.getId()));
    }

    private void photoForm(CarePhoto current) {
        ComboBox<CareLog> care = new ComboBox<>(FXCollections.observableArrayList(db.readAll(CareLog.class)));
        care.setConverter(new StringConverter<>() {
            @Override public String toString(CareLog value) { return value == null ? "" : "#" + value.getId() + " • reservation #" + value.getReservation().getId(); }
            @Override public CareLog fromString(String value) { return null; }
        });
        if (current != null) {
            care.getItems().stream().filter(log -> log.getId() == current.getCareLog().getId()).findFirst().ifPresent(care::setValue);
            care.setDisable(true);
        }
        TextField url = new TextField(current == null ? "" : current.getUrl());
        if (!showForm(current == null ? "Add photo link" : "Edit photo link", new String[]{"Care record", "Photo URL (http/https)"},
                new Control[]{care, url})) return;
        run(() -> {
            if (care.getValue() == null) throw new IllegalArgumentException("Choose a care record.");
            String link = url.getText().trim();
            if (link.length() > 1000 || !(link.startsWith("https://") || link.startsWith("http://")
                    || current != null && link.equals(current.getUrl())))
                throw new IllegalArgumentException("Enter an HTTP(S) photo URL of at most 1000 characters.");
            if (current == null) db.create(new CarePhoto(db.nextId("CarePhoto"), care.getValue(), link));
            else { current.setUrl(link); db.update(current); }
        });
    }

    private void deletePhoto(CarePhoto current) {
        if (current != null && confirm("Delete photo record #" + current.getId() + "?"))
            run(() -> db.delete(CarePhoto.class, current.getId()));
    }

    private void commentForm(PublicComment current) {
        ComboBox<CommentProfile> company = new ComboBox<>();
        company.getItems().addAll(db.readAll(Company.class));
        company.getItems().addAll(db.readAll(Employee.class));
        ComboBox<PublicComment> parent = new ComboBox<>();
        parent.setConverter(new StringConverter<>() {
            @Override public String toString(PublicComment value) { return value == null ? "Root comment" : "#" + value.getId() + " • " + snippet(value.getBody()); }
            @Override public PublicComment fromString(String value) { return null; }
        });
        company.valueProperty().addListener((observable, old, selected) -> {
            parent.getItems().setAll(db.readAll(PublicComment.class).stream()
                    .filter(c -> c.belongsTo(selected) && (!c.isDeleted() || current != null)).toList());
            parent.getSelectionModel().clearSelection();
        });
        if (current != null) {
            company.getItems().stream().filter(current::belongsTo).findFirst().ifPresent(company::setValue);
            if (current.getParent() != null) parent.getItems().stream()
                    .filter(c -> c.getId() == current.getParent().getId()).findFirst().ifPresent(parent::setValue);
            company.setDisable(true); parent.setDisable(true);
        }
        TextArea body = new TextArea(current == null ? "" : current.getBody()); body.setPrefRowCount(4);
        CheckBox removed = new CheckBox(); removed.setSelected(current != null && current.isDeleted());
        if (!showForm(current == null ? "Add public comment" : "Edit public comment",
                new String[]{"Company or caregiver", "Reply to (optional)", "Text", "Removed"},
                new Control[]{company, parent, body, removed})) return;
        run(() -> {
            if (company.getValue() == null || body.getText().isBlank() || body.getText().length() > 4000)
                throw new IllegalArgumentException("Choose a profile and enter 1–4000 characters.");
            if (current == null) {
                PublicComment value = new PublicComment(db.nextId("PublicComment"), company.getValue(), admin,
                        parent.getValue(), body.getText().trim());
                value.setDeleted(removed.isSelected()); db.create(value);
            } else {
                current.setBody(body.getText().trim()); current.setDeleted(removed.isSelected()); db.update(current);
            }
        });
    }

    private void deleteComment(PublicComment current) {
        if (current != null && confirm("Remove public comment #" + current.getId() + "?"))
            run(() -> { current.setDeleted(true); db.update(current); });
    }
}
