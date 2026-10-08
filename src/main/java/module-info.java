module coursework.petcaresystem {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires org.kordamp.bootstrapfx.core;
    requires eu.hansolo.tilesfx;

    requires mysql.connector.j;
    requires java.sql;
    requires org.hibernate.orm.core;
    requires java.naming;
    requires jakarta.persistence;

    opens coursework.petcaresystem to javafx.fxml;
    exports coursework.petcaresystem;
    opens coursework.petcaresystem.controllers to javafx.fxml;
    opens coursework.petcaresystem.model
            to javafx.fxml, org.hibernate.orm.core;
}
