

module com.example.simuladorsist {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.bootstrapfx.core;
    requires eu.hansolo.tilesfx;
    requires com.almasb.fxgl.all;
    requires java.desktop;
    requires annotations;

    opens com.example.simuladorsist to javafx.fxml;
    opens com.simulador to javafx.fxml;
    exports com.example.simuladorsist;
    exports com.simulador;
}