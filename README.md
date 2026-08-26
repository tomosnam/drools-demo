# drools-demo — Proyecto de apoyo para la presentación

Demo de Drools 8 con dominio de **cotización de pólizas de auto**, organizado en los
tres niveles de la charla. El foco del nivel intermedio/avanzado es el uso de
**tablas de decisión en Excel**.

## Requisitos

- JDK 17+
- Maven 3.8+

## Ejecutar

```bash
mvn clean test                       # todos los niveles
mvn test -Dtest=Nivel1BasicoTest     # solo nivel 1
mvn test -Dtest=Nivel2ExcelTest      # solo nivel 2 (Excel)
mvn test -Dtest=Nivel3AvanzadoTest   # solo nivel 3
mvn test -Dtest=Nivel3RecargaExcelTest  # demo de recarga en caliente
```

## Estructura

```
src/main/java/com/demo/drools/model/     -> Facts: Cliente, SolicitudPoliza, Cotizacion
src/main/resources/META-INF/kmodule.xml  -> Definición de KieBases y KieSessions
src/main/resources/rules/nivel1/         -> DRL básico (rule/when/then)
src/main/resources/rules/nivel2/         -> agenda-groups, salience, no-loop
src/main/resources/rules/nivel3/         -> accumulate, declare, queries
src/main/resources/dtables/              -> ⭐ tarifas-polizas.drl.xlsx (tabla de decisión)
src/test/java/com/demo/drools/           -> Un test por nivel (guion de las demos)
```

## Mapa charla → código

| Momento de la charla | Archivo a mostrar |
|---|---|
| Nivel 1: anatomía de una regla | `rules/nivel1/reglas-basicas.drl` |
| Nivel 1: primera sesión en Java | `Nivel1BasicoTest` |
| Nivel 2: fases con agenda-groups | `rules/nivel2/reglas-intermedias.drl` |
| Nivel 2: tabla de decisión Excel | `dtables/tarifas-polizas.drl.xlsx` + `Nivel2ExcelTest` |
| Nivel 2: DRL generado del Excel | `Nivel2ExcelTest#verDrlGeneradoDelExcel` |
| Nivel 3: accumulate / declare / query | `rules/nivel3/reglas-avanzadas.drl` + `Nivel3AvanzadoTest` |
| Nivel 3: recarga del Excel en caliente | `Nivel3RecargaExcelTest` |

## Notas sobre la tabla Excel (`dtables/tarifas-polizas.drl.xlsx`)

- Bloque `RuleSet` (paquete, imports, notas) + bloque `RuleTable`.
- Fila de tipos (`NAME`, `AGENDA-GROUP`, `CONDITION`, `ACTION`), fila de patrones
  (`$c : Cliente`…), fila de plantillas (`edad >= $1, edad <= $2`), fila de
  etiquetas para negocio y filas de datos.
- **Celda vacía = la condición no aplica para esa fila** (ver reglas T10/T11 de pickup).
- Cada fila de datos se compila a una regla DRL independiente
  (verlo con `SpreadsheetCompiler`).
- Negocio solo edita las filas de datos; la estructura es del equipo de desarrollo.
