# Sistema Bancario (banco02) - Aplicación Web ATM & Administración

Aplicación web transaccional desarrollada con **Spring Boot 3**, **Thymeleaf**, **Spring Data JPA** y **Microsoft SQL Server** (corriendo en Docker Desktop), orientada a la simulación de un cajero automático (ATM) y un panel administrativo para la gestión de clientes y cuentas bancarias.

---

## 1. Arquitectura y Tecnologías

- **Lenguaje:** Java 17 / 21 LTS
- **Framework:** Spring Boot 3.4.4
- **Motor de Plantillas:** Thymeleaf (renderizado del lado del servidor)
- **Persistencia / ORM:** Spring Data JPA / Hibernate 6
- **Base de Datos:** Microsoft SQL Server 2025 (Docker Desktop, puerto 1433)
- **Driver JDBC:** `com.microsoft.sqlserver:mssql-jdbc`
- **Herramienta de Construcción:** Maven con Maven Wrapper (`./mvnw` / `mvnw.cmd`)
- **Utilidades:** Lombok
- **Testing Funcional:** Spring Boot Starter Test (JUnit 5, Mockito, AssertJ, Spring MockMvc)

---

## 2. Revisión de Dependencias (`pom.xml`)

### Dependencias Actuales y su Función

| Dependencia | Grupo / Artefacto | Propósito |
|---|---|---|
| **Spring Boot Parent** | `org.springframework.boot:spring-boot-starter-parent` (3.4.4) | Administra versiones compatibles del ecosistema Spring Boot. |
| **Actuator** | `spring-boot-starter-actuator` | Endpoints de monitoreo, métricas y salud del sistema (`/actuator/health`). |
| **Data JPA** | `spring-boot-starter-data-jpa` | Abstracción de acceso a datos con JPA y Hibernate 6 ORM. |
| **Thymeleaf** | `spring-boot-starter-thymeleaf` | Motor de plantillas HTML para la interfaz web del cajero y panel admin. |
| **Web MVC** | `spring-boot-starter-web` | Servidor Tomcat embebido, arquitectura MVC y controladores Web/REST. |
| **DevTools** | `spring-boot-devtools` | Recarga automática durante el ciclo de desarrollo (scope runtime). |
| **SQL Server Driver** | `com.microsoft.sqlserver:mssql-jdbc` | Driver de conexión JDBC a Microsoft SQL Server (scope runtime). |
| **Lombok** | `org.projectlombok:lombok` | Generación automática de getters, setters, constructores y `toString`. |
| **Test Starter** | `spring-boot-starter-test` | Framework de pruebas: JUnit 5, Mockito, AssertJ y **Spring MockMvc**. |

---

## 3. Requisitos Previos y Base de Datos (SQL Server en Docker)

### A. Java Development Kit (JDK 17 o 21)
Verifica que Java esté en tu terminal:
```bash
java -version
```
> **Nota para macOS:** Si la terminal muestra `Unable to locate a Java Runtime`, exporta tu ruta de JDK:
> ```bash
> export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home"
> ```
> *(Puedes agregar esa línea al final de tu archivo `~/.zshrc` para que quede permanente).*

### B. Contenedor Docker de SQL Server
El proyecto se conecta a un contenedor de SQL Server corriendo en Docker Desktop con la siguiente configuración:
- **Host / Puerto:** `localhost:1433`
- **Usuario:** variable de entorno `DB_USERNAME` (por ejemplo `sa`)
- **Contraseña:** variable de entorno `DB_PASSWORD` (no se versiona en el repositorio)
- **Base de Datos:** `banco` (creada en el contenedor `sqlserver`)
- **Parámetros JDBC:** `encrypt=true;trustServerCertificate=true`

Las credenciales se leen solo de variables de entorno. Copia la plantilla y define tus propios valores locales (el archivo `.env` está ignorado por Git):

```bash
cp .env.example .env
# Edita DB_PASSWORD en .env con la contraseña de tu contenedor local
export $(grep -v '^#' .env | xargs)
```

Para verificar que el contenedor está activo:
```bash
docker ps --filter "name=sqlserver"
```

---

## 4. Solución al Error de Maven Wrapper (`./mvnw`) en macOS

Si al ejecutar `./mvnw` recibiste:
```bash
curl: Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip
```

**Causa y Solución:**
1. **Permisos del wrapper:** Asegúrate de que `mvnw` tenga permisos de ejecución:
   ```bash
   chmod +x mvnw
   ```
2. **Variable JAVA_HOME:** El wrapper requiere saber la ruta exacta de la JVM instalada. Ejecuta:
   ```bash
   export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home"
   ```
3. El binario de Apache Maven 3.9.9 ya ha sido descargado y almacenado en `~/.m2/wrapper/dists/`, por lo que `./mvnw` ahora arranca de forma inmediata sin necesidad de volver a descargarlo.

---

## 5. Comandos para Arrancar el Proyecto desde la Raíz

### Modo Desarrollo (Directo con Spring Boot)
- **En macOS / Linux:**
  ```bash
  export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home"
  ./mvnw spring-boot:run
  ```
- **En Windows:**
  ```cmd
  mvnw.cmd spring-boot:run
  ```

### Arrancar Saltando Pruebas (`-DskipTests`)
Si tienes pruebas que no deseas ejecutar durante el inicio:
```bash
./mvnw spring-boot:run -DskipTests
```

### Compilar el Archivo JAR y Correr
```bash
./mvnw clean package -DskipTests
java -jar target/banco02-0.0.1-SNAPSHOT.jar
```

Una vez iniciada, accede en tu navegador a:
- **Cajero Automático (Login):** [http://localhost:8080/cajero/login](http://localhost:8080/cajero/login)
- **Panel Administrativo:** [http://localhost:8080/admin/](http://localhost:8080/admin/)
- **Monitoreo Actuator:** [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

---

## 6. Pruebas Funcionales con Spring MockMvc

Al ser una aplicación web monolítica con controladores **Spring MVC** y vistas **Thymeleaf**, la herramienta correspondiente y estándar es **Spring MockMvc** (`spring-boot-starter-test`).

### ¿Por qué MockMvc?
- Permite probar flujos funcionales completos: peticiones `GET` y `POST`, envío de formularios, sesiones de usuario (`HttpSession`), redirecciones y mensajes flash de error/éxito.
- Se ejecutan en memoria de forma ultrarrápida, conectadas a la base de datos real (SQL Server) con transaccionalidad automática (`@Transactional`), revirtiendo los cambios al finalizar cada prueba.

### Ejecución de Pruebas Funcionales en Consola:
Para correr la suite completa de pruebas:
```bash
./mvnw test
```

Para correr únicamente las pruebas funcionales del cajero:
```bash
./mvnw test -Dtest=CajeroControllerFunctionalTest
```

Para correr las pruebas del módulo admin:
```bash
./mvnw test -Dtest=AdminControllerFunctionalTest
```

### Pruebas Implementadas:
1. **`CajeroControllerFunctionalTest` (9 pruebas funcionales):**
   - Renderizado de pantalla de login (`GET /cajero/login`).
   - Login con cuenta inexistente (valida redirección y mensaje flash).
   - Login con PIN incorrecto (valida conteo de intentos fallidos).
   - Login exitoso (valida creación de sesión y redirección a `/cajero/menu`).
   - Bloqueo de acceso al menú sin sesión previa.
   - Acceso al menú con sesión activa y carga de cuentas del cliente.
   - Consignación funcional de dinero (`POST /cajero/consignar`) y verificación de saldo en BD.
   - Retiro funcional de dinero (`POST /cajero/retiro`) y verificación de saldo en BD.
   - Cierre de sesión (`GET /cajero/logout`) e invalidación de sesión.

2. **`AdminControllerFunctionalTest` (5 pruebas funcionales):**
   - Renderizado del panel de administración (`GET /admin/`).
   - Formulario de creación de cliente (`GET /admin/crear-cliente`).
   - Creación de cliente (`POST /admin/crear-cliente`) y persistencia en BD.
   - Creación de cuenta bancaria (`POST /admin/crear-cuenta`) vinculada al cliente.
   - Desbloqueo de cliente bloqueado (`POST /admin/desbloquear`) con nuevo PIN.

---

## 7. Mapa de Rutas de la Aplicación

### Módulo Cajero Automático (`/cajero`)
| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/cajero/login` | Pantalla de inicio de sesión con número de cuenta y PIN. |
| `POST` | `/cajero/login` | Procesa la autenticación y control de intentos fallidos. |
| `GET` | `/cajero/logout` | Cierra la sesión del cliente e invalida la sesión HTTP. |
| `GET` | `/cajero/menu` | Menú principal del cajero tras autenticarse. |
| `GET` | `/cajero/consultas` | Consulta de saldo de las cuentas del cliente. |
| `GET` | `/cajero/movimientos/{numero}` | Historial de movimientos de una cuenta. |
| `GET` | `/cajero/retiro` | Formulario de retiro de dinero. |
| `POST` | `/cajero/retiro` | Procesa el débito y actualización de saldo. |
| `GET` | `/cajero/consignar` | Formulario de consignación en efectivo. |
| `POST` | `/cajero/consignar` | Procesa la consignación y aumento de saldo. |
| `GET` | `/cajero/transferir` | Formulario de transferencia a otra cuenta. |
| `POST` | `/cajero/transferir` | Procesa transferencia interbancaria entre dos cuentas. |
| `GET` | `/cajero/cambiar-clave` | Formulario de actualización de PIN. |
| `POST` | `/cajero/cambiar-clave` | Valida clave actual y actualiza nuevo PIN. |

### Módulo Administrador (`/admin`)
| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/admin/` o `/admin/index` | Panel principal de administración. |
| `GET` | `/admin/crear-cliente` | Formulario para dar de alta un nuevo cliente. |
| `POST` | `/admin/crear-cliente` | Registro de cliente en base de datos. |
| `GET` | `/admin/crear-cuenta` | Formulario para asociar cuentas de ahorro/corriente a un cliente. |
| `POST` | `/admin/crear-cuenta` | Creación de cuenta bancaria. |
| `GET` | `/admin/desbloquear` | Formulario para restablecer clientes bloqueados por PIN. |
| `POST` | `/admin/desbloquear` | Desbloqueo de cliente y asignación de nuevo PIN. |
