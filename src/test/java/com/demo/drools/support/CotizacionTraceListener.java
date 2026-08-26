package com.demo.drools.support;

import com.demo.drools.model.Cotizacion;
import org.kie.api.event.rule.AfterMatchFiredEvent;
import org.kie.api.event.rule.BeforeMatchFiredEvent;
import org.kie.api.event.rule.DefaultAgendaEventListener;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Listener de demo: por cada regla que dispara, registra qué cambió en las
 * Cotizacion que tocó. Como Cotizacion es mutable y modify() la muta in-place,
 * el "antes" se saca en beforeMatchFired (antes de que la regla corra) y se
 * compara contra el estado ya mutado en afterMatchFired.
 */
public class CotizacionTraceListener extends DefaultAgendaEventListener {

    private record Snapshot(BigDecimal primaBase, BigDecimal recargos, BigDecimal descuentos, boolean rechazada) {}

    private final Map<Cotizacion, Snapshot> antes = new IdentityHashMap<>();
    private final List<String> cambios = new ArrayList<>();

    @Override
    public void beforeMatchFired(BeforeMatchFiredEvent event) {
        for (Object obj : event.getMatch().getObjects()) {
            if (obj instanceof Cotizacion cot) {
                antes.put(cot, new Snapshot(cot.getPrimaBase(), cot.getRecargos(), cot.getDescuentos(), cot.isRechazada()));
            }
        }
    }

    @Override
    public void afterMatchFired(AfterMatchFiredEvent event) {
        String regla = event.getMatch().getRule().getName();
        for (Object obj : event.getMatch().getObjects()) {
            if (obj instanceof Cotizacion cot) {
                Snapshot s = antes.remove(cot);
                if (s == null) {
                    continue;
                }

                List<String> diffs = new ArrayList<>();
                if (!s.primaBase().equals(cot.getPrimaBase())) {
                    diffs.add("primaBase " + s.primaBase() + " -> " + cot.getPrimaBase());
                }
                if (!s.recargos().equals(cot.getRecargos())) {
                    diffs.add("recargos " + s.recargos() + " -> " + cot.getRecargos());
                }
                if (!s.descuentos().equals(cot.getDescuentos())) {
                    diffs.add("descuentos " + s.descuentos() + " -> " + cot.getDescuentos());
                }
                if (s.rechazada() != cot.isRechazada()) {
                    diffs.add("rechazada " + s.rechazada() + " -> " + cot.isRechazada());
                }

                if (!diffs.isEmpty()) {
                    cambios.add(regla + " -> Cotizacion[" + cot.getNombreCliente() + "]: " + String.join(", ", diffs));
                }
            }
        }
    }

    /** Una línea por cada regla que efectivamente modificó una Cotizacion, en orden de disparo. */
    public List<String> getCambios() {
        return cambios;
    }
}
