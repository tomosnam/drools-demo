package com.demo.drools;

import com.demo.drools.model.Cliente;
import com.demo.drools.model.Cotizacion;
import com.demo.drools.model.SolicitudPoliza;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.kie.api.KieServices;
import org.kie.api.definition.type.FactType;
import org.kie.api.runtime.KieSession;
import org.kie.api.runtime.rule.QueryResults;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NIVEL 3 - AVANZADO
 * Simula un LOTE de cotizaciones ya tarificadas y muestra:
 * accumulate, inferencia encadenada (declare) y queries.
 */
class Nivel3AvanzadoTest {

    private KieSession session;
    private List<String> log;

    @BeforeEach
    void setUp() {
        session = KieServices.Factory.get()
                .getKieClasspathContainer()
                .newKieSession("ksession-avanzado");
        log = new ArrayList<>();
        session.setGlobal("log", log);

        // Lote de entrada (como si viniera de la fase de tarificación)
        session.insert(new Cliente("Ana", 30, 0, true));
        session.insert(new Cliente("Beto", 45, 2, false));   // 2 siniestros
        session.insert(new SolicitudPoliza(SolicitudPoliza.MOTO,
                new BigDecimal("90000"), "BASICA"));

        session.insert(new Cotizacion("Ana", 7000.0));
        session.insert(new Cotizacion("Beto", 5200.0));
        Cotizacion rechazada = new Cotizacion("Carmen", 0.0);
        rechazada.rechazar("Documentacion incompleta");
        session.insert(rechazada);
    }

    @AfterEach
    void tearDown() {
        session.dispose();
    }

    @Test
    @DisplayName("AV02+AV03: inferencia encadenada Alerta -> Recargo")
    void inferenciaEncadenada() {
        session.fireAllRules();

        Cotizacion beto = cotizacionDe("Beto");
        // Beto tiene 2 siniestros y hay una solicitud de MOTO en memoria
        // => AV02 inserta AlertaRiesgo => AV03 aplica recargo de 3000
        assertEquals(0, new BigDecimal("3000.0").compareTo(beto.getRecargos()));
        assertEquals(0, new BigDecimal("8200.0").compareTo(beto.getPrimaFinal()));
    }

    @Test
    @DisplayName("AV01: accumulate calcula el resumen del lote")
    void accumulateResumen() throws Exception {
        session.fireAllRules();

        // Leer un fact 'declare' desde Java via FactType
        FactType tipoResumen = session.getKieBase()
                .getFactType("rules.nivel3", "ResumenLote");
        Object resumen = session.getObjects(
                o -> o.getClass().getSimpleName().equals("ResumenLote"))
                .iterator().next();

        assertEquals(2, tipoResumen.get(resumen, "totalCotizaciones"));
        BigDecimal total = (BigDecimal) tipoResumen.get(resumen, "primaTotal");
        // Ana 7000 + Beto 8200 (con recargo de la alerta)
        assertEquals(0, new BigDecimal("15200.0").compareTo(total));
    }

    @Test
    @DisplayName("Queries: consultar Working Memory sin disparar reglas")
    void queries() {
        session.fireAllRules();

        QueryResults rechazadas = session.getQueryResults("cotizacionesRechazadas");
        assertEquals(1, rechazadas.size());

        QueryResults caras = session.getQueryResults(
                "cotizacionesMayoresA", new BigDecimal("7500"));
        assertEquals(1, caras.size()); // solo Beto (8200)
        Cotizacion cot = (Cotizacion) caras.iterator().next().get("$cot");
        assertEquals("Beto", cot.getNombreCliente());
    }

    private Cotizacion cotizacionDe(String nombre) {
        return session.getObjects(o -> o instanceof Cotizacion c
                        && nombre.equals(c.getNombreCliente()))
                .stream().map(Cotizacion.class::cast).findFirst().orElseThrow();
    }
}
