# Módulo `planilla-core`

## Descripción general

El módulo **`planilla-core`** constituye el **núcleo lógico del sistema de cálculo de planillas de pensiones**.  
Define los modelos de datos, las interfaces de acceso a catálogos y las estructuras en memoria que permiten realizar el procesamiento paralelo de los datos de pensiones de forma desacoplada del almacenamiento físico.

Este módulo **no realiza operaciones directas sobre la base de datos**.  
En su lugar, define contratos (interfaces) que describen *qué información necesita el dominio* para operar, y otras capas (como `planilla-persistence`) se encargan de implementarlas.

El objetivo principal es proporcionar un **modelo de datos en memoria estable, consistente y seguro para concurrencia**, que refleje fielmente el modelo relacional actual del sistema T-SQL, garantizando compatibilidad durante la fase de coexistencia.

---

## Propósito de los paquetes

### `model`
Contiene los **objetos de dominio** (DTOs) que representan las entidades base del proceso:

- **`Ciudadano`** — Representa a un titular o beneficiario identificado por su NSS.  
  Corresponde a la entidad `SIE_C_CIUDADANO` en el modelo T-SQL.
- **`Pension`** — Representa una pensión emitida o liquidada, con referencias al titular, a un beneficiario de pago.  
  Todos los importes monetarios se modelan con `BigDecimal` y escala fija de dos decimales, en correspondencia con los campos `NUMERIC(p,2)` del modelo relacional.

Estos modelos son clases puras utilizadas para transportar datos entre capas, no incluyen dependencias de framework ni librerias de acceso a datos.

---

### `datasource`
Define las **interfaces (contratos)** que describen las fuentes de datos requeridas por el dominio.  
Estas interfaces representan la “puerta de entrada” desde la cual se leen los catálogos oficiales del sistema (ciudadanos, pensiones, etc.).

- **`CiudadanoCatalogReader`** — Interfaz para recorrer el catálogo de ciudadanos.  
- **`PensionCatalogReader`** — Interfaz para recorrer el catálogo de pensiones.

Las implementaciones concretas (por ejemplo, JDBC o CSV) se encuentran en el módulo `planilla-persistence`.  
El objetivo de este paquete es mantener el **core independiente de la tecnología de almacenamiento**.

---

### `runtime`
Contiene las estructuras de **representación en memoria (snapshot)** de los catálogos cargados.  
Durante la ejecución, estas clases mantienen los datos en estructuras optimizadas (`HashMap`) para acceso rápido y lectura concurrente.

- **`CiudadanoCatalogo`** — Encapsula un mapa inmutable de ciudadanos indexado por NSS.  
- **`PensionesCatalogo`** — Encapsula un mapa inmutable de pensiones indexado por ID.

Estas clases son inmutables una vez construidas y representan la **imagen viva de los catálogos** que el motor de cálculo utiliza durante el procesamiento.

---

### `service`
Incluye los **servicios de carga y ensamblaje de catálogos**, responsables de construir los objetos del paquete `runtime` a partir de las fuentes de datos definidas en `datasource`.

- **`CatalogLoader`** — Lee los catálogos desde los `CatalogReader` y construye los objetos `CiudadanoCatalogo` y `PensionesCatalogo`.  
  Soporta tamaños dinámicos de colección y permite estimaciones de cantidad de registros para optimizar el uso de memoria.

Este componente es el **punto de integración** entre las fuentes externas de datos y el modelo en memoria utilizado por el proceso de cálculo.

---

### `util`
Contiene **utilidades de apoyo numérico y monetario** diseñadas para garantizar precisión y consistencia con el modelo relacional T-SQL.

- **`Moneda`** — Operaciones seguras sobre `BigDecimal` (suma, resta, multiplicación, división, normalización y validación de precisión).  
  Mantiene una escala fija de dos decimales (`NUMERIC(p,2)`) y usa `RoundingMode.HALF_UP` para reflejar las reglas contables del sistema actual.
- **`MonedaUtils`** — Funciones de soporte avanzadas, principalmente para pruebas de carga y rutinas de cálculo interno (divisiones exactas, prorrateos, conversión entre centavos y `BigDecimal`, etc.). Este clase **no se utilizará** en la versión inicial de la aplicación, su uso está pensando para una segunda fase de optimización de representación de valores moneda como variables enteras representando centavos (que tiene un footprint en memoria más bajo).
   Estas rutinas son auxiliares del motor de cálculo, no forman parte de la lógica de negocio.
- **`SqlNumeric`** — Utilidad para convertir valores `NUMERIC(p,0)` provenientes de la base de datos a tipos primitivos Java (`byte`, `int`, `long`) con validación exacta.  
  Lanza `IllegalStateException` cuando el valor no cabe en el tipo destino o tiene parte fraccionaria.

---

## Resumen funcional

| Área | Propósito | Ejemplo de clases |
|------|------------|------------------|
| **Modelo de dominio** | Representar los catálogos principales de ciudadanos y pensiones. | `model.Ciudadano`, `model.Pension` |
| **Fuentes de datos (abstracción)** | Definir las interfaces para leer catálogos desde cualquier origen. | `datasource.CiudadanoCatalogReader`, `datasource.PensionCatalogReader` |
| **Contexto en memoria** | Mantener catálogos cargados en estructuras inmutables para cálculos rápidos. | `runtime.CiudadanoCatalogo`, `runtime.PensionesCatalogo` |
| **Servicios de carga** | Construir los objetos `runtime` a partir de las fuentes de datos. | `service.CatalogLoader` |
| **Utilidades numéricas** | Asegurar precisión y validaciones coherentes con SQL Server. | `util.Moneda`, `util.MonedaUtils`, `util.SqlNumeric` |

---

## Propósito del módulo dentro del sistema

El módulo `planilla-core` provee la **base funcional y lógica** sobre la cual se construyen los demás módulos del proyecto `planilla-pensiones-parallel`.  
En conjunto con los módulos `planilla-persistence` (lectura de catálogos desde BD) y `planilla-cli` (ejecutor de pruebas y cálculos), conforma la capa de procesamiento que reemplazará progresivamente al proceso T-SQL existente, garantizando:

- **Compatibilidad total** con el modelo de datos actual.  
- **Procesamiento en memoria controlado**, medible en HEAP y GC.  
- **Independencia de tecnología de almacenamiento.**  
- **Escalabilidad futura** para incorporar paralelismo y cálculos distribuidos.

---

> **Estado actual:**  
> El módulo se encuentra en la fase de **definición de estructuras base y validación de carga de datos**.  
> Las pruebas de rendimiento y modelado de HEAP/GC se ejecutan sobre los catálogos en memoria, sin persistencia de resultados.
