# Guión — "Drools de básico a avanzado con proyectos Java reales (y reglas en Excel)"

**Duración:** 90 minutos · **Audiencia:** equipo de desarrollo que empezará a implementar Drools
**Proyecto de apoyo:** `drools-demo` (abrirlo en el IDE antes de empezar)

---

## Checklist previo (30 min antes)

1. `mvn clean test` en `drools-demo` — los 4 tests deben pasar en verde.
2. IDE abierto con estas pestañas listas: `reglas-basicas.drl`, `reglas-intermedias.drl`, `tarifas-polizas.xlsx`, `Nivel1BasicoTest`, `Nivel2ExcelTest`, `Nivel3RecargaExcelTest`.
3. Excel/LibreOffice abierto con `tarifas-polizas.xlsx`.
4. Terminal con letra grande, en la raíz del proyecto.
5. Ten a la mano el diagrama de arquitectura (facts → working memory → agenda → RHS), dibujado en una lámina o pizarrón.

---

## [0:00 – 0:05] Apertura (5 min)

**Qué decir:**

> "Buenos días. Hoy vamos a recorrer Drools de punta a punta en tres niveles: básico, intermedio y avanzado. Todo lo que van a ver corre en un proyecto Java real que les voy a compartir al final, con tests que documentan cada concepto. El objetivo es que al salir de aquí puedan escribir su primera regla, y además entiendan el que para mí es el súper poder de Drools en un entorno corporativo: **externalizar reglas de negocio en tablas de Excel** que el área de negocio puede leer, e incluso editar, sin tocar código Java."

**Agenda en pantalla (1 lámina):**

- Nivel 1 (30 min): qué es un motor de reglas, cuándo usarlo, tu primera regla.
- Nivel 2 (30 min): control de flujo y **tablas de decisión en Excel**.
- Nivel 3 (20 min): inferencia, agregaciones, recarga en caliente e integración.
- Cierre y preguntas (5 min).

**Pregunta rápida a la sala (para calibrar):** "¿Quién ha trabajado antes con algún motor de reglas?" — ajusta el ritmo del nivel 1 según las manos que se levanten.

---

## NIVEL 1 — BÁSICO [0:05 – 0:35] (30 min)

### 1.1 El problema que resuelve Drools (5 min)

**Qué decir:**

> "Imaginen el módulo de cotización de una aseguradora. Hoy las reglas viven en cadenas de `if/else`: si el cliente es menor de edad rechaza; si tiene más de dos siniestros y es moto, rechaza; si es joven y el auto vale más de 500 mil, recarga... Eso funciona con 10 reglas. Con 300 reglas que cambian cada trimestre, se vuelve inmantenible: cada cambio de negocio es un desarrollo, un pull request, un despliegue.
>
> Un motor de reglas invierte el enfoque: en lugar de programar *cómo* evaluar, declaramos *qué* condiciones importan y *qué* pasa cuando se cumplen. El motor decide el orden de evaluación. Las reglas dejan de ser código enterrado y pasan a ser artefactos de negocio: archivos DRL o, mejor aún, hojas de Excel."

**Cuándo SÍ usar Drools (mencionar rápido):** muchas reglas volátiles, combinatoria de condiciones, necesidad de que negocio las lea/audite, lógica de elegibilidad/tarificación/validación.

**Cuándo NO:** 5 ifs estables, lógica puramente algorítmica, flujos secuenciales simples. "Un motor de reglas mal justificado es solo complejidad extra. Sean honestos con esta decisión."

### 1.2 Conceptos y arquitectura (7 min)

Dibuja o muestra el diagrama y define cada término señalándolo:

- **Fact**: un POJO Java normal (`Cliente`, `SolicitudPoliza`). No hereda de nada.
- **Working Memory**: el "escritorio" donde insertamos los facts.
- **Regla**: condición (`when`, el LHS) + acción (`then`, el RHS).
- **Agenda**: la lista de reglas cuyas condiciones ya hicieron *match* y esperan ejecutarse.
- **Motor de inferencia**: Drools 8 usa el algoritmo **Phreak** (evolución de Rete). Punto clave: *no* evalúa las reglas en orden; construye una red de nodos donde cada condición se evalúa una sola vez aunque aparezca en muchas reglas. Por eso escala a miles de reglas.

**Frase para que se les grabe:**

> "El ciclo de vida siempre es el mismo: **inserto facts → el motor calcula matches → fireAllRules ejecuta la agenda → leo los resultados**. Todo lo demás son refinamientos de este ciclo."

Menciona la familia KIE sin profundizar: `KieServices` (punto de entrada), `KieContainer` (carga las reglas del classpath), `KieBase` (reglas compiladas), `KieSession` (sesión de ejecución con su working memory).

### 1.3 Setup del proyecto (5 min)

Abre `pom.xml` y recorre las dependencias en voz alta:

> "Cuatro dependencias: `drools-core` es el motor, `drools-compiler` compila los DRL, `drools-mvel` es el dialecto de expresiones, y la estrella de hoy, `drools-decisiontables`, que convierte hojas de Excel en reglas. Versión 8.44 Final, la línea estable de Drools 8."

Abre `META-INF/kmodule.xml`:

> "Este archivo es el índice de conocimiento del proyecto. Cada `kbase` apunta a un paquete de resources y define sesiones con nombre. Fíjense que yo separé una kbase por nivel de esta charla; en un proyecto real separarían por dominio: una kbase de tarificación, una de suscripción, etc. Drools escanea esos paquetes y compila automáticamente tanto los `.drl` como los `.xlsx`."

### 1.4 Tu primera regla (8 min)

Abre `rules/nivel1/reglas-basicas.drl`. Recorre **R01** línea por línea:

> "Una regla tiene nombre, `when` y `then`. En el `when` escribimos *patrones*: `Cliente()` significa 'existe un Cliente en working memory'. El `$c :` lo enlaza a una variable. El `not Cotizacion(...)` es un patrón negativo: 'no existe todavía cotización para este cliente'. Y en el `then` escribimos Java: creamos la cotización y la **insertamos**. Ese `insert` es importante: mete un fact nuevo a la working memory y el motor re-evalúa qué otras reglas ahora hacen match. A eso se le llama **encadenamiento hacia adelante**."

Con **R02** explica: condición sobre atributos (`edad < 18`), el join implícito por `nombreCliente == $c.nombre`, y el bloque `modify(...)`:

> "Nunca modifiquen un fact 'por fuera' con un setter y ya. Usen `modify` o `update` para que el motor se entere del cambio y re-evalúe. Es el error número uno de quien empieza."

Con **R03** y **R04**, muestra rápido: join de dos facts distintos, operadores `in`, rangos `edad >= 18 && edad <= 25`, y el literal `500000B` para `BigDecimal`.

**Demo:** corre `mvn test -Dtest=Nivel1BasicoTest`. Abre el test y narra el patrón de cada método: `insert → fireAllRules → assert`. Detente en dos detalles:

1. En `menorDeEdadRechazado`, el log tiene 2 entradas: "R01 insertó la cotización y eso *activó* a R02. Nadie ordenó ese flujo: emergió de los datos."
2. El test stateless: "`StatelessKieSession.execute()` hace insert + fire + dispose en una llamada. Ideal para servicios request/response sin estado. La stateful vive entre llamadas y es para escenarios donde los facts evolucionan."

**Transición:**

> "Hasta aquí ya saben escribir y ejecutar reglas. El problema aparece cuando tienen cincuenta y necesitan controlar cuáles corren primero y quién las mantiene. Eso es el nivel 2."

---

## NIVEL 2 — INTERMEDIO [0:35 – 1:05] (30 min)

### 2.1 Control de flujo: salience, agenda-group, no-loop (8 min)

Abre `rules/nivel2/reglas-intermedias.drl`.

> "En un caso real la cotización tiene fases: primero valido, luego tarifico, luego aplico ajustes. Drools lo modela con **agenda-groups**: cada regla declara a qué fase pertenece, y desde Java decidimos el orden dándoles *focus*. Los grupos funcionan como una **pila**: el último `setFocus` se ejecuta primero."

Señala en el código:

- `agenda-group "validacion"` — la fase.
- `salience 100` — prioridad *dentro* del grupo (mayor gana). "Úsenla poco: si toda su lógica depende de saliences numéricas, tienen un problema de diseño."
- `no-loop true` en A01 — "cuando el `then` hace `modify` sobre un fact que la propia regla evalúa, sin `no-loop` la regla se re-dispara a sí misma en bucle infinito. Este atributo lo corta. Recuérdenlo, porque el bucle infinito por `modify` es el segundo error clásico."
- V00 con `salience 200` — crea la cotización vacía antes que nadie.

Abre `Nivel2ExcelTest#ejecutarFases` y muestra la pila de `setFocus`:

```java
ajustes.setFocus();       // corre al final
tarificacion.setFocus();  // corre en medio
validacion.setFocus();    // corre primero
session.fireAllRules();
```

### 2.2 ⭐ Tablas de decisión en Excel (17 min — el corazón de la charla)

**Qué decir para abrir:**

> "Y ahora el motivo por el que muchos elegimos Drools en entornos corporativos. La fase de *tarificación* que acaban de ver no está en ningún DRL: vive en una hoja de Excel. La idea es simple y poderosa: **cada fila de la hoja es una regla**. La estructura la definimos nosotros una vez; los datos los mantiene negocio."

Abre `dtables/tarifas-polizas.xlsx` en Excel y recorre la anatomía **de arriba hacia abajo** (dedica tiempo aquí, es lo que más van a usar):

1. **Bloque `RuleSet`**: paquete destino, `Import` de las clases del modelo, `Notes` libres. "Es el encabezado del DRL que se va a generar."
2. **`RuleTable TarifaPrimaBase`**: donde empieza la tabla. Puede haber varias RuleTables por hoja.
3. **Fila de tipos de columna**: `NAME`, `AGENDA-GROUP`, `CONDITION` (×4), `ACTION`. "También existen PRIORITY, NO-LOOP, METADATA... cualquier atributo de regla puede ser columna."
4. **Fila de patrones**: `$c : Cliente`, `$s : SolicitudPoliza` (celda combinada: dos condiciones sobre el mismo objeto), `$cot : Cotizacion`.
5. **Fila de plantillas**: aquí está la magia.
   - `edad >= $1, edad <= $2` → la celda de datos `18, 25` rellena los dos parámetros.
   - `tipoVehiculo == "$param"` → un solo parámetro.
   - La columna `$cot` valida `rechazada == false`: "es la columna de enlace con la fase de validación; por eso todas sus celdas llevan una 'x'".
   - La ACTION: `modify($cot) { setPrimaBase(...) }` — "la acción también es plantilla".
6. **Fila de etiquetas**: "esto es lo único que negocio necesita leer: Edad, Tipo de vehículo, Cobertura, Prima base".
7. **Filas de datos**: 11 tarifas.

**Regla de oro para resaltar (T10/T11):**

> "Fíjense en las filas de pickup: la celda de edad está **vacía**. Celda vacía significa 'esta condición no aplica para esta regla'. Así modelamos el 'cualquier edad'. Es el detalle que más confunde al principio y el más útil después."

**Demo 1 — la tabla funcionando:** corre `mvn test -Dtest=Nivel2ExcelTest`. Abre `tarifaConAjustes` y narra el flujo completo: "Diego, 24 años, auto amplia → la fila T02 del Excel le pone prima 12,500 → el DRL de ajustes le suma 3,000 por siniestros y le descuenta 1,500 → prima final 14,000. Excel y DRL colaborando en la misma sesión."

**Demo 2 — desmitificar la magia:** corre solo `verDrlGeneradoDelExcel` y muestra la consola:

> "Esto es lo que Drools generó a partir de la hoja: una regla DRL por cada fila, con nuestro nombre de la columna NAME y el agenda-group. No hay magia: el Excel es solo una forma amigable de escribir DRL. Cuando una tabla les falle, este `SpreadsheetCompiler` es su mejor herramienta de debug: impriman el DRL generado y el error se vuelve obvio."

**Demo 3 — el momento 'wow' (si vas bien de tiempo; si no, muévela al nivel 3):** edita en vivo la celda de la tarifa T03 (7000 → 7777), guarda el Excel, corre de nuevo `tarifaDesdeExcel` y muéstralo fallar con el valor nuevo. "El test protege las tarifas: si negocio cambia el Excel, los tests nos avisan qué cambió." Regresa el valor a 7000.

**Buenas prácticas de tablas (1 lámina, 2 min):**

- Desarrollo es dueño de la *estructura* (filas 1–10); negocio, de los *datos*.
- Versionen el Excel en Git como cualquier fuente; revisen sus cambios en PRs.
- Un test por cada franja representativa de la tabla (no por cada fila).
- Nombres de regla explícitos en la columna NAME: aparecen en logs y stack traces.
- Cuidado con formatos de celda: fechas y números con formato regional han roto más builds que cualquier bug del motor. Celdas de parámetros como texto plano.

**Transición:**

> "Ya saben construir un sistema de reglas por fases con tarifas en Excel. El nivel 3 es lo que van a necesitar cuando esto llegue a producción: inferencia real, agregaciones, y el truco de recargar el Excel sin redeploy."

---

## NIVEL 3 — AVANZADO [1:05 – 1:25] (20 min)

### 3.1 Inferencia y agregaciones (7 min)

Abre `rules/nivel3/reglas-avanzadas.drl`.

- **`declare`** (ResumenLote, AlertaRiesgo): "tipos que existen solo dentro del motor, para conclusiones intermedias. No ensucian el modelo Java."
- **AV02 → AV03, inferencia encadenada**: "AV02 detecta un patrón de riesgo e inserta una `AlertaRiesgo`; AV03 reacciona a esa alerta con un recargo. Ninguna llama a la otra: colaboran a través de facts. Así se diseña en Drools: reglas pequeñas que se comunican por hechos, no por orden de ejecución."
- **`exists` / `not`**: cuantificadores sobre la memoria.
- **`accumulate`** en AV01: "agregaciones declarativas: count, sum, avg, min, max sobre N facts. Aquí: total de cotizaciones y prima total del lote. El `salience -100` la manda al final, cuando todo está calculado."
- **`query`**: "consultas a la working memory desde Java sin disparar nada. Miren `cotizacionesMayoresA(umbral)`: acepta parámetros."

**Demo:** `mvn test -Dtest=Nivel3AvanzadoTest`. Narra sobre todo `inferenciaEncadenada` y `queries`.

### 3.2 Recarga del Excel en caliente (7 min — la demo estrella)

**Qué decir:**

> "Pregunta clave de cualquier gerente: '¿y si negocio cambia una tarifa, hay que redesplegar?'. Respuesta: no. El KieBase se puede reconstruir en runtime a partir de los bytes del Excel."

Abre `Nivel3RecargaExcelTest` y recorre `cotizarConExcel`:

> "Tomamos los bytes del Excel, los escribimos en un `KieFileSystem` virtual, `KieBuilder` los compila, y de ahí sale un `KieContainer` nuevo. El test lo demuestra de punta a punta: cotiza con la tarifa original de 9,500; luego simula con Apache POI que negocio edita la celda a 9,999; reconstruye el KieBase con los bytes nuevos, y la misma cotización sale en 9,999. **Cero recompilación, cero redeploy.**"

Corre el test. Luego aterriza a producción (hablado, 1 min):

> "En real, el Excel no viene del classpath: viene de un bucket S3, una carpeta compartida o un repositorio, con un endpoint de administración o un scheduler que detecta cambios, reconstruye el KieContainer y hace el swap atómico de la referencia. Dos advertencias: validen el Excel *antes* del swap —el `KieBuilder` les da los errores de compilación, y un Excel roto no debe tumbar las reglas vigentes— y definan gobernanza: quién puede editar, con qué aprobación y con qué versionado. La alternativa formal a esto es KIE Server / Business Central, pero para muchos equipos este patrón ligero es suficiente."

### 3.3 Integración, rendimiento y errores comunes (6 min)

**Integración con Spring Boot (hablado + snippet en lámina):**

```java
@Configuration
public class DroolsConfig {
    @Bean
    public KieContainer kieContainer() {
        return KieServices.Factory.get().getKieClasspathContainer();
    }
}
// En el servicio: KieSession por request (o Stateless) — nunca compartir
// una KieSession stateful entre hilos.
```

> "El `KieContainer` es caro de crear y thread-safe: uno por aplicación. La `KieSession` es barata y NO thread-safe: una por petición, siempre con `dispose()`."

**Rendimiento (rápido):** compilar reglas es costoso, evaluarlas es muy rápido (Phreak). Sesiones stateless para request/response. Para exprimir arranque y velocidad: el *executable model* (`drools-model-compiler`) precompila las reglas a bytecode en build time. Mencionar, no demostrar.

**Los 5 errores que van a cometer (lámina de cierre técnica):**

1. Modificar un fact con setters sin `modify`/`update` → el motor no se entera.
2. Bucle infinito por `modify` sin `no-loop` (o mal diseño de condiciones).
3. Lógica de negocio compleja dentro del `then` → el RHS debe ser corto: insertar, modificar, delegar a un servicio.
4. Abusar de `salience` como mecanismo principal de orden → usen agenda-groups y diseño por facts.
5. Formatos regionales en celdas del Excel → parámetros como texto plano y tests que cubran la tabla.

---

## [1:25 – 1:30] Cierre y Q&A (5 min)

**Qué decir:**

> "Recapitulando: en el nivel básico vimos el ciclo insert → fire → resultados y la anatomía de una regla. En el intermedio, fases con agenda-groups y el corazón de esta charla: tablas de decisión en Excel donde cada fila es una regla. Y en el avanzado, inferencia por facts, agregaciones y la recarga del Excel en caliente.
>
> Les comparto el proyecto `drools-demo`: los tests son exactamente las demos de hoy y les sirven de plantilla. Mi sugerencia para arrancar: elijan UNA pieza de lógica volátil de nuestro sistema —una matriz de validación o de tarifas—, modélenla como tabla de decisión y pónganle tests. Ese primer caso les va a enseñar más que cualquier documentación. ¿Preguntas?"

**Preguntas probables y respuestas cortas:**

- *"¿Drools sigue vivo?"* — Sí: proyecto Apache KIE, con releases activos; Drools 8 es la línea estable y la 10 la más reciente.
- *"¿Excel o DRL?"* — Excel para matrices de datos que cambia negocio (tarifas, límites, elegibilidad); DRL para lógica estructural (validaciones, inferencia, orquestación). En la demo conviven.
- *"¿Y DMN?"* — Estándar OMG para modelos de decisión, soportado por el ecosistema KIE; buen siguiente paso si negocio quiere herramientas gráficas. Las tablas Excel son la vía más pragmática para empezar.
- *"¿Rendimiento con miles de reglas?"* — Phreak comparte la evaluación de condiciones entre reglas; el costo alto es compilar, no ejecutar. Compilen una vez, reutilicen el KieContainer.
- *"¿Cómo se debuggea?"* — `AgendaEventListener` para loguear disparos, `SpreadsheetCompiler` para ver el DRL del Excel, y tests unitarios pequeños por regla o franja.

---

## Plan B si el tiempo se acorta

- Recortable sin dolor: demo stateless (1.4), test `celdaVaciaAplicaSiempre`, sección 3.1 completa (dejar solo la mención de `accumulate`).
- Innegociable: anatomía de la regla (1.4), anatomía del Excel (2.2) y la recarga en caliente (3.2).
