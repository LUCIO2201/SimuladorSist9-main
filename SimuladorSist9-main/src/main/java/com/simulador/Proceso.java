package com.simulador;

public class Proceso {
    int pid;
    int tiempoLlegada;
    int tiempoEjecucion;
    int prioridad;
    int tiempoInicio = -1;
    int tiempoFinal = 0;
    int tiempoRetorno = 0;
    int tiempoEspera = 0;
    int idUnidadEje = -1;
    int idCanalFinal = -1;
    int tiempoRestante;

    public Proceso(int pid, int tiempoLlegada, int tiempoEjecucion, int prioridad) {
        this.pid = pid;
        this.tiempoLlegada = tiempoLlegada;
        this.tiempoEjecucion = tiempoEjecucion;
        this.prioridad = prioridad;
        this.tiempoRestante = tiempoEjecucion;
    }

    public Proceso(Proceso original) {
        this.pid = original.pid;
        this.tiempoLlegada = original.tiempoLlegada;
        this.tiempoEjecucion = original.tiempoEjecucion;
        this.prioridad = original.prioridad;
        this.tiempoRestante = original.tiempoRestante;
    }

    // --- GETTERS NECESARIOS PARA LA TABLA ---

    public int getPid() {
        return pid;
    }

    public int getTiempoRestante() {
        return tiempoRestante;
    }

    // (Este setter será usado por la CPU)
    void setTiempoRestante(int tiempoRestante) {
        this.tiempoRestante = tiempoRestante;
    }

    public int getTiempoLlegada() {
        return tiempoLlegada;
    }

    public int getTiempoEjecucion() {
        return tiempoEjecucion;
    }

    public int getPrioridad() {
        return prioridad;
    }

    public int getTiempoInicio() {
        return tiempoInicio;
    }

    public int getTiempoFinal() {
        return tiempoFinal;
    }
}