package com.demo.drools;

import com.demo.drools.model.Cliente;
import com.demo.drools.model.Cotizacion;
import com.demo.drools.model.SolicitudPoliza;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.kie.api.KieServices;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.kie.api.runtime.StatelessKieSession;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NIVEL 1 - BÁSICO
 * Demo en vivo: ciclo completo insert -> fireAllRules -> leer resultados.
 */
class Nivel1BasicoTest {

    private KieContainer kieContainer;
    private KieSession session;
    private List<String> log;

    @BeforeEach
    void setUp() {
        // 1. Punto de entrada a todo el API de KIE
        KieServices ks = KieServices.Factory.get();
        // 2. Contenedor que carga kmodule.xml + reglas del classpath
        kieContainer = ks.getKieClasspathContainer();
        // 3. Sesión STATEFUL definida en kmodule.xml
        session = kieContainer.newKieSession("ksession-basico");
        log = new ArrayList<>();
        session.setGlobal("log", log);
    }

    @AfterEach
    void tearDown() {
        session.dispose(); // SIEMPRE liberar la sesión stateful
    }

    @Test
    @DisplayName("R01: cada cliente genera exactamente una cotizacion")
    void clienteGeneraCotizacion() {
        session.insert(new Cliente("Ana", 30, 0, false));

        int disparadas = session.fireAllRules();

        assertEquals(1, disparadas);
        Cotizacion cot = obtenerCotizacion();
        assertEquals("Ana", cot.getNombreCliente());
        assertFalse(cot.isRechazada());
    }

    @Test
    @DisplayName("R02: menor de edad es rechazado")
    void menorDeEdadRechazado() {
        session.insert(new Cliente("Luis", 17, 0, false));

        session.fireAllRules();

        Cotizacion cot = obtenerCotizacion();
        assertTrue(cot.isRechazada());
        assertTrue(cot.getMotivos().get(0).contains("menor de edad"));
        // R01 y R02 dispararon (el insert de R01 re-evaluó la agenda)
        assertEquals(2, log.size());
    }

    @Test
    @DisplayName("R03: join entre Cliente y SolicitudPoliza")
    void motoConMuchosSiniestros() {
        session.insert(new Cliente("Pedro", 40, 3, false));
        session.insert(new SolicitudPoliza(SolicitudPoliza.MOTO,
                new BigDecimal("80000"), "BASICA"));

        session.fireAllRules();

        assertTrue(obtenerCotizacion().isRechazada());
    }

    @Test
    @DisplayName("R04: recargo por conductor joven con vehiculo caro")
    void recargoJovenVehiculoCaro() {
        session.insert(new Cliente("Sofia", 22, 0, false));
        session.insert(new SolicitudPoliza(SolicitudPoliza.AUTO,
                new BigDecimal("650000"), "AMPLIA"));

        session.fireAllRules();

        Cotizacion cot = obtenerCotizacion();
        assertFalse(cot.isRechazada());
        assertEquals(new BigDecimal("2500.0"), cot.getRecargos());
    }

    @Test
    @DisplayName("Stateless: un solo disparo, sin estado entre llamadas")
    void sesionStateless() {
        StatelessKieSession stateless =
                kieContainer.newStatelessKieSession("ksession-basico-stateless");
        List<String> logStateless = new ArrayList<>();
        stateless.setGlobal("log", logStateless);

        // execute = insert de todos los objetos + fireAllRules + dispose, en uno
        stateless.execute(List.of(
                new Cliente("Maria", 17, 0, false)
        ));

        assertEquals(2, logStateless.size()); // R01 + R02
    }

    private Cotizacion obtenerCotizacion() {
        return (Cotizacion) session.getObjects(o -> o instanceof Cotizacion)
                .iterator().next();
    }
}
