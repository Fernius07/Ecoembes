# Proyecto Ecoembes — Prototipo 2

Sistema distribuido para la gestión inteligente del reciclaje de envases desarrollado en la asignatura **Diseño de Software** (Facultad de Ingeniería — Universidad de Deusto).

- **Equipo:** `DS-05`
- **Integrantes:** Ian Anaya Abascal, Xabier Diaz Garcia, Iker Diaz Lazaro, Iñigo Fernandez Garcia

---

## 1. Descripción del Proyecto

**Ecoembes** gestiona el ciclo completo de recogida selectiva de envases: desde los contenedores equipados con sensores **RecycloBin UltraEye** (que informan diariamente de las toneladas acumuladas y su nivel de llenado) hasta la asignación de contenedores a plantas de reciclaje externas (**PlasSB Ltd.** y **ContSocket Ltd.**), cada una con su propia tecnología y su propia capacidad diaria disponible con 10 días de antelación.

En este **Prototipo 2**, el sistema se organiza en **3 proyectos Gradle independientes** que se comunican entre sí en tiempo real:

| Proyecto | Tecnología | Puerto | Persistencia | Función principal |
|---|---|---|---|---|
| [`servidor-ecoembes`](servidor-ecoembes/) | Spring Boot 3.3.5 + Spring Data JPA + Swagger UI | `8080` | H2 en disco (`./data/ecoembesdb`) + sesiones en memoria | Servidor central: autenticación, contenedores, histórico, auditoría y asignaciones a plantas. |
| [`servidor-plassb`](servidor-plassb/) | Spring Boot 3.3.5 + Spring Data JPA + Swagger UI | `8081` | H2 en disco (`./data/plassbdb`) | Servicio externo de la planta **PlasSB Ltd.** expuesto mediante API REST. |
| [`servidor-contsocket`](servidor-contsocket/) | Java 21 (`ServerSocket` TCP multihilo) | `9090` | En memoria (`ConcurrentHashMap` + lista concurrente) | Servicio externo de la planta **ContSocket Ltd.** mediante protocolo textual por Sockets TCP. |

### Arquitectura y Patrones Aplicados en `servidor-ecoembes`
- **Patrón Fachada (`com.ecoembes.fachada.EcoembesController`):** único punto de entrada REST bajo `/api`.
- **Patrón Servicio de Aplicación (`com.ecoembes.servicio.*`):** encapsula la lógica de negocio (`ServicioAutenticacion`, `ServicioContenedores`, `ServicioPlantas`, `ServicioAsignaciones`). Los servicios son **agnósticos** al protocolo de cada planta externa.
- **Patrón DAO (`com.ecoembes.dao.*` y `com.plassb.dao.*`):** interfaces sobre Spring Data `JpaRepository` para persistir entidades en bases de datos **H2 en disco** sin perder datos al reiniciar.
- **Patrón Gestión de Estado (`com.ecoembes.estado.EstadoServidor`):** mantiene los tokens de sesión activos en memoria (`ConcurrentHashMap`) para evitar accesos repetidos a base de datos.
- **Patrón Service Gateway (`com.ecoembes.externo.PasarelaPlanta`):** interfaz común implementada por `PasarelaPlasSB` (cliente REST con `RestTemplate`) y `PasarelaContSocket` (cliente TCP Socket).
- **Patrón Factoría (`com.ecoembes.externo.FactoriaPasarelasPlanta`):** concentra el único `switch` de selección de pasarela y lee los hosts y puertos desde `servidor-ecoembes/src/main/resources/application.properties`.
- **Patrón DTO y Ensamblador (`com.ecoembes.dto.*`, `EnsambladorDTO`):** desacopla las entidades JPA del contrato JSON del API.

---

## 2. Qué se Necesita (Requisitos Previos)

Antes de descargar e importar el proyecto, asegúrate de contar con lo siguiente:

1. **Java JDK 21 o JDK 25** (Eclipse Adoptium / Temurin o equivalente).
   - Los 3 proyectos están configurados con `JavaVersion.VERSION_21` (`options.release = 21`) y **Gradle Wrapper 9.1.0**, por lo que compilan y se ejecutan correctamente tanto con **JDK 21** como con **JDK 25**.
   - **Importante:** Gradle 9.1.0 **no soporta JDK 27 o superior** (provoca el error `Unsupported class file major version 71`). Si tienes instalado JDK 27+, configura JDK 21 o 25 siguiendo la sección siguiente.
2. **Eclipse IDE** (recomendado con **Spring Tools / STS** y **Buildship Gradle**, incluidos en *Eclipse IDE for Enterprise Java and Web Developers* o instalables desde *Eclipse Marketplace*).
   - *(Opcional)* Si prefieres ejecutarlo todo desde terminal, no necesitas Eclipse: basta con el propio wrapper `gradlew.bat` / `./gradlew` incluido en cada proyecto.
3. **Puertos libres en local:** `8080` (`servidor-ecoembes`), `8081` (`servidor-plassb`) y `9090` (`servidor-contsocket`).
   - Si tenías arrancado el **Prototipo 1** en el puerto `8080`, páralo antes de iniciar `servidor-ecoembes`.
4. **Navegador web** para probar la interfaz **Swagger UI** y consultar las consolas de **H2**.
5. **Conexión a Internet la primera vez** que compiles o sincronices Gradle, para descargar las dependencias de Maven Central.

---

## 3. Cómo Configurar el JDK (21 o 25)

### 3.1. En el Sistema Operativo (para terminal y herramientas externas)

- **Windows (PowerShell):**
  Comprueba qué versión está activa ejecutando `java -version`. Si no es 21 ni 25, apunta `JAVA_HOME` a tu carpeta del JDK 21 o 25 (por ejemplo en la sesión actual o en *Variables de entorno del sistema*):
  ```powershell
  # Ejemplo temporal en la sesión actual de PowerShell:
  $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
  $env:Path = "$env:JAVA_HOME\bin;$env:Path"
  java -version
  ```
- **macOS / Linux:**
  ```bash
  export JAVA_HOME=/ruta/a/tu/jdk-21   # o jdk-25
  export PATH="$JAVA_HOME/bin:$PATH"
  java -version
  ```

### 3.2. En Eclipse (JRE instalado + Gradle / Buildship)

Aunque tu sistema tenga varias versiones de Java instaladas, Eclipse usa dos configuraciones independientes que conviene dejar apuntando al **JDK 21 o JDK 25**:

1. **Configurar el JDK de compilación/ejecución en Eclipse:**
   - Ve a **Window > Preferences > Java > Installed JREs**.
   - Si no aparece tu JDK 21 o JDK 25, pulsa **Add... > Standard VM > Next**, selecciona la carpeta raíz del JDK en **JRE home** y pulsa **Finish**.
   - **Marca la casilla** de tu **JDK 21 o 25** (no dejes marcado un JRE interno de Eclipse ni un JDK 27+) y pulsa **Apply**.
2. **Configurar el JDK que usa Gradle (Buildship) en Eclipse:**
   - En la misma ventana de preferencias, ve a **Gradle** (en el menú izquierdo).
   - En **Java home**, selecciona o pega la ruta raíz de tu **JDK 21 o JDK 25** (por ejemplo: `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`).
   - Pulsa **Apply and Close**.
   - *(Si en un proyecto concreto ya importado quieres forzarlo manualmente: clic derecho en el proyecto > **Properties > Gradle** > marca **Override workspace settings** > indica la ruta en **Java home** > **Apply and Close**)*.

---

## 4. Guía Paso a Paso: Descargar, Importar, Ejecutar y Probar

### Paso 1: Descargar el Proyecto

- **Opción A — Descarga directa en ZIP (recomendada para entrega/revisión rápida):**
  1. En GitHub pulsa el botón verde **`<> Code`** > **`Download ZIP`**.
  2. Descomprime el archivo en una carpeta local sin caracteres especiales en la ruta (por ejemplo `C:\Users\<tu_usuario>\Documents\Ecoembes-main`).
- **Opción B — Clonar con Git:**
  ```bash
  git clone https://github.com/Fernius07/Ecoembes.git
  ```
  *(Nota para redes universitarias/corporativas en Windows: si `git clone` falla por certificado raíz no confiable, ejecuta `git -c http.sslBackend=openssl clone https://github.com/Fernius07/Ecoembes.git`).*

Dentro de la carpeta descargada verás los 3 proyectos independientes: `servidor-contsocket`, `servidor-plassb` y `servidor-ecoembes`.

---

### Paso 2: Importar los 3 Proyectos en Eclipse

Debes importar **cada una de las 3 carpetas como un proyecto Gradle independiente** (no la carpeta raíz padre):

1. Abre Eclipse y ve a **File > Import... > Gradle > Existing Gradle Project > Next**.
2. En **Project root directory**, pulsa **Browse...** y selecciona la carpeta `servidor-contsocket`. Pulsa **Finish**.
3. Repite exactamente el mismo proceso para:
   - `servidor-plassb`
   - `servidor-ecoembes`
4. Si tras importar algún proyecto aparece con una **X roja** o sin la **`J`** de proyecto Java:
   - Revisa la sección **3.2** (que **Gradle > Java home** apunte a JDK 21 o 25).
   - Selecciona los 3 proyectos en el *Package Explorer*, haz clic derecho > **Gradle > Refresh Gradle Project**.
5. Una vez sincronizados, verás la **`J`** en los 3 proyectos y la etiqueta **`[boot]`** en `servidor-plassb` y `servidor-ecoembes`.

---

### Paso 3: Ejecutar los 3 Servidores (en Orden)

Para que el sistema completo funcione, **los 3 servidores deben estar arrancados a la vez**. Conviene iniciar primero los dos servicios externos (`ContSocket` y `PlasSB`) y por último `Ecoembes`:

#### Opción A — Desde Eclipse
1. **`1º` `servidor-contsocket` (puerto TCP `9090`):**
   - *Nota:* `servidor-contsocket` es una aplicación Java estándar con `ServerSocket` (no usa Spring Boot), por lo que **no aparece en Boot Dashboard**.
   - En *Package Explorer*, despliega `servidor-contsocket > src/main/java > com.contsocket`.
   - Haz clic derecho sobre `ContSocketApplication.java` > **Run As > Java Application**.
   - Comprueba en la consola que aparece:
     `[ContSocket Ltd.] Servidor TCP escuchando en el puerto 9090`
2. **`2º` `servidor-plassb` (puerto HTTP `8081`):**
   - En **Boot Dashboard** (*Window > Show View > Other... > Spring > Boot Dashboard*), despliega `local`, clic derecho en **`servidor-plassb`** > **(Re)start** (o clic derecho en `PlasSBApplication.java` > **Run As > Spring Boot App / Java Application**).
   - Espera a ver en consola `Started PlasSBApplication` e `Inicialización de PlasSB completada`.
3. **`3º` `servidor-ecoembes` (puerto HTTP `8080`):**
   - En **Boot Dashboard**, clic derecho en **`servidor-ecoembes`** > **(Re)start** (o clic derecho en `EcoembesApplication.java` > **Run As > Spring Boot App / Java Application**).
   - Espera a ver en consola `Started EcoembesApplication` e `Inicialización del Servidor Ecoembes completada`.

> **Truco en Eclipse:** en la pestaña **Console**, usa el icono del monitor (**Display Selected Console**, arriba a la derecha) para alternar entre las 3 consolas y ver en directo cómo llegan las peticiones a `PlasSB` y `ContSocket`.

#### Opción B — Desde Línea de Comandos (Terminal)
Abre **3 terminales** (una por servidor) con `JAVA_HOME` apuntando a JDK 21 o 25:

- **Terminal 1 (ContSocket):**
  ```powershell
  cd servidor-contsocket
  .\gradlew.bat run          # En macOS/Linux: ./gradlew run
  ```
- **Terminal 2 (PlasSB):**
  ```powershell
  cd servidor-plassb
  .\gradlew.bat bootRun      # En macOS/Linux: ./gradlew bootRun
  ```
- **Terminal 3 (Ecoembes):**
  ```powershell
  cd servidor-ecoembes
  .\gradlew.bat bootRun      # En macOS/Linux: ./gradlew bootRun
  ```

---

### Paso 4: Probar el Proyecto

#### 4.1. Datos Precargados de Prueba
Al arrancar por primera vez se cargan automáticamente los siguientes datos:

- **Personal de Ecoembes (contraseña común: `ecoembes123`):**
  - `ian.anaya@ecoembes.com`
  - `xabier.diaz@ecoembes.com`
  - `iker.diaz@ecoembes.com`
  - `inigo.fernandez@ecoembes.com`
- **Contenedores iniciales (`CONT-001` a `CONT-009`):** repartidos en códigos postales `48001`–`48004` (por ejemplo `CONT-001` = `0.0325 t` `VERDE`, `CONT-002` = `0.0725 t` `NARANJA`, `CONT-003` = `0.0960 t` `ROJO`, `CONT-004` = `0.0400 t` `VERDE`) con histórico de los últimos 8 días.
- **Plantas de reciclaje (disponibilidad para hoy y los próximos 10 días):**
  - `PLASSB` (*PlasSB Ltd.*): `1.50 t` diarias, excepto **mañana (`hoy + 1`)** que tiene **`0.02 t`** para poder probar errores `400` de capacidad insuficiente.
  - `CONTSOCKET` (*ContSocket Ltd.*): `2.00 t` diarias, excepto **hoy** que tiene **`0.04 t`** para poder probar errores `400` de capacidad insuficiente.

#### 4.2. Recorrido de Pruebas en Swagger UI

1. Abre **Swagger UI de Ecoembes**: http://localhost:8080/swagger-ui/index.html
2. **Login (`POST /api/auth/login`):**
   - Envía `{"email": "ian.anaya@ecoembes.com", "contrasena": "ecoembes123"}` → obtendrás **`200 OK`** con un `token`. **Copia ese `token`**.
   - Prueba también una contraseña incorrecta → **`401 Unauthorized`**.
3. **Gestión de contenedores (pegando tu `token`):**
   - `GET /api/contenedores` (sin `codigoPostal` ni `fecha`) → lista todos los contenedores (`200 OK`).
   - `GET /api/contenedores` con `codigoPostal=48001` y `fecha=<hoy>` → filtra los de esa zona (`200 OK`).
   - `POST /api/contenedores` → crea por ejemplo `CONT-010` (`201 Created`). Si repites `CONT-001` → **`400 Bad Request`**.
   - `PUT /api/contenedores/CONT-010/estado` con `{"toneladas": 0.08, "nivelLlenado": null}` → calcula automáticamente `NARANJA` (`200 OK`).
   - `GET /api/contenedores/CONT-001/uso` entre `<hace 7 días>` y `<hoy>` → devuelve los 8 registros históricos (`200 OK`). Si inviertes las fechas → **`400 Bad Request`**.
4. **Consulta de plantas y capacidades reales (servicios externos):**
   - `GET /api/plantas` → devuelve `PLASSB` y `CONTSOCKET` (`200 OK`).
   - `GET /api/plantas/PLASSB/capacidad` con `fecha=<hoy>` → consulta por HTTP REST a `servidor-plassb` (`1.5 t`).
   - `GET /api/plantas/CONTSOCKET/capacidad` con `fecha=<mañana>` → consulta por Socket TCP a `servidor-contsocket` (`2.0 t`).
5. **Asignaciones a plantas y descuento real:**
   - `POST /api/asignaciones` con `{"idPlanta": "PLASSB", "idsContenedores": ["CONT-001", "CONT-004"], "fecha": "<hoy>"}` → **`201 Created`**.
     - Verifica con `GET /api/plantas/PLASSB/capacidad?fecha=<hoy>` que ha bajado a `1.4275 t`, y que `CONT-001` y `CONT-004` se han vaciado a `0.0 t` (`VERDE`) por ser asignación para hoy.
   - `POST /api/asignaciones` con `{"idPlanta": "CONTSOCKET", "idsContenedores": ["CONT-002"], "fecha": "<mañana>"}` → **`201 Created`**.
     - Verifica en la consola de `ContSocket` el mensaje de asignación recibida y que su capacidad para mañana bajó a `1.9275 t`.
   - **Pruebas de capacidad insuficiente (`400 Bad Request`):**
     - Intenta asignar `CONT-003` (`0.096 t`) a `PLASSB` para `<mañana>` (`0.02 t` disponibles) → **`400`**.
     - Intenta asignar `CONT-003` a `CONTSOCKET` para `<hoy>` (`0.04 t` disponibles) → **`400`**.
6. **Comprobación en Swagger UI de PlasSB:** http://localhost:8081/swagger-ui/index.html
   - Ejecuta `GET /api/plassb/capacidades` y `GET /api/plassb/asignaciones` para ver las capacidades descontadas y las notificaciones persistidas en la base de datos H2 de PlasSB.
7. **Logout (`POST /api/auth/logout`):**
   - Cierra sesión con tu `token` → **`204 No Content`**. Cualquier llamada posterior con ese token devolverá **`401 Unauthorized`**.

#### 4.3. Inspeccionar las Bases de Datos H2 y Probar la Persistencia tras Reinicio

- **Consola H2 de Ecoembes:** http://localhost:8080/h2-console
  - *JDBC URL:* `jdbc:h2:file:./data/ecoembesdb;WRITE_DELAY=0` | *User Name:* `sa` | *Password:* *(vacío)*
- **Consola H2 de PlasSB:** http://localhost:8081/h2-console
  - *JDBC URL:* `jdbc:h2:file:./data/plassbdb;WRITE_DELAY=0` | *User Name:* `sa` | *Password:* *(vacío)*
- **Prueba de persistencia al reiniciar:** detén `servidor-ecoembes` y `servidor-plassb`, vuélvelos a arrancar, haz `login` de nuevo y comprueba que `CONT-010`, las asignaciones creadas y la capacidad reducida en `PLASSB` siguen intactas en disco (las bases se guardan en las carpetas `./data/` de cada proyecto; si alguna vez quieres resetear los datos de prueba desde cero, detén ambos servidores y borra sus carpetas `data/`).

#### 4.4. Ejecutar los Tests Automatizados (JUnit 5)

- **Desde Eclipse:** clic derecho sobre cada proyecto (`servidor-contsocket`, `servidor-plassb`, `servidor-ecoembes`) > **Run As > JUnit Test**.
- **Desde terminal:**
  ```powershell
  cd servidor-contsocket && .\gradlew.bat clean test
  cd ..\servidor-plassb && .\gradlew.bat clean test
  cd ..\servidor-ecoembes && .\gradlew.bat clean test
  ```

---

## 5. Diagramas UML

### 5.1. Diagrama de Clases — Servidor Ecoembes (`com.ecoembes`)
![Diagrama de Clases - Servidor Ecoembes](docs/diagramas/ecoembes.png)

### 5.2. Diagrama de Clases — Servicio Externo PlasSB (`com.plassb`)
![Diagrama de Clases - Servidor PlasSB](docs/diagramas/plassb.png)

### 5.3. Diagrama de Clases — Servicio Externo ContSocket (`com.contsocket`)
![Diagrama de Clases - Servidor ContSocket](docs/diagramas/consocket.png)

### 5.4. Diagrama de Secuencia Detallado — Consulta de la Capacidad de las Plantas de Reciclaje
![Diagrama de Secuencia - Consulta de Capacidad de Plantas](docs/diagramas/Consulta%20Capacidad%20Plantas.png)

---

## 6. Evidencias de Validación (`docs/capturas/`)

En la carpeta [`docs/capturas/`](docs/capturas/) se incluyen las **23 capturas de pantalla** de Swagger UI que evidencian todas las operaciones válidas y casos de error (`400` y `401`) sobre Ecoembes (`01`–`20`) y PlasSB (`21`–`23`).
