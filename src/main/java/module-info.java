module coursework.petcaresystem {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires org.kordamp.bootstrapfx.core;
    requires eu.hansolo.tilesfx;

    opens coursework.petcaresystem to javafx.fxml;
    exports coursework.petcaresystem;
    opens coursework.petcaresystem.controllers to javafx.fxml;
}