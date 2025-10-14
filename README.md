# Objetivo general

Construir una refactorización del proceso de generación de la planilla de pagos usando un enfoque en memoria y procesamiento paralelo (multi-hilos).

**Ojetivos especificos**

  - Reducir el tiempo del batch (actual 1h) a ~10–15 min en hardware dimensionado
  - Manteniendo 100% paridad funcional con el proceso actual y trazabilidad/rollback.
  - No se cambia el modelo de datos en la BD: toda la representación “optimizada” vive solo en la app.

**Tecnologías y supuestos clave:**

  - Java 21, Maven multi-módulo, JDK21.
  - SQL Server (DB) — drivers JDBC.
  - Provisión de máquinas con mucho RAM/cores para ejecutar en memoria (NUMA/Java HEAP ajustado).
  - Representación interna de dinero: centavos en long (unidad mínima), conversión al leer/escribir.
  - DTOs mutables (in-place processing) para minimizar allocations y optimizar el GC.
  - Arquitectura multi-módulo Maven (parent POM + módulos).

# Enfoque modular

El proyecto esta dividido en multiples módulos, con el objetivo que crear separación clara de responsabilidades.
  - Lógica pura (planilla-core)
  - Adaptadores de infraestructura/acceso a datos (planilla-persistence)
  - Runners/ejecutables (planilla-cli y planilla-gui).

Parent POM centraliza properties/dependencyManagement (versionado centralizado ligero).

Facilita testing, build incremental, y publicación independiente de módulos.

# Estructura del repositorio

```
planilla-parent/                (parent POM)
 ├─ pom.xml
 ├─ planilla-core/              (lógica pura, DTOs, interfaces)
 │   └─ pom.xml
 ├─ planilla-persistence/       (JDBC reader, bulk writer, adaptadores)
 │   └─ pom.xml
 ├─ planilla-cli/               (runner CLI — dev & ops)
 │   └─ pom.xml
 └─ README.md                   (este archivo)

```

# Módulos y responsabilidades

## planilla-core

  - Contiene DTOs y reglas de negocio puras (sin I/O).
  - Interfaces/contratos (Processor, DataReader (interface), ResultWriter (interface), Orchestrator, etc.).
  - Tests unitarios y reglas de redondeo/prorrateo.
  
## planilla-persistence

  - Implementaciones concretas: JdbcDataReader, BulkResultWriter, DbCheckpointManager.
  - Conversión BigDecimal (DB) → long cents al leer; long cents → BigDecimal al escribir.
  - Configuración de HikariCP y driver SQL Server.
  - Integración con tablas staging y estrategias de promote/rollback.
  
## planilla-cli

  - Ejecutable que arma el wiring (construye Reader, Processor, Writer, Orchestrator).
  - Flags operativos: --config, --dry-run, --threads, --chunk-size, --resume.
  - Modo dry-run (no escribe en BD) obligatorio para validación antes de promote.
 
# Validación / pruebas

  - **Paridad funcional** (bit-a-bit): legacy vs nuevo.
  - **Pruebas Unitarias** en `core`: redondeo, prorrateo, límites, overflow checks.
  - **Pruebas aleatorios de paridad**: ejecutar N runs aleatorios y comparar modelo secuencial vs paralelo.
  - **Pruebas de Rendimiento**: runs con dataset realístico, medir throughput, peak HEAP, pausas GC (JFR).

Métricas a capturar en cada run: tiempo total, regs/s, peak heap (GB), pausas GC, número de diferencias en paridad (si las hay), % registros con fallback a BigDecimal (si fuera necesario implementar).

# Versionado y parent POM

  - El Parent POM centraliza properties y dependencyManagement (versión de libs y de módulos “oficiales”).
  - Opciones para releases:
    - Se usa versionado independiente (cada módulo su propia versión), lo que permite lanzar planilla-persistence:1.0.1 sin tocar planilla-core.
    - Se mantienen las versiones centrales en parent (propiedades) y actualizar property cuando haga falta.
  - Publicar releases en repositorio interno (Archiva) vía CI.

# Afinado inicial

  - JVM: JDK21. Para HEAP grandes hay que evaluar el tipo de GC: ZGC o G1 según tamaño.
  - Si el HEAP > 256GB, tener en cuenta NUMA, y procurar lanzar VM con afinidad a un socket.
  - Usar JFR (Java Flight Recorder) con runs representativos (capturar hotspots, tiempo gastado en GC, tasa de asignación de memoria).
  - Para I/O de escritura: preferir bulk inserts / BCP / SQLServerBulkCopy según pruebas.

#Quickstart — comandos útiles

Compilar todo (desde la raíz):

```bash
mvn -T1C -DskipTests clean install
```
Compilar sólo planilla-cli y sus dependencias:

```bash
mvn -pl planilla-cli -am -DskipTests package
```

Ejecutar módulo específico en reactor (build + tests):

```bash
mvn -pl planilla-core -am clean verify
```

