package com.simulador;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class SimuladorCont {

    // --- Variables de la Interfaz (@FXML) ---
    @FXML private Label etiquetaTiempo;
    @FXML private TextArea areaReporte;
    @FXML private TextField pidField, llegadaField, rafagaField, prioField;
    @FXML private TextField pidPrioField, nuevaPrioField;
    @FXML private Spinner<Integer> spinnerCPUs;
    @FXML private ComboBox<String> comboPrioridad;
    @FXML private ComboBox<String> comboEjecucion;
    @FXML private ComboBox<String> comboOrdenPID;
    @FXML private GridPane gridGantt;
    @FXML private VBox vboxEstadoUnidades;
    @FXML private TableView<Proceso> tablaColaListos;
    @FXML private TableColumn<Proceso, Integer> columnaPID;
    @FXML private TableColumn<Proceso, Integer> columnaLlegada;
    @FXML private TableColumn<Proceso, Integer> columnaEjecucion;
    @FXML private TableColumn<Proceso, Integer> columnaPrioridad;
    @FXML private ComboBox<String> comboModo;
    @FXML private ComboBox<String> comboAlgoritmo;
    @FXML private Spinner<Integer> spinnerQuantum;
    @FXML private Label labelQuantum;


    private Simulador simulador;
    private final List<Label> etiquetasCpuStatus = new ArrayList<>();
    private final List<ProgressBar> barrasDeProgreso = new ArrayList<>();
    private final Timeline timeline = new Timeline();
    private final Map<Integer, String> coloresProcesos = new HashMap<>();

    @FXML
    public void initialize() {
        comboPrioridad.getItems().addAll("Todos", "Alta", "Baja");
        comboEjecucion.getItems().addAll("Todos", "Ligera", "Pesada");
        comboOrdenPID.getItems().addAll("Ascendente", "Descendente");
        comboModo.getItems().addAll("Monoproceso", "Multiproceso");
        comboModo.setValue("Multiproceso");
        comboModo.getSelectionModel().selectedItemProperty().addListener((options, oldValue, newValue) -> {
            if ("Monoproceso".equals(newValue)) {
                spinnerCPUs.getValueFactory().setValue(1);
                spinnerCPUs.setDisable(true);
            } else {
                spinnerCPUs.setDisable(false);
            }
        });

        comboPrioridad.setValue("Todos");
        comboEjecucion.setValue("Todos");
        comboOrdenPID.setValue("Ascendente");
        comboAlgoritmo.getItems().addAll(
                "Prioridad Apropiativo",
                "Round Robin",
                "SJF (No Apropiativo)",
                "SRTF (Apropiativo)",
                "FIFO (No Apropiativo)"
        );
        comboAlgoritmo.setValue("Prioridad Apropiativo");

        comboAlgoritmo.getSelectionModel().selectedItemProperty().addListener((options, oldValue, newValue) -> {
            boolean isRoundRobin = "Round Robin".equals(newValue);
            spinnerQuantum.setVisible(isRoundRobin);
            labelQuantum.setVisible(isRoundRobin);
        });

        spinnerQuantum.setVisible(false);
        labelQuantum.setVisible(false);

        columnaPID.setCellValueFactory(new PropertyValueFactory<>("pid"));
        columnaLlegada.setCellValueFactory(new PropertyValueFactory<>("tiempoLlegada"));
        columnaEjecucion.setCellValueFactory(new PropertyValueFactory<>("tiempoEjecucion"));
        columnaPrioridad.setCellValueFactory(new PropertyValueFactory<>("prioridad"));


        timeline.getKeyFrames().add(new KeyFrame(Duration.millis(500), e -> avanzarYActualizar()));
        timeline.setCycleCount(Animation.INDEFINITE);

        columnaPrioridad.setCellFactory(_ -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);

                if (item == null || empty) {
                    setText(null);
                    setStyle(""); // Sin estilo si la celda está vacía
                } else {
                    setText(item.toString()); // Mostrar el número de prioridad
                    if (item <= 2) { // Si la prioridad es 1 o 2
                        this.setTextFill(Color.CRIMSON); // Poner texto en rojo
                        this.setStyle("-fx-font-weight: bold;"); // Poner en negrita
                    } else {
                        this.setTextFill(Color.LIGHTGRAY); // Color por defecto para las demás
                        this.setStyle("");
                    }
                }
            }
        });
        reiniciarSimulacion();
    }

    private void reiniciarSimulacion() {
        timeline.stop();

        etiquetasCpuStatus.clear();
        barrasDeProgreso.clear();
        vboxEstadoUnidades.getChildren().clear();
        coloresProcesos.clear();
        int numUnidades = spinnerCPUs.getValue();
        int numCanales = 2;

        for (int i = 0; i < numUnidades; i++) {
            Label statusLabel = new Label("Unidad " + i + ": Libre");
            ProgressBar progressBar = new ProgressBar(0);
            progressBar.setMaxWidth(Double.MAX_VALUE);
            this.etiquetasCpuStatus.add(statusLabel);
            this.barrasDeProgreso.add(progressBar);
            vboxEstadoUnidades.getChildren().addAll(statusLabel, progressBar);
        }

        String rutaDelRecurso = "/com/example/simuladorsist/com/procesos.txt";
        InputStream inputStream = Simulador.class.getResourceAsStream(rutaDelRecurso);
        Scanner scanner = (inputStream != null) ? new Scanner(inputStream) : null;
        List<Proceso> procesosIniciales = Simulador.cargarProcesosDeArchivo(scanner);

        String algoritmoSeleccionado = comboAlgoritmo.getValue();
        int quantum = spinnerQuantum.getValue();
        simulador = new Simulador(numUnidades, numCanales, procesosIniciales, algoritmoSeleccionado, quantum);
        simulador.avanzarUnCiclo();
        areaReporte.setText("Bienvenido al Simulador Planificador!\nSimulación Reiniciada.\n");
        actualizarVista();
    }

    private void avanzarYActualizar() {
        simulador.avanzarUnCiclo();
        actualizarVista();
        if (simulador.haTerminado()) {
            timeline.stop();
        }
    }

    @FXML
    private void actualizarVista() {
        etiquetaTiempo.setText("Tiempo: " + simulador.getReloj());

        List<CPU> unidades = simulador.getUnidades();
        for (int i = 0; i < unidades.size(); i++) {
            CPU u = unidades.get(i);
            Label statusLabel = etiquetasCpuStatus.get(i);
            ProgressBar progressBar = barrasDeProgreso.get(i);

            if (u.estaLibre()) {
                statusLabel.setText("Unidad " + i + ": Libre");
                progressBar.setProgress(0);
            } else {
                Proceso p = u.getProcesoActual();
                statusLabel.setText("Unidad " + i + ": Ejecutando P" + p.pid + " (Prioridad: " + p.prioridad + ")");
                double progreso = (double) (p.tiempoEjecucion - u.getTiempoRestanteEje()) / p.tiempoEjecucion;
                progressBar.setProgress(progreso);
            }
        }

        List<Proceso> colaFinal = getProcesos();
        tablaColaListos.setItems(FXCollections.observableArrayList(colaFinal));
        tablaColaListos.refresh();
        dibujarGanttChart();
    }

    private List<Proceso> getProcesos() {
        String filtroPrio = comboPrioridad.getValue();
        String filtroEje = comboEjecucion.getValue();
        String ordenPID = comboOrdenPID.getValue();
        Stream<Proceso> streamProcesos = simulador.getCola().stream();

        if (filtroPrio != null && !filtroPrio.equals("Todos")) {
            streamProcesos = streamProcesos.filter(p -> filtroPrio.equals("Alta") == (p.prioridad <= 3));
        }

        if (filtroEje != null && !filtroEje.equals("Todos")) {
            streamProcesos = streamProcesos.filter(p -> filtroEje.equals("Ligera") == (p.tiempoEjecucion <= 5));
        }

        if (ordenPID != null && ordenPID.equals("Descendente")) {
            streamProcesos = streamProcesos.sorted(Comparator.comparingInt(Proceso::getPid).reversed());
        } else {
            streamProcesos = streamProcesos.sorted(Comparator.comparingInt(Proceso::getPid));
        }
        return streamProcesos.collect(Collectors.toList());
    }

    private void dibujarGanttChart() {
        gridGantt.getChildren().clear();
        gridGantt.getColumnConstraints().clear();
        gridGantt.getRowConstraints().clear();

        Map<Integer, List<RegistroGantt>> historial = simulador.getHistorialGantt();
        if (historial.isEmpty() && simulador.getReloj() <= 1) return;
        for (int i = 0; i < simulador.getUnidades().size(); i++) {
            Label cpuLabel = new Label("CPU " + i);
            cpuLabel.setPadding(new Insets(5));
            gridGantt.add(cpuLabel, 0, i + 1);
        }

        // Dibujar bloques de procesos
        for (Map.Entry<Integer, List<RegistroGantt>> entry : historial.entrySet()) {
            int cpuId = entry.getKey();
            for (RegistroGantt registro : entry.getValue()) {
                coloresProcesos.putIfAbsent(registro.pid(), getColorForPid(registro.pid()));

                Label bloqueProceso = new Label("P" + registro.pid());
                bloqueProceso.setAlignment(Pos.CENTER);
                bloqueProceso.setMaxWidth(Double.MAX_VALUE);
                bloqueProceso.setStyle("-fx-background-color: " + coloresProcesos.get(registro.pid()) + "; -fx-border-color: #777777;");
                bloqueProceso.getStyleClass().add("gantt-block-label");

                int columnaInicio = registro.tiempoInicio() + 1;
                int duracion = registro.tiempoFinal() - registro.tiempoInicio();
                if (duracion > 0) {
                    gridGantt.add(bloqueProceso, columnaInicio, cpuId + 1, duracion, 1);
                }

                Proceso procesoOriginal = simulador.getProcesoTerminadoPorId(registro.pid());
                if (procesoOriginal != null) {
                    Tooltip.install(bloqueProceso, new Tooltip(
                            "PID: " + procesoOriginal.pid + "\n" +
                                    "Llegada: " + procesoOriginal.tiempoLlegada + "\n" +
                                    "Ejecución: " + procesoOriginal.tiempoEjecucion + "\n" +
                                    "Prioridad: " + procesoOriginal.prioridad
                    ));
                }
            }
        }

        for (int i = 0; i < simulador.getReloj() + 5; i++) {
            Label tiempoLabel = new Label(String.valueOf(i));
            tiempoLabel.setPadding(new Insets(2));
            gridGantt.add(tiempoLabel, i + 1, 0);
        }
    }

    private String getColorForPid(int pid) {
        Random seed = new Random(pid * 1000L);
        int red = seed.nextInt(106) + 150;
        int green = seed.nextInt(106) + 150;
        int blue = seed.nextInt(106) + 150;
        return String.format("#%02x%02x%02x", red, green, blue);
    }

    @FXML
    private void handlePaso() {
        avanzarYActualizar();
        areaReporte.appendText("Avanzado al tiempo: " + simulador.getReloj() + "\n");
    }

    @FXML
    private void handleReporte() {
        areaReporte.setText(simulador.getReporteFinalComoTexto());
    }

    @FXML
    private void handleAnadir() {
        try {
            int pid = Integer.parseInt(pidField.getText());
            int llegada = Integer.parseInt(llegadaField.getText());
            int rafaga = Integer.parseInt(rafagaField.getText());
            int prio = Integer.parseInt(prioField.getText());
            simulador.anadirProcesoManual(pid, llegada, rafaga, prio);
            areaReporte.appendText("Proceso " + pid + " añadido.\n");

            pidField.clear();
            llegadaField.clear();
            rafagaField.clear();
            prioField.clear();
        } catch (NumberFormatException e) {
            areaReporte.appendText("ERROR: Entrada inválida para añadir proceso.\n");
        }
    }

    @FXML
    private void handlePrioridad() {
        try {
            int pid = Integer.parseInt(pidPrioField.getText());
            int prio = Integer.parseInt(nuevaPrioField.getText());
            if (simulador.cambiarPrioridad(pid, prio)) {
                areaReporte.appendText("Prioridad de P" + pid + " cambiada a " + prio + ".\n");
                pidPrioField.clear();
                nuevaPrioField.clear();
                actualizarVista();
            } else {
                areaReporte.appendText("P" + pid + " no encontrado para cambiar prioridad.\n");
            }
        } catch (NumberFormatException e) {
            areaReporte.appendText("ERROR: Entrada inválida para cambiar prioridad.\n");
        }
    }

    @FXML
    private void handleEjecutar() {
        timeline.play();
    }

    @FXML
    private void handlePausa() {
        timeline.pause();
    }

    @FXML
    private void handleReiniciar() {
        reiniciarSimulacion();
    }
}