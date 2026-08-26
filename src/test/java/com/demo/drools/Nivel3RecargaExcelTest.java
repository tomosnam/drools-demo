package com.demo.drools;

import com.demo.drools.model.Cliente;
import com.demo.drools.model.Cotizacion;
import com.demo.drools.model.SolicitudPoliza;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.kie.api.KieServices;
import org.kie.api.builder.KieBuilder;
import org.kie.api.builder.KieFileSystem;
import org.kie.api.builder.Message;
import org.kie.api.io.ResourceType;
import org.kie.api.runtime.KieSession;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NIVEL 3 - AVANZADO (demo estrella)
 * El área de negocio edita el Excel y el motor recarga las reglas
 * EN CALIENTE, sin recompilar ni redesplegar la aplicación.
 */
class Nivel3RecargaExcelTest {
    @Test
    @DisplayName("Editar el Excel en runtime cambia la tarifa sin redeploy")
    void recargaEnCaliente() throws Exception {
        byte[] excelOriginal = getClass()
                .getResourceAsStream("/dtables/tarifas-polizas.drl.xlsx")
                .readAllBytes();

        // 1) Con el Excel original: T01 (auto joven basica) => 9500
        assertEquals(0, new BigDecimal("9500")
                .compareTo(cotizarConExcel(excelOriginal)));

        // 2) "Negocio" cambia la tarifa T01 a 9999 (celda I11: la prima base quedo en la columna I
        // tras insertar la columna de seguridad de edad junto a la columna original de edad)
        byte[] excelEditado = editarCelda(excelOriginal, 10, 8, 9999);

        // 3) Reconstruimos el KieBase con los nuevos bytes: nueva tarifa
        assertEquals(0, new BigDecimal("9999")
                .compareTo(cotizarConExcel(excelEditado)));
    }

    /** Compila un KieBase SOLO a partir de los bytes del Excel y cotiza. */
    private BigDecimal cotizarConExcel(byte[] excel) {
        KieServices ks = KieServices.Factory.get();
        KieFileSystem kfs = ks.newKieFileSystem();
        kfs.write("src/main/resources/dtables/tarifas.drl.xlsx",
                ks.getResources()
                        .newByteArrayResource(excel)
                        .setResourceType(ResourceType.DTABLE));

        KieBuilder builder = ks.newKieBuilder(kfs).buildAll();
        assertFalse(builder.getResults().hasMessages(Message.Level.ERROR),
                "Errores compilando el Excel: " + builder.getResults());

        KieSession session = ks.newKieContainer(
                ks.getRepository().getDefaultReleaseId()).newKieSession();
        try {
            session.insert(new Cliente("Ana", 22, 0, false));
            session.insert(new SolicitudPoliza(SolicitudPoliza.AUTO,
                    new BigDecimal("250000"), "BASICA"));
            Cotizacion cot = new Cotizacion("Ana", 0.0);
            session.insert(cot);

            session.getAgenda().getAgendaGroup("tarificacion").setFocus();
            session.fireAllRules();
            return cot.getPrimaBase();
        } finally {
            session.dispose();
        }
    }

    /** Simula la edición que haría negocio en Excel (Apache POI). */
    private byte[] editarCelda(byte[] original, int fila, int col, double valor)
            throws Exception {
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(original));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet hoja = wb.getSheet("Tarifas");
            hoja.getRow(fila).getCell(col).setCellValue(valor);
            wb.write(out);
            return out.toByteArray();
        }
    }
}
