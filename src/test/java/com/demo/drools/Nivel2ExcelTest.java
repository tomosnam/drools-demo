package com.demo.drools;

import com.demo.drools.model.Cliente;
import com.demo.drools.model.Cotizacion;
import com.demo.drools.model.SolicitudPoliza;
import com.demo.drools.support.CotizacionTraceListener;
import org.drools.decisiontable.SpreadsheetCompiler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.kie.api.KieServices;
import org.kie.api.runtime.KieSession;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 *  * La prima base viene de la TABLA DE DECISIÓN EXCEL
 * (dtables/tarifas-polizas.xlsx). Las fases se orquestan con agenda-groups:
 * validacion -> tarificacion (Excel) -> ajustes.
 */
class Nivel2ExcelTest {

    private KieSession session;
    private List<String> log;

    @BeforeEach
    void setUp() {
        session = KieServices.Factory.get()
                .getKieClasspathContainer()
                .newKieSession("ksession-intermedio");
        log = new ArrayList<>();
        session.setGlobal("log", log);
    }

    @AfterEach
    void tearDown() {
        session.dispose();
    }

    /** Los agenda-groups funcionan como pila: el último setFocus corre primero. */
    private void ejecutarFases() {
        session.getAgenda().getAgendaGroup("ajustes").setFocus();
        session.getAgenda().getAgendaGroup("tarificacion").setFocus();
        session.getAgenda().getAgendaGroup("validacion").setFocus();
        session.fireAllRules();
    }

    @Test
    @DisplayName("Excel T03: auto adulto basica => prima base 7000")
    void tarifaDesdeExcel() {
        session.insert(new Cliente("Carlos", 35, 0, false));
        session.insert(new SolicitudPoliza(SolicitudPoliza.AUTO,
                new BigDecimal("300000"), "BASICA"));

        ejecutarFases();

        Cotizacion cot = obtenerCotizacion();
        assertEquals(0, new BigDecimal("7000").compareTo(cot.getPrimaBase()));
        assertEquals(0, new BigDecimal("7000").compareTo(cot.getPrimaFinal()));
    }

    @Test
    @DisplayName("Excel T10: celda de edad vacia aplica a cualquier edad (pickup)")
    void celdaVaciaAplicaSiempre() {
        session.insert(new Cliente("Elena", 63, 0, false));
        session.insert(new SolicitudPoliza(SolicitudPoliza.PICKUP,
                new BigDecimal("450000"), "BASICA"));

        ejecutarFases();

        assertEquals(0, new BigDecimal("10500")
                .compareTo(obtenerCotizacion().getPrimaBase()));
    }

    @Test
    @DisplayName("Fases completas: tarifa Excel + recargo + descuento del DRL")
    void tarifaConAjustes() {
        // Joven (18-25), auto amplia => T02: 12500
        // 2 siniestros => A01: +3000 | cliente frecuente => A02: -1000
        session.insert(new Cliente("Diego", 24, 2, true));
        session.insert(new SolicitudPoliza(SolicitudPoliza.AUTO,
                new BigDecimal("400000"), "AMPLIA"));

        ejecutarFases();

        Cotizacion cot = obtenerCotizacion();
        assertEquals(0, new BigDecimal("12500").compareTo(cot.getPrimaBase()));
        assertEquals(0, new BigDecimal("3000.0").compareTo(cot.getRecargos()));
        // A02 (-1000) + A03 (-500 por prima > 8000 en amplia)
        assertEquals(0, new BigDecimal("1500.0").compareTo(cot.getDescuentos()));
        assertEquals(0, new BigDecimal("14000.0").compareTo(cot.getPrimaFinal()));
    }

    @Test
    @DisplayName("Debug: trazar que regla modifico que campo de la Cotizacion")
    void verTrazaDeCambios() {
        CotizacionTraceListener trace = new CotizacionTraceListener();
        session.addEventListener(trace);

        session.insert(new Cliente("Diego", 24, 2, true));
        session.insert(new SolicitudPoliza(SolicitudPoliza.AUTO,
                new BigDecimal("400000"), "AMPLIA"));

        ejecutarFases();

        System.out.println("===== TRAZA DE CAMBIOS SOBRE LA COTIZACION =====");
        trace.getCambios().forEach(System.out::println);

        assertTrue(trace.getCambios().stream().anyMatch(c -> c.startsWith("T02 Auto joven amplia")));
        assertTrue(trace.getCambios().stream().anyMatch(c -> c.startsWith("A01 - Recargo por siniestralidad")));
        assertTrue(trace.getCambios().stream().anyMatch(c -> c.startsWith("A02 - Descuento cliente frecuente")));
        assertTrue(trace.getCambios().stream().anyMatch(c -> c.startsWith("A03 - Descuento cobertura amplia pagada de contado")));
    }

    @Test
    @DisplayName("Validacion corta el flujo: rechazado no recibe tarifa")
    void rechazadoNoSeTarifica() {
        session.insert(new Cliente("Karla", 17, 0, false));
        session.insert(new SolicitudPoliza(SolicitudPoliza.AUTO,
                new BigDecimal("200000"), "BASICA"));

        ejecutarFases();

        Cotizacion cot = obtenerCotizacion();
        assertTrue(cot.isRechazada());
        // La tabla exige rechazada == false, asi que la prima queda en 0
        assertEquals(0, BigDecimal.ZERO.compareTo(cot.getPrimaBase()));
    }

    @Test
    @DisplayName("Debug: ver el DRL que Drools genera a partir del Excel")
    void verDrlGeneradoDelExcel() {
        InputStream xls = getClass()
                .getResourceAsStream("/dtables/tarifas-polizas.drl.xlsx");
        String drl = new SpreadsheetCompiler().compile(xls, "Tarifas");

        System.out.println("===== DRL GENERADO DESDE EXCEL =====");
        System.out.println(drl);

        // Cada fila de datos se convirtio en una regla independiente
        assertTrue(drl.contains("rule \"T01 Auto joven basica\""));
        assertTrue(drl.contains("agenda-group \"tarificacion\""));
        assertTrue(drl.contains("edad >= 18, edad <= 25"));
    }

    private Cotizacion obtenerCotizacion() {
        return (Cotizacion) session.getObjects(o -> o instanceof Cotizacion)
                .iterator().next();
    }
}
