package com.demo.drools.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Fact de salida: resultado que las reglas van construyendo.
 * Las reglas lo insertan y/o modifican durante la evaluación.
 */
public class Cotizacion {

    private String nombreCliente;
    private BigDecimal primaBase = BigDecimal.ZERO;
    private BigDecimal recargos = BigDecimal.ZERO;
    private BigDecimal descuentos = BigDecimal.ZERO;
    private boolean rechazada = false;
    private final List<String> motivos = new ArrayList<>();

    public Cotizacion() {
    }

    public Cotizacion(String nombreCliente, double primaBase) {
        this.nombreCliente = nombreCliente;
        this.primaBase = BigDecimal.valueOf(primaBase);
    }

    public BigDecimal getPrimaFinal() {
        return primaBase.add(recargos).subtract(descuentos);
    }

    public void agregarRecargo(double monto, String motivo) {
        this.recargos = this.recargos.add(BigDecimal.valueOf(monto));
        this.motivos.add("RECARGO: " + motivo);
    }

    public void agregarDescuento(double monto, String motivo) {
        this.descuentos = this.descuentos.add(BigDecimal.valueOf(monto));
        this.motivos.add("DESCUENTO: " + motivo);
    }

    public void rechazar(String motivo) {
        this.rechazada = true;
        this.motivos.add("RECHAZO: " + motivo);
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }

    public BigDecimal getPrimaBase() {
        return primaBase;
    }

    public void setPrimaBase(BigDecimal primaBase) {
        this.primaBase = primaBase;
    }

    public BigDecimal getRecargos() {
        return recargos;
    }

    public BigDecimal getDescuentos() {
        return descuentos;
    }

    public boolean isRechazada() {
        return rechazada;
    }

    public List<String> getMotivos() {
        return motivos;
    }

    @Override
    public String toString() {
        return "Cotizacion{cliente='%s', base=%s, recargos=%s, descuentos=%s, final=%s, rechazada=%s, motivos=%s}"
                .formatted(nombreCliente, primaBase, recargos, descuentos, getPrimaFinal(), rechazada, motivos);
    }
}
