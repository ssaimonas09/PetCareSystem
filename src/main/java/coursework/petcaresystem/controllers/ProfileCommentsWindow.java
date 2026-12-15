package coursework.petcaresystem.controllers;

import coursework.petcaresystem.hibernate.GenericHibernate;
import coursework.petcaresystem.model.*;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

final class ProfileCommentsWindow {
    private final GenericHibernate db;
    private final CompanyOwner owner;
    private final ComboBox<CommentProfile> profiles = new ComboBox<>();
    private final ListView<PublicComment> comments = new ListView<>();
    private final Button reply = new Button("Reply");
    private final Button edit = new Button("Edit my comment");

    ProfileCommentsWindow(GenericHibernate db, CompanyOwner owner) {
        this.db = db;
        this.owner = owner;
    }

    void show() {
        profiles.getItems().add(owner.getCompany());
        profiles.getItems().addAll(db.findByIdParameter(Employee.class,
                "from Employee e where e.company.id = :id order by e.lastName, e.firstName", owner.getCompany().getId()));
        profiles.setOnAction(event -> reload());
        profiles.getSelectionModel().selectFirst();
        comments.setId("profileCommentList");
        comments.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(PublicComment item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                String parent = item.getParent() == null ? "" : " • reply to #" + item.getParent().getId();
                setText("#" + item.getId() + parent + " • " + item.getAuthor() + "\n"
                        + (item.isDeleted() ? "[removed]" : item.getBody()));
                setWrapText(true);
            }
        });
        comments.getSelectionModel().selectedItemProperty().addListener((o, before, selected) -> updateButtons());
        Button add = new Button("New comment");
        add.setOnAction(event -> compose(null, false));
        reply.setOnAction(event -> compose(comments.getSelectionModel().getSelectedItem(), false));
        edit.setOnAction(event -> compose(comments.getSelectionModel().getSelectedItem(), true));
        VBox content = new VBox(10, new Label("Company or caregiver profile"), profiles, comments, new HBox(8, add, reply, edit));
        content.setPadding(new Insets(14));
        VBox.setVgrow(comments, Priority.ALWAYS);
        Stage stage = new Stage();
        stage.setTitle("Profile comments");
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setScene(new Scene(content, 640, 450));
        reload();
        stage.showAndWait();
    }

    private void updateButtons() {
        PublicComment selected = comments.getSelectionModel().getSelectedItem();
        reply.setDisable(selected == null || selected.isDeleted());
        edit.setDisable(reply.isDisabled() || selected.getAuthor().getId() != owner.getId());
    }

    private void reload() {
        CommentProfile profile = profiles.getValue();
        String field = profile instanceof Company ? "company" : "provider";
        comments.getItems().setAll(db.findByIdParameter(PublicComment.class,
                "from PublicComment c where c." + field + ".id = :id order by c.createdAt, c.id", profile.profileId()));
        updateButtons();
    }

    private void compose(PublicComment selected, boolean editing) {
        TextInputDialog dialog = new TextInputDialog(editing ? selected.getBody() : "");
        dialog.initOwner(comments.getScene().getWindow());
        dialog.setTitle(editing ? "Edit my comment" : selected == null ? "New comment" : "Reply");
        dialog.setHeaderText(selected == null ? profiles.getValue().toString() : "#" + selected.getId() + " • " + selected.getBody());
        dialog.setContentText("Text");
        dialog.showAndWait().ifPresent(value -> {
            try {
                String body = value.trim();
                if (body.isEmpty() || body.length() > 4000) throw new IllegalArgumentException("Enter 1–4000 characters.");
                if (editing) {
                    db.editOwnComment(selected.getId(), owner, body);
                } else {
                    PublicComment parent = selected == null ? null : db.read(PublicComment.class, selected.getId());
                    db.create(new PublicComment(db.nextId("PublicComment"), profiles.getValue(), owner, parent, body));
                }
                reload();
            } catch (RuntimeException error) {
                new Alert(Alert.AlertType.ERROR, error.getMessage()).showAndWait();
            }
        });
    }
}
