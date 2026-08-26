# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A Drools 8 demo project (`com.demo:drools-demo`) built as speaking material for a talk on the rule
engine, in Spanish. The domain is auto insurance policy quoting (**cotización de pólizas de auto**).
Content is organized into three escalating levels — basic DRL syntax, agenda control + Excel decision
tables, and advanced constructs — matched 1:1 to test classes and talk sections. See `README.md` for the
full talk-to-code map and notes on the Excel decision table layout.

## Commands

```bash
mvn clean test                          # run everything
mvn test -Dtest=Nivel1BasicoTest        # level 1: basic DRL (rule/when/then, joins, stateful vs stateless)
mvn test -Dtest=Nivel2ExcelTest         # level 2: agenda-groups + Excel decision table
mvn test -Dtest=Nivel3AvanzadoTest      # level 3: accumulate, declare, queries
mvn test -Dtest=Nivel3RecargaExcelTest  # hot-reload demo: edits an .xlsx in-memory and rebuilds a KieBase
mvn test -Dtest=Nivel1BasicoTest#menorDeEdadRechazado  # single test method
```

There is no lint/format tooling configured — JUnit 5 via surefire is the only build-verification step.

## Architecture

**Facts** (`src/main/java/com/demo/drools/model/`) are plain POJOs inserted into working memory:
- `Cliente` — applicant (age, claim history, loyalty flag)
- `SolicitudPoliza` — the policy request (vehicle type, value, coverage)
- `Cotizacion` — the mutable output fact rules build up via `agregarRecargo` / `agregarDescuento` /
  `rechazar`; `getPrimaFinal()` is always derived (`primaBase + recargos - descuentos`), never stored

**Rule packages** (`src/main/resources/rules/`), one per talk level, each mapped to a `<kbase>` in
`src/main/resources/META-INF/kmodule.xml`:
- `nivel1/reglas-basicas.drl` — `kbase-basico` → `ksession-basico` (stateful) and
  `ksession-basico-stateless`. No agenda control; rules fire in whatever order matches.
- `nivel2/reglas-intermedias.drl` + `dtables/tarifas-polizas.xlsx` — `kbase-intermedio` →
  `ksession-intermedio`. Orchestrated in three phases via `agenda-group`: `validacion` (rejects, high
  salience) → `tarificacion` (base premium, defined entirely in the Excel table, not DRL) → `ajustes`
  (surcharges/discounts on top of the base premium, `no-loop true` to avoid re-triggering on `modify`).
- `nivel3/reglas-avanzadas.drl` — `kbase-avanzado` → `ksession-avanzado`. `accumulate` for batch
  summaries, `declare` for DRL-only derived facts (`ResumenLote`, `AlertaRiesgo`), chained inference
  (one rule's `insert` feeds another rule's condition), and named `query` definitions.

**Decision table** (`dtables/tarifas-polizas.xlsx`): each data row compiles to one independent DRL rule
in the `tarificacion` agenda-group (inspectable via `SpreadsheetCompiler`, see
`Nivel2ExcelTest#verDrlGeneradoDelExcel`). An empty cell means "condition not applicable" for that row —
this is exercised in the PICKUP rows (T10/T11). Only edit data rows when changing tariffs; the
`RuleSet`/`RuleTable` header structure (types/patterns/templates rows) is not business-editable.
`kbase-intermedio` loads both `rules.nivel2` DRL and the `dtables` package together, so both sources
must exist for that kbase to compile.

**Session lifecycle**: `kieContainer.newKieSession(name)` per test in `@BeforeEach`, always
`session.dispose()` in `@AfterEach` for stateful sessions. `Nivel2ExcelTest.ejecutarFases()` shows the
required pattern for multi-agenda-group kbases: `setFocus()` on each group in *reverse* execution order
(agenda groups behave as a stack — last `setFocus()` runs first), then a single `fireAllRules()`.

`Nivel3RecargaExcelTest` builds a KieBase from raw `.xlsx` bytes at runtime (via `KieFileSystem` +
`KieBuilder`, bypassing `kmodule.xml` entirely) to demonstrate hot-reloading a decision table without
recompiling/redeploying — it edits a cell with Apache POI (`drools-decisiontables` pulls this in
transitively) and rebuilds.

## Conventions carried through the DRL files

- Rule names are prefixed by level/phase and numbered (`R0x` nivel1, `V0x`/`A0x`/`T0x` nivel2 validation/
  adjustment/tariff, `AV0x` nivel3) — keep this scheme when adding rules so log output stays traceable.
- A `global java.util.List log` is used exclusively for demo-observability (`log.add(...)` per firing);
  it must never be read as a rule condition.
- Money fields on facts are `BigDecimal`; DRL literals use the `B` suffix (e.g. `500000B`).
- Mutations to an inserted fact always go through `modify($fact) { ... }`, never plain setters, so the
  engine re-evaluates dependent rules.
