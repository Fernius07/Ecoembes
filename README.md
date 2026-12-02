# Proyecto Ecoembes — Prototipo 2

Sistema distribuido para la gestión inteligente del reciclaje de envases desarrollado en la asignatura **Diseño de Software** (Facultad de Ingeniería — Universidad de Deusto).

- **Equipo:** `DS-05`
- **Integrantes:** Ian Anaya Abascal, Xabier Diaz Garcia, Iker Diaz Lazaro, Iñigo Fernandez Garcia

---

## 1. Descripción del Proyecto y Alcance del Prototipo 2

El sistema **Ecoembes** da soporte a la gestión de contenedores de recogida selectiva equipados con sensores **RecycloBin UltraEye** (que transmiten diariamente las toneladas estimadas y el nivel de llenado) y a la asignación de dichos contenedores a plantas de reciclaje externas (**PlasSB Ltd.** y **ContSocket Ltd.**), las cuales publican su capacidad disponible en toneladas con 10 días de antelación.

En este **Prototipo 2** se evoluciona el Prototipo 1 dividiendo la solución en **3 proyectos Gradle independientes**, incorporando **persistencia real en base de datos H2 en disco** y **comunicación real con los dos servicios externos**:

| Proyecto | Tecnología | Puerto | Persistencia |
|---|---|---|---|
| [`servidor-ecoembes`](servidor-ecoembes/) | Spring Boot 3.3.5 + Spring Data JPA + Swagger UI | `8080` | H2 en disco (`./data/ecoembesdb`) + sesiones en memoria |
| [`servidor-plassb`](servidor-plassb/) | Spring Boot 3.3.5 + Spring Data JPA + Swagger UI | `8081` | H2 en disco (`./data/plassbdb`) |
| [`servidor-contsocket`](servidor-contsocket/) | Java 17 (`ServerSocket` TCP multihilo) | `9090` | En memoria (`ConcurrentHashMap` + lista concurrente) |

---

## 2. Arquitectura y Patrones de Diseño Aplicados

### 2.1. Organización de Paquetes del Servidor Ecoembes (`com.ecoembes`)

```text
com.ecoembes
 ├── fachada       -> EcoembesController (Patrón Fachada REST)
 ├── servicio      -> ServicioAutenticacion, ServicioContenedores, ServicioPlantas, ServicioAsignaciones (Patrón Servicio de Aplicación)
 ├── dto           -> Records DTO de entrada/salida y ErrorDTO (Patrón DTO)
 ├── ensamblador   -> EnsambladorDTO (Patrón Ensamblador)
 ├── estado        -> EstadoServidor (Patrón Gestión de Estado: sesiones/tokens en memoria)
 ├── externo       -> PasarelaPlanta, PasarelaPlasSB, PasarelaContSocket, FactoriaPasarelasPlanta (Patrones Service Gateway y Factoría)
 ├── dao           -> PersonalDAO, ContenedorDAO, PlantaDAO, AsignacionDAO (Patrón DAO sobre JpaRepository)
 ├── dominio       -> PersonalEcoembes, Contenedor, RegistroEstadoContenedor, PlantaReciclaje, Asignacion, NivelLlenado
 ├── configuracion -> InicializadorDatos, ConfiguracionOpenApi, ConfiguracionHttp
 └── excepcion     -> Excepciones de negocio/externas y ManejadorGlobalExcepciones (@RestControllerAdvice)
```

### 2.2. Patrones Implementados

- **Patrón Fachada (`com.ecoembes.fachada.EcoembesController`):** único punto de entrada REST bajo `/api` que valida tokens y delega en los servicios de aplicación.
- **Patrón Servicio de Aplicación (`com.ecoembes.servicio.*`):** encapsula toda la lógica de negocio y validaciones (`ServicioAutenticacion`, `ServicioContenedores`, `ServicioPlantas` y `ServicioAsignaciones`). Tanto `ServicioPlantas` como `ServicioAsignaciones` son **completamente agnósticos** al tipo concreto de servicio externo de cada planta, interactuando únicamente con `FactoriaPasarelasPlanta` y la interfaz `PasarelaPlanta`.
- **Patrón DAO (`com.ecoembes.dao.*` y `com.plassb.dao.*`):** interfaces sobre Spring Data `JpaRepository` que persisten entidades `@Entity` en bases de datos **H2 en disco** (`PersonalDAO`, `ContenedorDAO`, `PlantaDAO`, `AsignacionDAO` en Ecoembes; `CapacidadDiariaDAO` y `NotificacionAsignacionDAO` en PlasSB).
- **Patrón Gestión de Estado (`com.ecoembes.estado.EstadoServidor`):** mantiene en memoria un `ConcurrentHashMap<String, PersonalEcoembes>` con los tokens activos (timestamp en milisegundos) para reducir accesos a la base de datos.
- **Patrón Service Gateway (`com.ecoembes.externo.PasarelaPlanta`):** interfaz común (`consultarCapacidad` y `notificarAsignacion`) implementada por:
  - `PasarelaPlasSB`: cliente HTTP REST mediante `RestTemplate` contra `servidor-plassb`, traduciendo códigos HTTP `400`/`404`/fallos de red a excepciones de dominio (`ExcepcionPeticionInvalida`, `ExcepcionNoEncontrado`, `ExcepcionServicioExterno`).
  - `PasarelaContSocket`: cliente Socket TCP con timeout de `5000` ms y codificación `UTF-8` contra `servidor-contsocket`.
- **Patrón Factoría (`com.ecoembes.externo.FactoriaPasarelasPlanta`):** concentra **de forma exclusiva** la estructura `switch` que instancia la pasarela concreta según el identificador de planta (`PLASSB` o `CONTSOCKET`), leyendo los hosts y puertos desde `application.properties` (`plantas.plassb.host`, `plantas.plassb.port`, `plantas.contsocket.host`, `plantas.contsocket.port`).
- **Patrón DTO y Ensamblador (`com.ecoembes.dto.*` y `EnsambladorDTO`):** desacopla las entidades JPA de las respuestas y peticiones JSON del API REST.

### 2.3. Decisiones Clave de Dominio y Persistencia

1. **Separación de capacidades externas:** en el Prototipo 2, `PlantaReciclaje` en Ecoembes únicamente guarda catálogo (`id`, `nombre`, `ubicacion`), eliminándose `CapacidadDiariaPlanta` del servidor central. La fuente de verdad de capacidades diarias reside en `servidor-plassb` (H2) y `servidor-contsocket` (memoria).
2. **Histórico de contenedores en H2 y nivel de llenado:** `Contenedor` mantiene una relación `@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)` con `RegistroEstadoContenedor` (`UNIQUE(contenedor_id, fecha)`). `NivelLlenado` clasifica automáticamente la ocupación respecto a `capacidadInicial` en `VERDE` (`[0 %, 60 %)`), `NARANJA` (`[60 %, 90 %]`) y `ROJO` (`(90 %, 100 %]`).
3. **Asignación atómica y vaciado según fecha (`POST /api/asignaciones`):** se valida que los contenedores existan, no estén repetidos ni asignados en esa fecha, que la fecha esté dentro de los próximos 10 días y que `toneladasEstimadas <= toneladasDisponibles` en la planta externa. Tras notificar a la planta (descontando capacidad remotamente), si la asignación es para hoy (`LocalDate.now()`), los contenedores se vacían a `0.0` t (`VERDE`); si es fecha futura, conservan su carga actual.
4. **Inicialización idempotente (`WRITE_DELAY=0`):** tanto `InicializadorDatos` como `InicializadorDatosPlasSB` solo insertan datos semilla si las tablas están vacías, garantizando la persistencia en disco entre reinicios.

---

## 3. Diseño Detallado de los APIs y Protocolo Externo

### 3.1. API REST del Servidor Ecoembes (`http://localhost:8080/api`)

- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **Consola H2:** `http://localhost:8080/h2-console` (`jdbc:h2:file:./data/ecoembesdb`, usuario `sa`, sin contraseña)

| Operación | HTTP | Ruta | Parámetros / Cuerpo | Retorno | Códigos HTTP |
|---|---|---|---|---|---|
| `login` | `POST` | `/api/auth/login` | Body: `LoginDTO (email, contrasena)` | `TokenDTO` | `200`, `400`, `401` |
| `logout` | `POST` | `/api/auth/logout` | Query: `token` | Vacío | `204`, `401` |
| `crearContenedor` | `POST` | `/api/contenedores` | Query: `token`; Body: `CrearContenedorDTO` | `ContenedorDTO` | `201`, `400`, `401` |
| `obtenerContenedores` | `GET` | `/api/contenedores` | Query: `token` | `List<ContenedorDTO>` | `200`, `401` |
| `obtenerContenedoresPorZona` | `GET` | `/api/contenedores` | Query: `token, codigoPostal, fecha` | `List<EstadoContenedorDTO>` | `200`, `400`, `401` |
| `obtenerUsoContenedor` | `GET` | `/api/contenedores/{id}/uso` | Path: `id`; Query: `token, fechaInicio, fechaFin` | `List<EstadoContenedorDTO>` | `200`, `400`, `401`, `404` |
| `actualizarEstadoContenedor` | `PUT` | `/api/contenedores/{id}/estado` | Path: `id`; Query: `token`; Body: `ActualizarEstadoDTO` | `EstadoContenedorDTO` | `200`, `400`, `401`, `404` |
| `obtenerPlantas` | `GET` | `/api/plantas` | Query: `token` | `List<PlantaDTO>` | `200`, `401` |
| `obtenerCapacidadPlanta` | `GET` | `/api/plantas/{id}/capacidad` | Path: `id`; Query: `token, fecha` | `CapacidadPlantaDTO` | `200`, `400`, `401`, `404`, `503` |
| `crearAsignacion` | `POST` | `/api/asignaciones` | Query: `token`; Body: `CrearAsignacionDTO` | `AsignacionDTO` | `201`, `400`, `401`, `404`, `503` |

> **Autenticación y Errores:** todas las operaciones salvo `POST /api/auth/login` requieren `?token=...`. Todos los errores devuelven un `ErrorDTO` uniforme (`fechaHora`, `estado`, `error`, `mensaje`, `ruta`), incluyendo `503 Service Unavailable` si algún servicio externo está inaccesible.

### 3.2. API REST del Servicio Externo PlasSB (`http://localhost:8081/api/plassb`)

- **Tecnología:** Spring Boot 3.3.5 + JPA + H2 en disco (`jdbc:h2:file:./data/plassbdb`).
- **Swagger UI:** `http://localhost:8081/swagger-ui/index.html`

| Operación | HTTP | Ruta | Parámetros / Cuerpo | Retorno | Códigos HTTP |
|---|---|---|---|---|---|
| `consultarCapacidad` | `GET` | `/api/plassb/capacidad` | Query: `fecha` (`yyyy-MM-dd`) | `CapacidadPlasSBDTO` | `200`, `400` |
| `listarCapacidades` | `GET` | `/api/plassb/capacidades` | Ninguno | `List<CapacidadPlasSBDTO>` | `200` |
| `registrarAsignacion` | `POST` | `/api/plassb/asignaciones` | Body: `NotificacionAsignacionDTO (fecha, totalContenedores, toneladasEstimadas)` | `ConfirmacionAsignacionDTO` | `201`, `400` |
| `listarNotificaciones` | `GET` | `/api/plassb/asignaciones` | Ninguno | `List<ConfirmacionAsignacionDTO>` | `200` |

- **Ejemplo `GET /api/plassb/capacidad?fecha=2026-12-02` (`200 OK`):**
  ```json
  {
    "fecha": "2026-12-02",
    "toneladasMaximas": 1.5,
    "toneladasDisponibles": 1.4275
  }
  ```
- **Ejemplo `POST /api/plassb/asignaciones` (`201 Created`):**
  - Petición: `{"fecha": "2026-12-02", "totalContenedores": 2, "toneladasEstimadas": 0.0725}`
  - Respuesta: `{"idNotificacion": 1, "fecha": "2026-12-02", "totalContenedores": 2, "toneladasEstimadas": 0.0725, "toneladasDisponiblesRestantes": 1.4275, "fechaRecepcion": "2026-12-02T19:54:29.91362"}`
  - Error `400 Bad Request` (`ErrorDTO`): cuando la fecha no tiene registro en H2 o `toneladasEstimadas > toneladasDisponibles`.

### 3.3. Protocolo Socket TCP del Servicio Externo ContSocket (`localhost:9090`)

- **Tecnología:** `ServerSocket` multihilo en Java 17 con almacenamiento concurrente en memoria (`ConcurrentHashMap` + `CopyOnWriteArrayList`), puerto configurable en `config.properties` (`contsocket.port=9090`).
- **Formato:** mensajes textuales orientados a línea (`\n`), codificación `UTF-8`, separador `;` y decimales en `Locale.US` (punto decimal `.`).

| Operación | Petición (Cliente → Servidor) | Respuesta OK | Respuestas Error |
|---|---|---|---|
| Consultar capacidad | `CONSULTAR_CAPACIDAD;<YYYY-MM-DD>` | `OK;<toneladasDisponibles>` | `ERROR;FECHA_NO_DISPONIBLE;<detalle>`<br>`ERROR;PETICION_INVALIDA;<detalle>` |
| Notificar asignación | `NOTIFICAR_ASIGNACION;<YYYY-MM-DD>;<totalContenedores>;<toneladasEstimadas>` | `OK;<toneladasDisponiblesRestantes>` | `ERROR;CAPACIDAD_INSUFICIENTE;<detalle>`<br>`ERROR;FECHA_NO_DISPONIBLE;<detalle>`<br>`ERROR;PETICION_INVALIDA;<detalle>` |

- **Ejemplos de intercambio:**
  - `CONSULTAR_CAPACIDAD;2026-12-03` → `OK;2.00000`
  - `NOTIFICAR_ASIGNACION;2026-12-03;1;0.07250` → `OK;1.92750`
  - `NOTIFICAR_ASIGNACION;2026-12-02;1;0.09600` (solo hay `0.04` t) → `ERROR;CAPACIDAD_INSUFICIENTE;Capacidad disponible insuficiente en ContSocket Ltd. para el día 2026-12-02: se necesitan 0.0960 t y solo hay 0.0400 t disponibles`

---

## 4. Diagramas UML

### 4.1. Diagramas de Clases

#### Servidor Ecoembes (`com.ecoembes`)
![Diagrama de Clases - Servidor Ecoembes](docs/diagramas/ecoembes.png)

#### Servicio Externo PlasSB (`com.plassb`)
![Diagrama de Clases - Servidor PlasSB](docs/diagramas/plassb.png)

#### Servicio Externo ContSocket (`com.contsocket`)
![Diagrama de Clases - Servidor ContSocket](docs/diagramas/consocket.png)

### 4.2. Diagrama de Secuencia Detallado: Consulta de Capacidad de las Plantas de Reciclaje
![Diagrama de Secuencia - Consulta de Capacidad de Plantas](docs/diagramas/Consulta%20Capacidad%20Plantas.png)

---

## 5. Instalación, Ejecución y Datos de Prueba

### 5.1. Requisitos e Importación en Eclipse (o terminal)
- **Java JDK 17** o **JDK 21** (nota: si en el sistema `JAVA_HOME` apunta a JDK 27, configurar JDK 21 en **Window > Preferences > Gradle > Java home** antes de hacer **Gradle > Refresh Gradle Project**, ya que Gradle 9.1 soporta hasta Java 25).
- Importar cada una de las 3 carpetas (`servidor-contsocket`, `servidor-plassb`, `servidor-ecoembes`) en Eclipse mediante **File > Import... > Gradle > Existing Gradle Project**.

### 5.2. Orden de Arranque de los 3 Servidores

1. **Servidor ContSocket (`9090`):**
   - Eclipse: clic derecho en `ContSocketApplication.java` > **Run As > Java Application**.
   - Terminal: `cd servidor-contsocket && .\gradlew.bat run`
2. **Servidor PlasSB (`8081`):**
   - Eclipse: desde **Boot Dashboard** (Spring Tools) o `PlasSBApplication.java` > **Run As > Spring Boot App**.
   - Terminal: `cd servidor-plassb && .\gradlew.bat bootRun`
3. **Servidor Ecoembes (`8080`):**
   - Eclipse: desde **Boot Dashboard** o `EcoembesApplication.java` > **Run As > Spring Boot App**.
   - Terminal: `cd servidor-ecoembes && .\gradlew.bat bootRun`

### 5.3. Pruebas Unitarias y de Integración (`clean test`)
```powershell
cd servidor-contsocket && .\gradlew.bat clean test
cd ..\servidor-plassb && .\gradlew.bat clean test
cd ..\servidor-ecoembes && .\gradlew.bat clean test
```
Los 3 proyectos compilan con `-Xlint:all` y **0 warnings**.

### 5.4. Datos Semilla Precargados

- **Personal (`personal_ecoembes`):** `ian.anaya@ecoembes.com`, `xabier.diaz@ecoembes.com`, `iker.diaz@ecoembes.com`, `inigo.fernandez@ecoembes.com` (contraseña para todos: `ecoembes123`).
- **Contenedores (`contenedores`):** `CONT-001` a `CONT-009` en códigos postales `48001`–`48004` con histórico de 8 días.
- **Plantas (`plantas_reciclaje` + servicios externos, horizonte 10 días):**
  - `PLASSB`: `1,50 t` diarias (día `hoy + 1`: `0,02 t` para pruebas de error `400`).
  - `CONTSOCKET`: `2,00 t` diarias (día `hoy`: `0,04 t` para pruebas de error `400`).

---

## 6. Validación del Prototipo 2 en Swagger UI

| # | Servidor | Operación | Entrada principal | HTTP | Captura |
|---|---|---|---|---|---|
| 01 | Ecoembes | `POST /api/auth/login` | `ian.anaya@ecoembes.com` / `ecoembes123` | `200` | `docs/capturas/01_login_ok.png` |
| 02 | Ecoembes | `POST /api/auth/login` | Contraseña incorrecta | `401` | `docs/capturas/02_login_error_401.png` |
| 03 | Ecoembes | `GET /api/contenedores` | Solo `token` | `200` | `docs/capturas/03_get_contenedores_ok.png` |
| 04 | Ecoembes | `GET /api/contenedores` | `codigoPostal=48001`, `fecha=2026-12-02` | `200` | `docs/capturas/04_get_contenedores_zona_ok.png` |
| 05 | Ecoembes | `POST /api/contenedores` | `CONT-010`, CP `48009`, `0.125 t` | `201` | `docs/capturas/05_create_contenedor_ok.png` |
| 06 | Ecoembes | `POST /api/contenedores` | `CONT-001` duplicado | `400` | `docs/capturas/06_create_contenedor_duplicado_400.png` |
| 07 | Ecoembes | `GET /api/contenedores/{id}/uso` | `CONT-001`, `2026-11-25` a `2026-12-02` | `200` | `docs/capturas/07_get_uso_contenedor_ok.png` |
| 08 | Ecoembes | `GET /api/contenedores/{id}/uso` | Fechas invertidas (`fechaInicio > fechaFin`) | `400` | `docs/capturas/08_get_uso_contenedor_fechas_invalidas_400.png` |
| 09 | Ecoembes | `PUT /api/contenedores/{id}/estado` | `CONT-010`, `0.08 t` → `NARANJA` | `200` | `docs/capturas/09_update_estado_contenedor_ok.png` |
| 10 | Ecoembes | `GET /api/plantas` | `token` | `200` | `docs/capturas/10_get_plantas_ok.png` |
| 11 | Ecoembes | `GET /api/plantas/{id}/capacidad` | `PLASSB`, `2026-12-02` (`1.5 t`) | `200` | `docs/capturas/11_get_capacidad_plassb_ok.png` |
| 12 | Ecoembes | `GET /api/plantas/{id}/capacidad` | `CONTSOCKET`, `2026-12-03` (`2.0 t`) | `200` | `docs/capturas/12_get_capacidad_contsocket_ok.png` |
| 13 | Ecoembes | `POST /api/asignaciones` | `PLASSB`, `["CONT-006"]`, `2026-12-04` (`ASIG-003`) | `201` | `docs/capturas/13_create_asignacion_plassb_ok.png` |
| 14 | Ecoembes | `GET /api/plantas/{id}/capacidad` | `PLASSB`, `2026-12-02` tras `ASIG-001` (`1.4275 t`) | `200` | `docs/capturas/14_get_capacidad_plassb_tras_asignacion_ok.png` |
| 15 | Ecoembes | `POST /api/asignaciones` | `CONTSOCKET`, `["CONT-002"]`, `2026-12-03` (`ASIG-002`) | `201` | `docs/capturas/15_create_asignacion_contsocket_ok.png` |
| 16 | Ecoembes | `GET /api/plantas/{id}/capacidad` | `CONTSOCKET`, `2026-12-03` tras `ASIG-002` (`1.9275 t`) | `200` | `docs/capturas/16_get_capacidad_contsocket_tras_asignacion_ok.png` |
| 17 | Ecoembes | `POST /api/asignaciones` | `PLASSB`, `["CONT-003"]`, `2026-12-03` (`0.0960 > 0.0200`) | `400` | `docs/capturas/17_create_asignacion_plassb_capacidad_excedida_400.png` |
| 18 | Ecoembes | `POST /api/asignaciones` | `CONTSOCKET`, `["CONT-003"]`, `2026-12-02` (`0.0960 > 0.0400`) | `400` | `docs/capturas/18_create_asignacion_contsocket_capacidad_excedida_400.png` |
| 19 | Ecoembes | `POST /api/auth/logout` | `token` activo | `204` | `docs/capturas/19_logout_ok.png` |
| 20 | Ecoembes | `GET /api/plantas` | `token` tras `logout` | `401` | `docs/capturas/20_llamada_tras_logout_401.png` |
| 21 | PlasSB | `GET /api/plassb/capacidad` | `fecha=2026-12-02` (`1.4275 t`) | `200` | `docs/capturas/21_plassb_get_capacidad_ok.png` |
| 22 | PlasSB | `GET /api/plassb/asignaciones` | Notificación persistida en H2 (`id=1`) | `200` | `docs/capturas/22_plassb_get_asignaciones_ok.png` |
| 23 | PlasSB | `GET /api/plassb/capacidades` | Listado completo (10 días) | `200` | `docs/capturas/23_plassb_get_capacidades_ok.png` |

### Evidencias de Validación (Capturas Swagger UI)

#### Captura 01: Login correcto (`200 OK`)
![01 Login OK](docs/capturas/01_login_ok.png)

#### Captura 02: Login con contraseña incorrecta (`401 Unauthorized`)
![02 Login Error 401](docs/capturas/02_login_error_401.png)

#### Captura 03: Listado general de contenedores (`200 OK`)
![03 Listar contenedores](docs/capturas/03_get_contenedores_ok.png)

#### Captura 04: Contenedores filtrados por zona y fecha (`200 OK`)
![04 Contenedores por zona](docs/capturas/04_get_contenedores_zona_ok.png)

#### Captura 05: Creación de nuevo contenedor `CONT-010` (`201 Created`)
![05 Crear contenedor](docs/capturas/05_create_contenedor_ok.png)

#### Captura 06: Error al crear contenedor duplicado (`400 Bad Request`)
![06 Error contenedor duplicado](docs/capturas/06_create_contenedor_duplicado_400.png)

#### Captura 07: Consulta del histórico de uso entre fechas (`200 OK`)
![07 Uso contenedor OK](docs/capturas/07_get_uso_contenedor_ok.png)

#### Captura 08: Consulta de uso con fechas invertidas (`400 Bad Request`)
![08 Uso contenedor fechas inválidas](docs/capturas/08_get_uso_contenedor_fechas_invalidas_400.png)

#### Captura 09: Actualización diaria del estado del contenedor (`200 OK`)
![09 Actualizar estado contenedor](docs/capturas/09_update_estado_contenedor_ok.png)

#### Captura 10: Listado de plantas de reciclaje (`200 OK`)
![10 Listar plantas](docs/capturas/10_get_plantas_ok.png)

#### Captura 11: Capacidad disponible en PlasSB vía REST (`200 OK`)
![11 Capacidad PlasSB](docs/capturas/11_get_capacidad_plassb_ok.png)

#### Captura 12: Capacidad disponible en ContSocket vía Socket TCP (`200 OK`)
![12 Capacidad ContSocket](docs/capturas/12_get_capacidad_contsocket_ok.png)

#### Captura 13: Asignación válida en PlasSB (`201 Created`)
![13 Asignación PlasSB OK](docs/capturas/13_create_asignacion_plassb_ok.png)

#### Captura 14: Reducción de capacidad verificada en PlasSB (`200 OK`)
![14 Capacidad PlasSB tras asignación](docs/capturas/14_get_capacidad_plassb_tras_asignacion_ok.png)

#### Captura 15: Asignación válida en ContSocket (`201 Created`)
![15 Asignación ContSocket OK](docs/capturas/15_create_asignacion_contsocket_ok.png)

#### Captura 16: Reducción de capacidad verificada en ContSocket (`200 OK`)
![16 Capacidad ContSocket tras asignación](docs/capturas/16_get_capacidad_contsocket_tras_asignacion_ok.png)

#### Captura 17: Error de capacidad insuficiente en PlasSB (`400 Bad Request`)
![17 Error capacidad PlasSB](docs/capturas/17_create_asignacion_plassb_capacidad_excedida_400.png)

#### Captura 18: Error de capacidad insuficiente en ContSocket (`400 Bad Request`)
![18 Error capacidad ContSocket](docs/capturas/18_create_asignacion_contsocket_capacidad_excedida_400.png)

#### Captura 19: Cierre de sesión (`204 No Content`)
![19 Logout OK](docs/capturas/19_logout_ok.png)

#### Captura 20: Petición rechazada tras cerrar sesión (`401 Unauthorized`)
![20 Llamada tras logout 401](docs/capturas/20_llamada_tras_logout_401.png)

#### Captura 21: Consulta directa de capacidad en Swagger de PlasSB (`200 OK`)
![21 PlasSB capacidad](docs/capturas/21_plassb_get_capacidad_ok.png)

#### Captura 22: Notificación persistida en H2 de PlasSB (`200 OK`)
![22 PlasSB asignaciones](docs/capturas/22_plassb_get_asignaciones_ok.png)

#### Captura 23: Listado de capacidades persistidas en PlasSB (`200 OK`)
![23 PlasSB capacidades](docs/capturas/23_plassb_get_capacidades_ok.png)

---

## 7. Reflexión acerca del Uso de IA Generativa

- **Asignatura:** Diseño de Software (Universidad de Deusto)
- **Equipo:** `DS-05`
- **Recurso de referencia:** https://www.petraai.org

### 7.1. Herramientas y tareas concretas

| Herramienta | Tareas concretas en el Prototipo 2 |
|---|---|
| **Antigravity / Gemini (asistente en el entorno de desarrollo)** | Análisis comparativo entre Prototipo 1 y requisitos del Prototipo 2; estructuración de los 3 proyectos Gradle independientes; migración del modelo de dominio a JPA + H2 (`@Entity` y DAOs `JpaRepository`); implementación de `PasarelaPlasSB`, `PasarelaContSocket` y `FactoriaPasarelasPlanta`; generación de tests JUnit 5 y verificación end-to-end contra Swagger UI. |
| **ChatGPT / Claude (contraste de diseño)** | Revisión de alternativas de protocolo textual para Sockets TCP (`ContSocket`) y contraste de decisiones sobre desacoplamiento entre *AppService*, *Service Gateway* y *Factory*. |

### 7.2. Aportaciones positivas

- **Agilidad en la arquitectura multi-proyecto y migración a JPA:** permitió levantar rápidamente los 3 proyectos con configuración homogénea (`Java 17`, `-Xlint:all`, H2 en disco y Swagger UI), reduciendo tiempo en código repetitivo de DAOs, DTOs y manejadores globales de excepciones.
- **Refuerzo de la separación de responsabilidades:** facilitó limpiar `PlantaReciclaje` para trasladar las capacidades diarias a los servicios externos reales y verificar que `ServicioPlantas` y `ServicioAsignaciones` permanecen completamente agnósticos al protocolo externo.
- **Detección temprana de fallos y pruebas automatizadas:** ayudó a detectar avisos del compilador (`this-escape` en `Contenedor`) y a probar sistemáticamente los 23 escenarios reales en Swagger UI y persistencia tras reinicio.

### 7.3. Aspectos críticos

- **Antigravity / Gemini:** en ocasiones la IA tiende a proponer configuraciones o automatismos no pedidos (por ejemplo, mantener registros en memoria o añadir dependencias extra) si no se supervisan estrictamente las reglas del checklist del enunciado. Asimismo, en JPA/Hibernate, copiar la lógica en memoria de `Contenedor.historial` habría provocado conflictos de unicidad en el `flush()` si el equipo no hubiera revisado el ciclo de vida de las entidades (`managed` vs `detached` en `PersonalEcoembes` y actualización *in-place*).
- **ChatGPT / Claude:** en protocolos por Sockets TCP las propuestas iniciales suelen omitir detalles críticos de entorno como `Locale.US` para los decimales (en Windows en español el punto/coma decimal rompe el parseo), timeouts de socket o cierres abruptos de H2 (`WRITE_DELAY=0`). Además, ninguna herramienta genera directamente archivos binarios de Visual Paradigm, por lo que el equipo tuvo que ejecutar *Instant Reverse* y validar los diagramas UML manualmente.

### 7.4. Motivaciones

Recurrimos a estas herramientas para acelerar la creación del esqueleto de los 3 proyectos, contrastar alternativas de diseño distribuido (REST + Sockets + JPA/H2) y automatizar baterías de prueba exhaustivas. De este modo, el equipo pudo centrar el esfuerzo en comprender y validar los patrones DAO, *Service Gateway* y *Factory*, asegurar la coherencia entre código y diagramas UML en Visual Paradigm y comprobar la persistencia real del sistema completo.
