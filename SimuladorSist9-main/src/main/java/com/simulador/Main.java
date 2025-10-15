package com.simulador;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.Objects;

public class Main extends Application {

    @Override
   public void start(Stage primaryStage) throws IOException {

        Parent root = FXMLLoader.load(Objects.requireNonNull(getClass().getResource("/com/example/simuladorsist/com/SimuladorView.fxml")));
        primaryStage.setTitle("com.simulador.Simulador de Planificación de Procesos (JavaFX)");
        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    }

    // EN LA CLASE Main.java

  //  @Override
   /* public void start(Stage primaryStage) throws IOException {
        // --- LÍNEAS DE DIAGNÓSTICO A AÑADIR ---
        String cssPath = "/com/example/simuladorsist/com/estilo.css";
        URL cssUrl = getClass().getResource(cssPath);
        if (cssUrl == null) {
            System.out.println("ERROR CRÍTICO: No se pudo encontrar el archivo CSS en la ruta: " + cssPath);
        } else {
            System.out.println("ÉXITO: Archivo CSS encontrado en: " + cssUrl);
        }
        // --- FIN DE LÍNEAS DE DIAGNÓSTICO ---

        // La siguiente línea ya la tienes, asegúrate de que la ruta sea la correcta.
        Parent root = FXMLLoader.load(Objects.requireNonNull(getClass().getResource("/com/example/simuladorsist/com/SimuladorView.fxml")));

        primaryStage.setTitle("Simulador de Planificación de Procesos (JavaFX)");
        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    } */

    public static void main(String[] args) {
        launch(args);
    }
}
