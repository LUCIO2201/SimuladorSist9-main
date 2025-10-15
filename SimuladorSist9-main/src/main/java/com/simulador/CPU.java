package com.simulador;

public class CPU {
    private Proceso procesoActual;
    private int tiempoRestanteEje;
    private int tiempoEnQuantum;

    public CPU(){
        this.procesoActual=null;
        this.tiempoRestanteEje=0;
        this.tiempoEnQuantum = 0;
    }

    public void asignarProceso(Proceso p){
        this.procesoActual=p;
        this.tiempoRestanteEje=p.tiempoEjecucion;
        this.tiempoEnQuantum = 0;
    }

    public Proceso liberarProcesoParaPreemption() {
        if (estaLibre()) return null;

        Proceso procesoInterrumpido = this.procesoActual;
        procesoInterrumpido.setTiempoRestante(this.tiempoRestanteEje); // Guarda el progreso
        this.procesoActual = null; // Libera la CPU
        return procesoInterrumpido;
    }

    public Proceso ejecutarCiclo(int relojActual) {
        if (estaLibre()) {
            return null;
        }
        if (procesoActual.tiempoInicio == -1) {
            procesoActual.tiempoInicio = relojActual;
        }
        this.tiempoRestanteEje--;
        this.tiempoEnQuantum++;

        if (this.tiempoRestanteEje <= 0) {
            procesoActual.tiempoFinal = relojActual + 1;
            procesoActual.setTiempoRestante(0); // Proceso terminado
            Proceso procesoTerminado = this.procesoActual;
            this.procesoActual = null;
            return procesoTerminado;
        }
        return null;
    }
    public boolean estaLibre() {
        return this.procesoActual == null;
    }
    public Proceso getProcesoActual(){
        return this.procesoActual;
    }

    public int getTiempoRestanteEje() {
        return this.tiempoRestanteEje;
    }
    public int getTiempoEnQuantum() {
        return tiempoEnQuantum;
    }
}
