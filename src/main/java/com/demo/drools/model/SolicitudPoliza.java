package com.demo.drools.model;

import java.math.BigDecimal;

/**
 * Fact de entrada: solicitud de cotización de una póliza de auto.
 */
public class SolicitudPoliza {

    public static final String AUTO = "AUTO";
    public static final String MOTO = "MOTO";
    public static final String PICKUP = "PICKUP";

    private String tipoVehiculo;          // AUTO | MOTO | PICKUP
    private BigDecimal valorVehiculo;     // valor comercial en MXN
    private String cobertura;             // BASICA | AMPLIA

    public SolicitudPoliza() {
    }

    public SolicitudPoliza(String tipoVehiculo, BigDecimal valorVehiculo, String cobertura) {
        this.tipoVehiculo = tipoVehiculo;
        this.valorVehiculo = valorVehiculo;
        this.cobertura = cobertura;
    }

    public String getTipoVehiculo() {
        return tipoVehiculo;
    }

    public void setTipoVehiculo(String tipoVehiculo) {
        this.tipoVehiculo = tipoVehiculo;
    }

    public BigDecimal getValorVehiculo() {
        return valorVehiculo;
    }

    public void setValorVehiculo(BigDecimal valorVehiculo) {
        this.valorVehiculo = valorVehiculo;
    }

    public String getCobertura() {
        return cobertura;
    }

    public void setCobertura(String cobertura) {
        this.cobertura = cobertura;
    }

    @Override
    public String toString() {
        return "SolicitudPoliza{tipo='%s', valor=%s, cobertura='%s'}"
                .formatted(tipoVehiculo, valorVehiculo, cobertura);
    }
}
