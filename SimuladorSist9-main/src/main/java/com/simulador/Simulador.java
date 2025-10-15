package com.simulador;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.*;

public class Simulador {
    private int reloj = 0;
    private final List<CPU> unidades;
    private final List<List<Proceso>> canalesFinales;
    private final List<Proceso> cola = new ArrayList<>();
    private final List<Proceso> procesosFuturos;
    private final List<Proceso> procesosTerminados = new ArrayList<>();
    private final Scanner scanner = new Scanner(System.in);
    private final String algoritmo;
    private final int quantum;
    private final Map<Integer, List<RegistroGantt>> historialGantt = new HashMap<>();

    public Map<Integer, List<RegistroGantt>> getHistorialGantt() {
        return historialGantt;
    }

    public Simulador(int numUnidades, int numCanales, List<Proceso> procesosIniciales, String algoritmo, int quantum) {
        this.algoritmo = algoritmo;
        this.quantum = quantum;
        this.unidades = new ArrayList<>();
        for (int i = 0; i < numUnidades; i++) {
            this.unidades.add(new CPU());
        }

        this.canalesFinales = new ArrayList<>();
        for (int i = 0; i < numCanales; i++) {
            this.canalesFinales.add(new ArrayList<>());
        }

        this.procesosFuturos = new ArrayList<>();
        if (procesosIniciales != null) {
            for (Proceso p : procesosIniciales) {
                this.procesosFuturos.add(new Proceso(p));
            }
        }
    }

    public void iniciar() {
        System.out.println("---INICIANDO SIMULADOR");
        while (true) {
            imprimirEstado();
            mostrarMenu();
            String comando = scanner.nextLine().toLowerCase();
            if (comando.equals("q")) {
                System.out.println("Simulacion terminada");
                System.out.println(getReporteFinalComoTexto());
                break;
            }
            procesarComando(comando);

            if (procesosFuturos.isEmpty() && cola.isEmpty() && todasUnidadesLibres()) {
                System.out.println("\nTodos los procesos han sido ejecutados");
                System.out.println(getReporteFinalComoTexto());
                break;
            }
        }
    }

    private void procesarComando(String comando) {
        switch (comando) {
            case "s":
                avanzarUnCiclo();
                break;
            case "a":
                anadirProceso();
                break;
            case "p":
               // cambiarPrioridad();
                break;
            case "r":
                System.out.println(getReporteFinalComoTexto());
                break;
            default:
                System.out.println("Comando no reconocido");
        }
    }

    void avanzarUnCiclo() {
        // 1. Mover procesos que llegan del futuro a la cola de listos
        procesosFuturos.removeIf(p -> {
            if (p.tiempoLlegada <= reloj) {
                cola.add(p);
                return true;
            }
            return false;
        });

        // 2. Ordenar la cola de listos según el algoritmo (si es necesario)
        switch (algoritmo) {
            case "Prioridad Apropiativo":
                cola.sort(Comparator.comparingInt(Proceso::getPrioridad));
                break;
            case "SJF (No Apropiativo)":
                // Se ordena solo cuando una CPU está libre, no en cada ciclo.
                break;
            case "SRTF (Apropiativo)":
                cola.sort(Comparator.comparingInt(Proceso::getTiempoRestante));
                break;
            // Para FIFO y Round Robin, no se necesita un ordenamiento especial.
        }

        // 3. Lógica de Interrupción (Apropiativa)
        for (int i = 0; i < unidades.size(); i++) {
            CPU unidad = unidades.get(i);
            if (unidad.estaLibre() || cola.isEmpty()) continue;

            Proceso procesoEnCPU = unidad.getProcesoActual();
            Proceso mejorCandidato = cola.getFirst();
            boolean interrumpir = false;

            switch (algoritmo) {
                case "Prioridad Apropiativo":
                    if (mejorCandidato.getPrioridad() < procesoEnCPU.getPrioridad()) interrumpir = true;
                    break;
                case "SRTF (Apropiativo)":
                    if (mejorCandidato.getTiempoRestante() < procesoEnCPU.getTiempoRestante()) interrumpir = true;
                    break;
                case "Round Robin":
                    if (unidad.getTiempoEnQuantum() >= quantum) interrumpir = true;
                    break;
            }

            if (interrumpir) {
                // Registrar en Gantt
                historialGantt.computeIfAbsent(i, k -> new ArrayList<>());
                RegistroGantt registro = new RegistroGantt(procesoEnCPU.pid, procesoEnCPU.tiempoInicio, reloj);
                if (registro.tiempoFinal() > registro.tiempoInicio()) {
                    historialGantt.get(i).add(registro);
                }

                Proceso interrumpido = unidad.liberarProcesoParaPreemption();
                interrumpido.tiempoInicio = -1; // Resetear para la próxima ejecución

                if (algoritmo.equals("Round Robin")) {
                    cola.addLast(interrumpido); // En RR, el interrumpido va al final
                } else {
                    cola.add(interrumpido); // En los otros, vuelve a la cola para ser re-ordenado
                }
            }
        }

        // 4. Asignar procesos a CPUs libres
        if (algoritmo.equals("SJF (No Apropiativo)")) {
            cola.sort(Comparator.comparingInt(Proceso::getTiempoEjecucion));
        }

        for (int i = 0; i < unidades.size(); i++) {
            if (unidades.get(i).estaLibre() && !cola.isEmpty()) {
                Proceso siguiente = cola.removeFirst();
                siguiente.idUnidadEje = i;
                unidades.get(i).asignarProceso(siguiente);
            }
        }

        // 5. Ejecutar ciclo y manejar procesos terminados
        // ... (Esta parte del código no necesita cambios)
        int proximoCanal = procesosTerminados.size() % canalesFinales.size();
        for (CPU unidad : unidades) {
            Proceso terminado = unidad.ejecutarCiclo(reloj);
            if (terminado != null) {
                terminado.tiempoRetorno = (reloj + 1) - terminado.tiempoLlegada;
                terminado.tiempoEspera = terminado.tiempoRetorno - terminado.tiempoEjecucion;
                terminado.idCanalFinal = proximoCanal;
                canalesFinales.get(proximoCanal).add(terminado);
                procesosTerminados.add(terminado);
                proximoCanal = (proximoCanal + 1) % canalesFinales.size();

                historialGantt.computeIfAbsent(terminado.idUnidadEje, k -> new ArrayList<>());
                RegistroGantt registro = new RegistroGantt(terminado.pid, terminado.tiempoInicio, terminado.tiempoFinal);
                historialGantt.get(terminado.idUnidadEje).add(registro);
            }
        }

        reloj++;
    }

        private void anadirProceso() {
        try {
            System.out.println("PID: ");
            int pid = scanner.nextInt();
            System.out.println("Tiempo de llegada: ");
            int llegada = scanner.nextInt();
            System.out.println("Tiempo de ejecucion: ");
            int ejecucion = scanner.nextInt();
            System.out.println("Prioridad: ");
            int prioridad = scanner.nextInt();
            scanner.nextLine();
            procesosFuturos.add(new Proceso(pid, llegada, ejecucion, prioridad));
            System.out.println("Proceso " + pid + "añadido");
        } catch (InputMismatchException e) {
            System.out.println("Entrada invalida. Ingrese solo números");
            scanner.nextLine();
        }
    }

   /* public void cambiarPrioridad(){
        try {
            System.out.println("ID del proceso a modificar: ");
            int pidModificar = scanner.nextInt();
            System.out.println("Nueva prioridad: ");
            int nuevaPrioridad = scanner.nextInt();
            scanner.nextLine();

            Optional<com.simulador.Proceso> p = cola.stream().filter(proc -> proc.pid == pidModificar).findFirst().or(() -> procesosFuturos.stream().filter(proc -> proc.pid == pidModificar).findFirst());

            if (p.isPresent()) {
                p.get().prioridad = nuevaPrioridad;
                System.out.println("Prioridad del proceso " + pidModificar + "actualiza a " + nuevaPrioridad);

            } else {
                System.out.println("com.simulador.Proceso " + pidModificar + "no encontrado");
            }

        }catch (InputMismatchException e){
            System.out.println("Entrada no valida. Ingrese solo números");
            scanner.nextLine();
        }
    } */

    public boolean cambiarPrioridad(int pidModificar, int nuevaPrioridad) {
        Optional<Proceso> p = cola.stream().filter(proc -> proc.pid == pidModificar).findFirst()
                .or(() -> procesosFuturos.stream().filter(proc -> proc.pid == pidModificar).findFirst());

        if (p.isPresent()) {
            p.get().prioridad = nuevaPrioridad;
            System.out.println("Prioridad del proceso " + pidModificar + " actualizada a " + nuevaPrioridad);
            return true;
        } else {
            System.out.println("com.simulador.Proceso " + pidModificar + " no encontrado");
            return false;
        }
    }

    private void imprimirEstado() {
        System.out.println("---Tiempo: " + reloj + "---");
        for (int i = 0; i < unidades.size(); i++) {
            CPU u = unidades.get(i);
            System.out.println("Unidad " + i + ": " + (u.estaLibre() ? "Libre" : "Ejecutando P" + u.getProcesoActual().pid));
        }
        System.out.println("Cola de listos");
        if (cola.isEmpty()) {
            System.out.println("VACIA");

        } else {
            cola.forEach(p -> System.out.println("P" + p.pid + "(P: " + p.prioridad + ")"));
        }
    }

    private void mostrarMenu() {
        System.out.println("Opciones [s]ig.paso, [a]ñadir, [p]rioridad, [r]eporte, [q]uitar -> ");
    }

    private boolean todasUnidadesLibres() {
        return unidades.stream().allMatch(CPU::estaLibre);
    }

    public static List<Proceso> cargarProcesosDeArchivo(Scanner scanner) {
        System.out.println("\n--- DENTRO DE cargarProcesosDeArchivo ---");
        List<Proceso> procesos = new ArrayList<>();
        if (scanner == null) {
            System.out.println("ERROR: El objeto Scanner es nulo. No se puede leer el archivo.");
            return procesos;
        }

        int numeroDeLinea = 0;
        try (scanner) {
            while (scanner.hasNextLine()) {
                numeroDeLinea++;
                String linea = scanner.nextLine();
                System.out.println("\nLeyendo línea #" + numeroDeLinea + ": '" + linea + "'");

                if (linea.trim().isEmpty()) {
                    System.out.println(" -> La línea está vacía, se ignora.");
                    continue;
                }

                String[] datos = linea.trim().split("\\s+");
                System.out.println(" -> La línea se dividió en " + datos.length + " partes.");

                if (datos.length == 4) {
                    System.out.println(" -> Formato correcto (4 partes). Intentando convertir a números...");
                    try {
                        int pid = Integer.parseInt(datos[0]);
                        int llegada = Integer.parseInt(datos[1]);
                        int rafaga = Integer.parseInt(datos[2]);
                        int prioridad = Integer.parseInt(datos[3]);
                        procesos.add(new Proceso(pid, llegada, rafaga, prioridad));
                        System.out.println(" -> ¡ÉXITO! Proceso P" + pid + " creado y añadido a la lista.");
                    } catch (NumberFormatException e) {
                        System.out.println(" -> ¡ERROR DE CONVERSIÓN! No se pudo convertir una de las partes a número.");
                    }
                } else {
                    System.out.println(" -> ¡ERROR DE FORMATO! La línea no tiene 4 partes y será ignorada.");
                }
            }
        }
        System.out.println("\n--- FIN DE cargarProcesosDeArchivo ---");
        return procesos;
    }

    public Proceso getProcesoTerminadoPorId(int pid) {
        for (Proceso p : procesosTerminados) {
            if (p.pid == pid) {
                return p;
            }
        }
        return null;
    }

    public void anadirProcesoManual(int pid, int llegada, int rafaga, int prio) {
        this.procesosFuturos.add(new Proceso(pid, llegada, rafaga, prio));
    }

    public int getReloj() {
        return this.reloj;
    }

    public List<CPU> getUnidades() {
        return this.unidades;
    }

    public List<Proceso> getCola() {
        return this.cola;
    }

    public String getReporteFinalComoTexto() {
        StringBuilder reporte = new StringBuilder("---- REPORTE FINAL ----\n\n");

        reporte.append("1) EJECUTOR - Tareas por unidad:\n");
        for (int i = 0; i < unidades.size(); i++) {
            reporte.append(" UNIDAD ").append(i).append(": ");
            final int idUnidad = i;
            procesosTerminados.stream()
                    .filter(p -> p.idUnidadEje == idUnidad)
                    .sorted(Comparator.comparingInt(p -> p.tiempoFinal))
                    .forEach(p -> reporte.append("P").append(p.pid).append(" "));
            reporte.append("\n");
        }

        reporte.append("\n2) CANALES FINALES - Procesos completados:\n");
        for (int i = 0; i < canalesFinales.size(); i++) {
            reporte.append(" Canal ").append(i).append(": [ ");
            canalesFinales.get(i).forEach(p -> reporte.append("P").append(p.pid).append(" "));
            reporte.append("]\n");
        }

        reporte.append("\n3) TIEMPO DE ESPERA:\n");
        double esperaTotal = procesosTerminados.stream().mapToDouble(p -> p.tiempoEspera).sum();
        double esperaPromedio = procesosTerminados.isEmpty() ? 0 : esperaTotal / procesosTerminados.size();

        reporte.append(String.format("   - Total: %.0f unidades de tiempo\n", esperaTotal));
        reporte.append(String.format("   - Promedio: %.2f unidades de tiempo\n", esperaPromedio));
        reporte.append("\n============================================\n");

        return reporte.toString();
    }

    public boolean haTerminado() {
        return procesosFuturos.isEmpty() && cola.isEmpty() && todasUnidadesLibres();
    }
}
