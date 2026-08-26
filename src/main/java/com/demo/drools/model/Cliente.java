package com.demo.drools.model;

/**
 * Fact de entrada: datos del cliente que solicita una póliza.
 * Un "fact" es un POJO normal que se inserta en la Working Memory.
 */
public class Cliente {

    private String nombre;
    private int edad;
    private int siniestrosUltimos3Anios;
    private boolean clienteFrecuente;

    public Cliente() {
    }

    public Cliente(String nombre, int edad, int siniestrosUltimos3Anios, boolean clienteFrecuente) {
        this.nombre = nombre;
        this.edad = edad;
        this.siniestrosUltimos3Anios = siniestrosUltimos3Anios;
        this.clienteFrecuente = clienteFrecuente;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getEdad() {
        return edad;
    }

    public void setEdad(int edad) {
        this.edad = edad;
    }

    public int getSiniestrosUltimos3Anios() {
        return siniestrosUltimos3Anios;
    }

    public void setSiniestrosUltimos3Anios(int siniestrosUltimos3Anios) {
        this.siniestrosUltimos3Anios = siniestrosUltimos3Anios;
    }

    public boolean isClienteFrecuente() {
        return clienteFrecuente;
    }

    public void setClienteFrecuente(boolean clienteFrecuente) {
        this.clienteFrecuente = clienteFrecuente;
    }

    @Override
    public String toString() {
        return "Cliente{nombre='%s', edad=%d, siniestros=%d, frecuente=%s}"
                .formatted(nombre, edad, siniestrosUltimos3Anios, clienteFrecuente);
    }
}
