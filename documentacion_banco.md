# PROYECTO — BANCO02 (SISTEMA BANCARIO & CAJERO WEB)
*Documento de análisis, especificación de requisitos y casos de uso (Formato PPI Institucional)*

---

## REGISTRO DE ACTUALIZACIONES

| Fecha | Versión | Descripción de la actualización | Autor |
|---|---|---|---|
| 2026-09-14 | 1.0 | Levantamiento funcional integral, especificación de requisitos FO-ERS, casos de uso y trazabilidad basados en el código real | Equipo de Arquitectura y Testing |

---

## INTRODUCCIÓN

El presente documento establece la especificación funcional y técnica del sistema **Banco02**, una aplicación web transaccional construida sobre **Java 17**, **Spring Boot 3.4.4**, **Thymeleaf**, **Spring Data JPA** y **Microsoft SQL Server**. El sistema resuelve la necesidad de automatizar las operaciones bancarias rutinarias para dos tipos de usuarios: los **clientes**, quienes interactúan a través de una interfaz de cajero automático (ATM web) para consultar saldos, movimientos, consignar, retirar fondos, transferir entre cuentas y gestionar su clave de seguridad; y los **administradores**, encargados del registro de nuevos clientes, la apertura y vinculación de cuentas bancarias y el desbloqueo de usuarios sancionados por exceso de intentos fallidos de PIN.

Actualmente, la aplicación presenta una deuda técnica estructural producto de la ausencia de un control de acceso por roles formalizado, duplicidad en la lógica transaccional y mezcla de responsabilidades de negocio dentro de la capa controladora. Este levantamiento documenta la realidad funcional del código existente, delimita los criterios de aceptación para las pruebas unitarias y funcionales (JUnit 5, Mockito, MockMvc), e identifica con precisión las zonas de ambigüedad arquitectónica que deberán ser refactorizadas en fases posteriores.

---

## 1. CONTEXTO DEL SISTEMA

### 1.1. Nombre de la organización
**Banco02 Financial Services** (Entidad bancaria institucional / académica).

### 1.2. Caracterización de la organización
- **Actividad económica:** Prestación de servicios financieros transaccionales, custodia de depósitos bancarios, transferencias de fondos y gestión de productos financieros (cuentas de ahorros y corrientes).
- **Sector productivo:** Sector terciario — Servicios Financieros y Banca Digital.
- **Áreas de gestión:**
  - *Gestión Transaccional (Cajero / ATM):* Operaciones de débito, crédito, consultas y transferencias.
  - *Gestión de Clientes y Cuentas (Backoffice / Admin):* Alta de usuarios, parametrización de cuentas y administración de bloqueos.
  - *Seguridad y Auditoría:* Control de autenticación por PIN, historial inmutable de movimientos e integridad transaccional.
- **TIC utilizadas:**
  - **Lenguaje:** Java 17 LTS.
  - **Framework Backend:** Spring Boot 3.4.4 (Spring Web MVC, Spring Data JPA).
  - **Motor de Plantillas:** Thymeleaf 3.1.3 (Server-Side Rendering con Bootstrap / CSS).
  - **Persistencia / Base de Datos:** Hibernate ORM 6.6 / Microsoft SQL Server 2025 (Azure SQL Edge en Docker).
  - **Herramienta de Construcción:** Apache Maven 3.9.9 (Maven Wrapper).
  - **Aseguramiento de Calidad:** JUnit 5, Mockito 5.14, AssertJ, Spring MockMvc y JaCoCo 0.8.12.

### 1.3. Misión
Proveer a los usuarios del banco una plataforma segura, ágil y transparente para el autoservicio en operaciones bancarias cotidianas, y al personal operativo una herramienta confiable para la administración del ciclo de vida de los clientes y sus cuentas.

### 1.4. Visión
Convertirse en una plataforma bancaria robusta con arquitectura limpia, desacoplada y auditable, con cero tolerancia a fallas de consistencia en el balance de cuentas y estricta separación de privilegios entre usuarios finales y personal administrativo.

---

## 2. CONTEXTO DEL SISTEMA ACTUAL

### 2.1. Nombre del proceso organizacional
*Gestión de operaciones de cajero automático (ATM) y administración de clientes y productos financieros.*

### 2.2. Descripción del proceso organizacional (Levantamiento del código real)

A partir de la inspección exhaustiva de los controladores (`CajeroController`, `AdminController`, `HomeController`) y servicios (`ClienteService`, `CuentaService`, `MovimientoService`, `RetiroService`), se documentan los subprocesos reales del sistema:

#### Proceso 1: Autenticación en Cajero y Control de Intentos (`CajeroController.login`)
- **Actividades:** El usuario ingresa su número de cuenta y PIN de 4 dígitos. El sistema busca la cuenta, verifica si el cliente está bloqueado, compara el PIN en texto plano (`cliente.getPin().equals(pin)`), incrementa el contador de intentos fallidos si no coincide, bloquea al cliente al tercer fallo consecutivo, o resetea el contador a cero y almacena el objeto `Cliente` en `HttpSession` si es correcto.
- **Entradas:** `numeroCuenta` (String), `pin` (String).
- **Salidas:** Redirección a `/cajero/menu` (éxito) o redirección a `/cajero/login` con flash attribute `error`.
- **Responsable:** Cliente bancario.

#### Proceso 2: Consulta de Saldos y Movimientos (`CajeroController.consultas`, `movimientos`)
- **Actividades:** El sistema valida la existencia de la sesión. Para consultas generales, lista todas las cuentas asociadas al cliente autenticado. Para el detalle de movimientos, valida que la cuenta solicitada pertenezca al cliente de la sesión (`cuentaPerteneceAlCliente`), consulta los registros ordenados por fecha descendente y los envía a la vista Thymeleaf.
- **Entradas:** `numero` de cuenta (String, vía `@PathVariable`), objeto de sesión `HttpSession`.
- **Salidas:** Vistas `cajero/consultas` y `cajero/movimientos` con listas de cuentas y movimientos.
- **Responsable:** Cliente bancario.

#### Proceso 3: Retiro de Dinero (`CajeroController.realizarRetiro` / `RetiroService.realizarRetiro`)
- **Actividades:** Se verifica la sesión y correspondencia de la cédula. Se valida que la cuenta pertenezca al cliente y no esté bloqueada. Se comprueba que el saldo sea suficiente (`saldo >= monto`) y que el monto sea mayor a cero. Se debita el saldo de la cuenta, se persiste el cambio y se registra una tupla en la tabla `movimiento` con tipo `RETIRO`.
- **Entradas:** `identificacionCliente` (String), `numeroCuenta` (String), `monto` (double).
- **Salidas:** Redirección a `/cajero/menu` con mensaje de éxito o retorno a formulario con mensaje de error.
- **Responsable:** Cliente bancario.

#### Proceso 4: Consignación en Efectivo (`CajeroController.consignar` / `MovimientoService.realizarConsignacion`)
- **Actividades:** Valida la sesión y pertenencia de la cuenta. Valida que el monto sea estrictamente mayor a cero. Suma el monto al saldo actual, actualiza la entidad `Cuenta` y genera un movimiento tipo `CONSIGNACION`.
- **Entradas:** `numeroCuenta` (String), `monto` (double).
- **Salidas:** Redirección a `/cajero/menu` con nuevo saldo o mensaje de error.
- **Responsable:** Cliente bancario.

#### Proceso 5: Transferencia Interbancaria (`CajeroController.transferir` / `MovimientoService.realizarTransferencia`)
- **Actividades:** Valida la sesión. Busca cuenta origen y valida pertenencia al cliente autenticado. Busca cuenta destino. En `@Transactional`, valida que `origen != destino`, `monto > 0` y `saldoOrigen >= monto`. Resta de origen, suma a destino, registra movimiento con signo negativo en origen y positivo en destino.
- **Entradas:** `numeroCuentaOrigen` (String), `numeroCuentaDestino` (String), `monto` (double).
- **Salidas:** Redirección a `/cajero/menu` con confirmación o error en `/cajero/transferir`.
- **Responsable:** Cliente bancario.

#### Proceso 6: Cambio de Clave / PIN (`CajeroController.cambiarClave` / `ClienteService.cambiarPin`)
- **Actividades:** Valida clave actual contra el PIN almacenado. Comprueba coincidencia entre nueva clave y confirmación. Verifica que la nueva clave tenga exactamente 4 dígitos numéricos y sea distinta a la actual. Actualiza la entidad `Cliente` y la sesión HTTP.
- **Entradas:** `claveActual` (String), `nuevaClave` (String), `confirmarClave` (String).
- **Salidas:** Redirección a `/cajero/cambiar-clave` con mensaje de confirmación o error.
- **Responsable:** Cliente bancario.

#### Proceso 7: Registro de Nuevos Clientes (`AdminController.crearCliente` / `ClienteService.crearCliente`)
- **Actividades:** Recibe datos de un nuevo cliente. Convierte el nombre a mayúsculas, inicializa `bloqueado = false`, `intentosFallidos = 0` y guarda en SQL Server.
- **Entradas:** `Cliente` (`nombre`, `identificacionCliente`, `pin`).
- **Salidas:** Redirección a `/admin/` con mensaje de éxito o retorno a `/admin/crear-cliente` con error.
- **Responsable:** Administrador del sistema.

#### Proceso 8: Apertura y Vinculación de Cuentas (`AdminController.crearCuenta` / `CuentaService.crearCuenta`)
- **Actividades:** Busca al cliente por su cédula. Crea una instancia de `Cuenta` vinculada a la clave foránea del cliente, con número único, tipo (`AHORROS` o `CORRIENTE`) y saldo de apertura.
- **Entradas:** `identificacionCliente` (String), `numeroCuenta` (String), `tipoCuenta` (TipoCuenta), `saldo` (double).
- **Salidas:** Redirección a `/admin/` o retorno con error.
- **Responsable:** Administrador del sistema.

#### Proceso 9: Desbloqueo de Clientes (`AdminController.desbloquear` / `ClienteService.desbloquearCliente`)
- **Actividades:** Busca cliente por cédula. Verifica que se encuentre efectivamente bloqueado. Restaura `bloqueado = false`, reinicia `intentosFallidos = 0` y asigna un nuevo PIN.
- **Entradas:** `identificacionCliente` (String), `nuevoPin` (String).
- **Salidas:** Redirección a `/admin/` o retorno con mensaje de error.
- **Responsable:** Administrador del sistema.

### 2.3. Problemática del proceso actual (Hallazgos de arquitectura y diseño)

Del análisis del código fuente se extraen las siguientes problemáticas críticas que deben ser subsanadas:

1. **Inexistencia de control de acceso por roles (Brecha de Seguridad Crítica):**
   - *Causa:* Los controladores no utilizan Spring Security ni interceptores.
   - *Consecuencia:* Las rutas `/admin/**` son totalmente públicas. Cualquier usuario o cliente común puede ingresar a la URL y registrar clientes, crear cuentas o alterar claves de terceros sin solicitar credenciales de administrador.
2. **Almacenamiento y validación de PIN en texto plano:**
   - *Causa:* Se utiliza `cliente.getPin().equals(pin)` sin hashing criptográfico.
   - *Consecuencia:* Vulnerabilidad ante fugas de base de datos o accesos no autorizados al log/memoria.
3. **Duplicidad de lógica de negocio transaccional:**
   - *Causa:* Existen dos clases implementando la misma operación de débito: `RetiroService.realizarRetiro` y métodos en `MovimientoService`.
   - *Consecuencia:* Violación del principio DRY (*Don't Repeat Yourself*), dispersión de validaciones de saldo y riesgo de inconsistencias.
4. **Manejo de tipos de datos en montos financieros:**
   - *Causa:* Se utiliza el tipo primitivo `double` para atributos de dinero (`saldo`, `monto`).
   - *Consecuencia:* Pérdida de precisión decimal por redondeo en aritmética de punto flotante IEEE 754, inaceptable en estándares bancarios.
5. **Falta de transaccionalidad explícita en servicios dependientes:**
   - *Causa:* Algunos métodos que modifican múltiples entidades no tienen `@Transactional`.
   - *Consecuencia:* Si falla el registro del movimiento tras actualizar el saldo, la base de datos queda en estado inconsistente (dinero descontado sin comprobante).

---

## 3. PROPUESTA DE SOLUCIÓN

### 3.1. Descripción del sistema software
Se propone una arquitectura multicapa desacoplada bajo Spring Boot, orientada al dominio bancario con dos perfiles de usuario estrictamente delimitados:
- **Perfil Cliente:** Autenticado mediante número de cuenta y PIN seguro. Acceso restringido exclusivamente a las rutas `/cajero/**`. Únicamente puede consultar y operar sobre cuentas donde su identificador de cliente coincida con la propiedad `cliente_id` de la cuenta.
- **Perfil Administrador:** Autenticado mediante credenciales administrativas segregadas (usuario/contraseña). Acceso exclusivo al portal `/admin/**` para labores de gestión, sin capacidad de realizar transacciones en cajero a nombre de clientes sin su PIN.

```mermaid
graph TD
    subgraph Capa_Presentacion ["Capa de Presentación (Web / UI)"]
        UI_Cliente["Vistas Cajero ATM (Thymeleaf)"]
        UI_Admin["Vistas Portal Admin (Thymeleaf)"]
    end

    subgraph Capa_Controladores ["Capa de Controladores (Spring MVC)"]
        Ctrl_Cajero["CajeroController (/cajero/*)"]
        Ctrl_Admin["AdminController (/admin/*)"]
        Ctrl_Home["HomeController (/)"]
    end

    subgraph Capa_Servicios ["Capa de Negocio (Spring Services)"]
        Srv_Cliente["ClienteService"]
        Srv_Cuenta["CuentaService"]
        Srv_Movimiento["MovimientoService"]
        Srv_Retiro["RetiroService"]
    end

    subgraph Capa_Datos ["Capa de Persistencia (Spring Data JPA)"]
        Repo_Cliente["ClienteRepository"]
        Repo_Cuenta["CuentaRepository"]
        Repo_Movimiento["MovimientoRepository"]
    end

    subgraph Base_Datos ["Motor de Base de Datos"]
        MSSQL[("Microsoft SQL Server 2025 / Azure SQL Edge")]
    end

    UI_Cliente --> Ctrl_Cajero
    UI_Admin --> Ctrl_Admin
    Ctrl_Home --> Ctrl_Cajero

    Ctrl_Cajero --> Srv_Cliente
    Ctrl_Cajero --> Srv_Cuenta
    Ctrl_Cajero --> Srv_Movimiento
    Ctrl_Cajero --> Srv_Retiro

    Ctrl_Admin --> Srv_Cliente
    Ctrl_Admin --> Srv_Cuenta

    Srv_Cliente --> Repo_Cliente
    Srv_Cuenta --> Repo_Cuenta
    Srv_Movimiento --> Repo_Movimiento
    Srv_Movimiento --> Repo_Cuenta
    Srv_Retiro --> Repo_Cuenta
    Srv_Retiro --> Repo_Cliente
    Srv_Retiro --> Srv_Movimiento

    Repo_Cliente --> MSSQL
    Repo_Cuenta --> MSSQL
    Repo_Movimiento --> MSSQL
```

### 3.2. Funcionalidades propuestas y delimitación de roles

#### A. Funcionalidades de Cliente (Exclusivas de Cajero ATM):
1. Iniciar sesión en cajero mediante número de cuenta y PIN.
2. Cerrar sesión e invalidar estado en servidor.
3. Visualizar menú principal con resumen de cuentas propias.
4. Consultar saldo disponible de sus cuentas.
5. Consultar extracto detallado de movimientos de una cuenta propia.
6. Realizar retiros de efectivo con débito automático a la cuenta.
7. Realizar consignaciones de efectivo incrementando el saldo.
8. Realizar transferencias a cuentas de terceros o cuentas propias adicionales.
9. Consultar el titular de una cuenta destino antes de confirmar transferencia.
10. Cambiar el PIN de 4 dígitos de su tarjeta/cuenta.

#### B. Funcionalidades de Administrador (Exclusivas de Portal Admin):
1. Acceder al panel de control administrativo.
2. Registrar un nuevo cliente en el sistema bancario.
3. Aperturar una nueva cuenta bancaria asociándola a un cliente existente.
4. Desbloquear clientes bloqueados por superación de intentos de PIN fallidos.

#### C. Detección de Ambigüedades Actuales:
- `[AMBIGUO — pendiente de separar]` **Acceso irrestricto a `/admin/**`:** Actualmente no se exige sesión de administrador. Un cliente autenticado en cajero puede tipear en el navegador `/admin/crear-cliente` y el sistema le permite ejecutar la acción sin control de rol.
- `[AMBIGUO — pendiente de separar]` **Ruta de Desbloqueo `/admin/desbloquear`:** No existe trazabilidad de qué funcionario autorizó el desbloqueo ni se solicita validación de identidad del cliente previa.
- `[AMBIGUO — pendiente de separar]` **Entidad Cliente como sujeto de sesión:** La sesión guarda el objeto `Cliente`, pero el login se realiza con una `Cuenta`. Si un cliente tiene múltiples cuentas, la sesión queda amarrada al cliente global, lo cual genera confusiones al seleccionar cuenta origen por defecto en los formularios.

### 3.3. Diagramas de flujo de procesos críticos

#### Flujo 1: Autenticación en Cajero con Control de Bloqueo
```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant Vista as Vista Login (/cajero/login)
    participant Ctrl as CajeroController
    participant SrvCuenta as CuentaService
    participant SrvCliente as ClienteService
    participant BD as SQL Server

    Cliente->>Vista: Ingresa numeroCuenta y pin
    Vista->>Ctrl: POST /cajero/login
    Ctrl->>SrvCuenta: buscarPorNumero(numeroCuenta)
    SrvCuenta->>BD: SELECT cuenta WHERE numero_cuenta = ?
    alt Cuenta no existe
        BD-->>Ctrl: Optional.empty()
        Ctrl-->>Vista: Redirect /cajero/login (Error: Cuenta no encontrada)
    else Cuenta existe
        BD-->>Ctrl: Cuenta con Cliente asociado
        alt Cliente está bloqueado
            Ctrl-->>Vista: Redirect /cajero/login (Error: Cuenta bloqueada)
        else Cliente activo
            alt PIN incorrecto
                Ctrl->>SrvCliente: incrementarIntento(cliente)
                SrvCliente->>BD: UPDATE cliente SET intentos_fallidos = intentos + 1
                alt Intentos >= 3
                    Ctrl->>SrvCliente: bloquearCliente(cliente)
                    SrvCliente->>BD: UPDATE cliente SET bloqueado = true
                    Ctrl-->>Vista: Redirect /cajero/login (Error: Bloqueado por 3 intentos)
                else Intentos < 3
                    Ctrl-->>Vista: Redirect /cajero/login (Error: PIN incorrecto, intentos restantes)
                end
            else PIN correcto
                Ctrl->>SrvCliente: reiniciarIntentos(cliente)
                SrvCliente->>BD: UPDATE cliente SET intentos_fallidos = 0
                Ctrl->>Ctrl: session.setAttribute("cliente", cliente)
                Ctrl-->>Vista: Redirect /cajero/menu (Éxito)
            end
        end
    end
```

#### Flujo 2: Transferencia entre Cuentas
```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant Ctrl as CajeroController
    participant SrvMov as MovimientoService
    participant SrvCuenta as CuentaService
    participant BD as SQL Server

    Cliente->>Ctrl: POST /cajero/transferir (origen, destino, monto)
    Ctrl->>Ctrl: Validar cliente en sesión
    Ctrl->>SrvCuenta: buscarPorNumero(origen)
    Ctrl->>Ctrl: cuentaPerteneceAlCliente(origen, clienteSesion)?
    alt Cuenta origen ajena o no existe
        Ctrl-->>Cliente: Redirect /cajero/transferir (Error de pertenencia)
    else Cuenta origen válida
        Ctrl->>SrvCuenta: buscarPorNumero(destino)
        alt Cuenta destino no existe
            Ctrl-->>Cliente: Redirect /cajero/transferir (Error: Destino no encontrado)
        else Cuenta destino válida
            Ctrl->>SrvMov: realizarTransferencia(origen, monto, destino)
            Note over SrvMov,BD: Inicio Transacción (@Transactional)
            alt monto <= 0 o saldo < monto o origen == destino
                SrvMov-->>Ctrl: false
                Ctrl-->>Cliente: Redirect /cajero/transferir (Error: Saldo insuficiente o datos inválidos)
            else Parámetros válidos y saldo suficiente
                SrvMov->>BD: UPDATE cuenta origen SET saldo = saldo - monto
                SrvMov->>BD: UPDATE cuenta destino SET saldo = saldo + monto
                SrvMov->>BD: INSERT movimiento (origen, -monto, TRANSFERENCIA)
                SrvMov->>BD: INSERT movimiento (destino, +monto, TRANSFERENCIA)
                Note over SrvMov,BD: Commit Transacción
                SrvMov-->>Ctrl: true
                Ctrl-->>Cliente: Redirect /cajero/menu (Mensaje: Transferencia exitosa)
            end
        end
    end
```

---

## 4. NECESIDADES DE LOS STAKEHOLDERS

### 4.1. Documentación de las necesidades de los stakeholders

| Código | Descripción breve de la necesidad | Stakeholder | Prioridad |
|---|---|---|---|
| **N-01** | Segregar estrictamente el acceso a las funciones de cliente y administrador para evitar accesos no autorizados al backoffice. | Oficial de Seguridad / Admin | Alta |
| **N-02** | Proteger el PIN del cliente impidiendo ataques de fuerza bruta mediante bloqueo automático tras 3 intentos fallidos. | Cliente / Banco | Alta |
| **N-03** | Garantizar que un cliente solo pueda consultar saldos y movimientos de cuentas de las cuales es titular legítimo. | Cliente | Alta |
| **N-04** | Asegurar la atomicidad transaccional en transferencias: si falla el abono o el registro, el débito debe revertirse íntegramente. | Gerencia de Operaciones | Alta |
| **N-05** | Almacenar un historial inmutable y auditable de todas las operaciones de débito, crédito y transferencias. | Auditoría Interna | Alta |
| **N-06** | Permitir al cliente el retiro de fondos en cajero con validación inmediata de fondos disponibles. | Cliente | Alta |
| **N-07** | Permitir la consignación de dinero en efectivo a cuentas bancarias acreditando el saldo en tiempo real. | Cliente | Media |
| **N-08** | Facilitar al cliente el cambio autónomo de su PIN de seguridad validando su clave actual y formato numérico de 4 dígitos. | Cliente | Media |
| **N-09** | Proveer una interfaz administrativa para dar de alta clientes con cédula única y abrir cuentas de ahorros/corrientes asociadas. | Administrador de Sucursal | Alta |
| **N-10** | Permitir al administrador desbloquear a clientes penalizados por PIN erróneo asignándoles un nuevo PIN provisional. | Administrador de Sucursal | Alta |
| **N-11** | Garantizar precisión matemática absoluta en saldos y montos monetarios evitando errores de redondeo de punto flotante. | Contabilidad / Auditoría | Media |
| **N-12** | Contar con una suite automatizada de pruebas unitarias y de integración que verifique el 100% de los flujos de negocio. | Equipo de Desarrollo / QA | Alta |

---

## 5. ESPECIFICACIÓN DE LOS REQUISITOS DE SOFTWARE

### 5.1. Requisitos funcionales (FO-ERS)

```
Código requisito: RF-01
Nombre: Autenticación de Cliente en Cajero
Tipo: Funcional
Stakeholder: Cliente
Código necesidad: N-02
Responsable: CajeroController / CuentaService / ClienteService
Prioridad: Alta
Descripción del requisito: El sistema debe permitir al cliente iniciar sesión en el cajero ingresando su número de cuenta y PIN de 4 dígitos. Debe rechazar cuentas inexistentes, clientes bloqueados y contraseñas incorrectas.
```

```
Código requisito: RF-02
Nombre: Bloqueo Automático por Intentos Fallidos
Tipo: Funcional
Stakeholder: Oficial de Seguridad
Código necesidad: N-02
Responsable: ClienteService / CajeroController
Prioridad: Alta
Descripción del requisito: El sistema debe contabilizar los intentos fallidos consecutivos de ingreso de PIN. Al alcanzar 3 intentos fallidos, el sistema debe cambiar el estado del cliente a bloqueado (bloqueado = true) e impedir cualquier operación posterior hasta su desbloqueo administrativo.
```

```
Código requisito: RF-03
Nombre: Consulta de Saldos Propios
Tipo: Funcional
Stakeholder: Cliente
Código necesidad: N-03
Responsable: CajeroController / CuentaService
Prioridad: Alta
Descripción del requisito: El sistema debe mostrar al cliente autenticado la lista de todas las cuentas registradas a su nombre con su número de cuenta, tipo (Ahorros/Corriente) y saldo disponible actual.
```

```
Código requisito: RF-04
Nombre: Consulta de Historial de Movimientos con Validación de Titularidad
Tipo: Funcional
Stakeholder: Cliente
Código necesidad: N-03, N-05
Responsable: CajeroController / MovimientoService
Prioridad: Alta
Descripción del requisito: El sistema debe permitir consultar la lista cronológica de movimientos de una cuenta. Debe validar estrictamente que la cuenta pertenezca al cliente en sesión; si pertenece a otro cliente o no existe, debe denegar el acceso y redirigir con error.
```

```
Código requisito: RF-05
Nombre: Retiro de Fondos
Tipo: Funcional
Stakeholder: Cliente
Código necesidad: N-06
Responsable: CajeroController / RetiroService / MovimientoService
Prioridad: Alta
Descripción del requisito: El sistema debe permitir retirar dinero de una cuenta propia. Debe validar que el monto sea mayor a cero, que el saldo sea suficiente (saldo >= monto) y que el cliente no esté bloqueado. Debe decrementar el saldo y registrar el movimiento de tipo RETIRO.
```

```
Código requisito: RF-06
Nombre: Consignación de Fondos
Tipo: Funcional
Stakeholder: Cliente
Código necesidad: N-07
Responsable: CajeroController / MovimientoService
Prioridad: Media
Descripción del requisito: El sistema debe permitir consignar dinero en una cuenta bancaria del cliente autenticado. Debe validar que el monto sea superior a cero, incrementar el saldo de la cuenta y registrar el movimiento de tipo CONSIGNACION.
```

```
Código requisito: RF-07
Nombre: Transferencia entre Cuentas
Tipo: Funcional
Stakeholder: Cliente
Código necesidad: N-04, N-05
Responsable: CajeroController / MovimientoService
Prioridad: Alta
Descripción del requisito: El sistema debe procesar transferencias de dinero entre dos cuentas. Debe validar que la cuenta origen pertenezca al cliente autenticado, que la cuenta destino exista y sea distinta a la de origen, que el monto sea positivo y que haya saldo suficiente. La operación debe ser atómica (@Transactional) debitando origen, acreditando destino y registrando ambos movimientos.
```

```
Código requisito: RF-08
Nombre: Modificación de Clave / PIN
Tipo: Funcional
Stakeholder: Cliente
Código necesidad: N-08
Responsable: CajeroController / ClienteService
Prioridad: Media
Descripción del requisito: El sistema debe permitir al cliente cambiar su clave actual. Debe exigir confirmación de la clave actual, verificar coincidencia entre la nueva clave y su repetición, exigir formato exacto de 4 dígitos numéricos y validar que la nueva clave sea diferente a la actual.
```

```
Código requisito: RF-09
Nombre: Registro Administrativo de Clientes
Tipo: Funcional
Stakeholder: Administrador de Sucursal
Código necesidad: N-09
Responsable: AdminController / ClienteService
Prioridad: Alta
Descripción del requisito: El sistema debe permitir al administrador dar de alta nuevos clientes en el sistema capturando nombre, documento de identidad único y PIN inicial, inicializando el estado en activo y con 0 intentos fallidos.
```

```
Código requisito: RF-10
Nombre: Apertura Administrativa de Cuentas
Tipo: Funcional
Stakeholder: Administrador de Sucursal
Código necesidad: N-09
Responsable: AdminController / CuentaService
Prioridad: Alta
Descripción del requisito: El sistema debe permitir crear una nueva cuenta bancaria con número único, asociarla mediante documento de identidad a un cliente existente, seleccionar tipo de cuenta (AHORROS o CORRIENTE) y fijar un saldo inicial de apertura.
```

```
Código requisito: RF-11
Nombre: Desbloqueo Administrativo de Clientes
Tipo: Funcional
Stakeholder: Administrador de Sucursal
Código necesidad: N-10
Responsable: AdminController / ClienteService
Prioridad: Alta
Descripción del requisito: El sistema debe permitir al administrador restablecer a un cliente bloqueado por PIN. Debe validar que el cliente esté efectivamente bloqueado, restaurar su estado a activo, resetear el contador de fallos a cero y asignar un nuevo PIN de acceso.
```

```
Código requisito: RF-12
Nombre: Segregación y Control de Acceso por Rol [BRECHA ACTUAL - POR IMPLEMENTAR]
Tipo: Funcional
Stakeholder: Oficial de Seguridad
Código necesidad: N-01
Responsable: Filtros de Seguridad / Spring Security
Prioridad: Alta
Descripción del requisito: El sistema debe impedir terminantemente que un usuario con rol cliente acceda a rutas del módulo administrativo (/admin/**) y que un usuario no autenticado ejecute transacciones bancarias en el cajero (/cajero/**, excepto /cajero/login).
```

### 5.2. Requisitos no funcionales (FO-ERS)

```
Código requisito: RNF-01
Nombre: Atomicidad y Consistencia Transaccional
Tipo: No Funcional (Confiabilidad / Integridad de Datos)
Stakeholder: Gerencia de Operaciones
Código necesidad: N-04
Responsable: Spring Data JPA (@Transactional)
Prioridad: Alta
Descripción del requisito: Toda operación que comprometa dos o más tablas (como transferencias o débitos con registro de movimientos) debe ejecutarse bajo una transacción atómica (ACID). En caso de excepción, el sistema debe efectuar un rollback integral sin dejar estados inconsistentes.
```

```
Código requisito: RNF-02
Nombre: Compatibilidad Multiplataforma del Entorno
Tipo: No Funcional (Portabilidad)
Stakeholder: Equipo de Desarrollo
Código necesidad: N-12
Responsable: Maven / Docker / JDK 17
Prioridad: Alta
Descripción del requisito: El proyecto debe compilar y ejecutar de forma idéntica en entornos macOS (Apple Silicon ARM64), Linux y Windows utilizando Java 17/21 y contenedor Microsoft SQL Server / Azure SQL Edge en puerto 1433 sin requerir configuraciones manuales locales.
```

```
Código requisito: RNF-03
Nombre: Seguridad Criptográfica de Credenciales
Tipo: No Funcional (Seguridad)
Stakeholder: Oficial de Seguridad
Código necesidad: N-01, N-02
Responsable: Capa de Seguridad (BCrypt)
Prioridad: Alta
Descripción del requisito: Los PINs de los clientes no deben persistirse ni compararse en texto claro en base de datos. Deben utilizar una función hash unidireccional con sal aleatoria (algoritmo BCrypt con factor de costo >= 10).
```

```
Código requisito: RNF-04
Nombre: Auditoría e Inmutabilidad de Movimientos
Tipo: No Funcional (Auditoría)
Stakeholder: Auditoría Interna
Código necesidad: N-05
Responsable: Entidad Movimiento / JPA
Prioridad: Alta
Descripción del requisito: Los registros de la tabla Movimiento son de solo inserción (append-only). El sistema no debe exponer endpoints de actualización (PUT/PATCH) ni de eliminación (DELETE) sobre las transacciones históricas.
```

```
Código requisito: RNF-05
Nombre: Cobertura Automatizada de Pruebas
Tipo: No Funcional (Mantenibilidad / Calidad)
Stakeholder: Equipo de QA
Código necesidad: N-12
Responsable: JaCoCo / Maven Surefire
Prioridad: Alta
Descripción del requisito: El proyecto debe mantener una cobertura de pruebas unitarias en la capa Service >= 85% de instrucciones y >= 75% de ramas, verificable mediante el reporte oficial de JaCoCo en cada compilación.
```

### 5.3. Representación de los requisitos en el código real

- **RF-02 (Bloqueo de cliente al tercer intento):** Implementado en [`CajeroController.java:77-83`](file:///Users/sai/Desktop/JAVASPRINGBOOT/PROYECTS/AplicacionBancaria/src/main/java/com/sistemabancario02/banco02/controller/CajeroController.java#L77-L83) y [`ClienteService.java:48-56`](file:///Users/sai/Desktop/JAVASPRINGBOOT/PROYECTS/AplicacionBancaria/src/main/java/com/sistemabancario02/banco02/service/ClienteService.java#L48-L56).
- **RF-04 (Validación de pertenencia de cuenta):** Implementado en [`CajeroController.java:41-46`](file:///Users/sai/Desktop/JAVASPRINGBOOT/PROYECTS/AplicacionBancaria/src/main/java/com/sistemabancario02/banco02/controller/CajeroController.java#L41-L46) (`cuentaPerteneceAlCliente`) y verificado en `movimientos` línea 139.
- **RF-07 y RNF-01 (Transaccionalidad en transferencias):** Implementado con `@Transactional` en [`MovimientoService.java:46-63`](file:///Users/sai/Desktop/JAVASPRINGBOOT/PROYECTS/AplicacionBancaria/src/main/java/com/sistemabancario02/banco02/service/MovimientoService.java#L46-L63).
- **RF-08 (Validación de nuevo PIN de 4 dígitos):** Implementado con Regex en [`ClienteService.java:88-90`](file:///Users/sai/Desktop/JAVASPRINGBOOT/PROYECTS/AplicacionBancaria/src/main/java/com/sistemabancario02/banco02/service/ClienteService.java#L88-L90).

---

## 6. MODELADO DEL COMPORTAMIENTO DEL SISTEMA

### 6.1. Diagrama de Casos de Uso por Actor

```mermaid
graph LR
    subgraph Actores
        Cliente((Cliente))
        Admin((Administrador))
    end

    subgraph Cajero_ATM ["Módulo Cajero ATM (/cajero)"]
        CU01["CU-01: Iniciar Sesión"]
        CU02["CU-02: Consultar Saldos"]
        CU03["CU-03: Consultar Movimientos"]
        CU04["CU-04: Retirar Dinero"]
        CU05["CU-05: Consignar Dinero"]
        CU06["CU-06: Transferir Fondos"]
        CU07["CU-07: Cambiar PIN"]
        CU08["CU-08: Cerrar Sesión"]
    end

    subgraph Portal_Admin ["Módulo Administración (/admin)"]
        CU09["CU-09: Crear Cliente"]
        CU10["CU-10: Crear Cuenta Bancaria"]
        CU11["CU-11: Desbloquear Cliente"]
    end

    Cliente --> CU01
    Cliente --> CU02
    Cliente --> CU03
    Cliente --> CU04
    Cliente --> CU05
    Cliente --> CU06
    Cliente --> CU07
    Cliente --> CU08

    Admin --> CU09
    Admin --> CU10
    Admin --> CU11

    CU01 -.->|include| CU12["Validar Intentos / Bloqueo"]
    CU06 -.->|include| CU13["Validar Titularidad Origen"]
    CU04 -.->|include| CU14["Verificar Fondos Disponibles"]
```

### 6.2. Documentación Detallada de los Casos de Uso Críticos

#### CU-01: Iniciar Sesión en Cajero
- **Actor:** Cliente.
- **Precondición:** El cliente posee una cuenta bancaria activa y conoce su PIN de 4 dígitos.
- **Flujo Principal:**
  1. El cliente accede a `/cajero/login`.
  2. Ingresa su número de cuenta y PIN.
  3. Presiona "Ingresar".
  4. El sistema valida que la cuenta exista, que el cliente no esté bloqueado y que el PIN coincida.
  5. El sistema resetea el contador de intentos fallidos a 0.
  6. El sistema almacena al cliente en sesión HTTP.
  7. El sistema redirige al menú principal (`/cajero/menu`).
- **Flujos Alternos / Excepciones (Casos de Prueba):**
  - *2a. Cuenta inexistente:* El sistema redirige a `/cajero/login` mostrando mensaje de error *"Cuenta no encontrada."*.
  - *4a. Cliente previamente bloqueado:* El sistema rechaza el intento y muestra *"Cuenta bloqueada. Contacte a su banco."*.
  - *4b. PIN erróneo (< 3 fallos):* El sistema incrementa el contador de intentos y muestra *"PIN incorrecto. Intentos restantes: X"*.
  - *4c. PIN erróneo (= 3er fallo):* El sistema marca al cliente como bloqueado en base de datos y muestra *"Cuenta bloqueada por múltiples intentos fallidos."*.
- **Postcondición:** Sesión autenticada creada en el servidor o cliente bloqueado en base de datos.

#### CU-04: Retirar Dinero de Cuenta Propia
- **Actor:** Cliente.
- **Precondición:** El cliente tiene sesión activa en el cajero y posee al menos una cuenta con saldo positivo.
- **Flujo Principal:**
  1. El cliente navega a `/cajero/retiro`.
  2. Selecciona la cuenta origen e ingresa el monto a debitar.
  3. Envía el formulario.
  4. El sistema valida que la cuenta pertenezca al cliente en sesión.
  5. El sistema verifica que el monto sea > 0 y que `saldo >= monto`.
  6. El sistema descuenta el monto del saldo de la cuenta.
  7. El sistema crea un registro en `movimiento` tipo `RETIRO`.
  8. El sistema redirige al menú mostrando mensaje de éxito y saldo actualizado.
- **Flujos Alternos / Excepciones (Casos de Prueba):**
  - *4a. Cuenta ajena:* El sistema rechaza la operación con *"La cuenta seleccionada no pertenece a su usuario."*.
  - *5a. Monto menor o igual a cero:* El sistema rechaza con *"El monto del retiro debe ser mayor a cero."*.
  - *5b. Saldo insuficiente:* El sistema no modifica el saldo y arroja *"Saldo insuficiente en la cuenta..."*.
- **Postcondición:** Saldo de la cuenta debitado y movimiento registrado.

#### CU-06: Transferir Fondos entre Cuentas
- **Actor:** Cliente.
- **Precondición:** El cliente está autenticado y tiene al menos una cuenta con fondos.
- **Flujo Principal:**
  1. El cliente entra a `/cajero/transferir`.
  2. Selecciona cuenta de origen, digita cuenta destino y monto.
  3. El sistema valida titularidad de la cuenta de origen.
  4. El sistema busca y valida la existencia de la cuenta de destino.
  5. El sistema verifica que origen y destino sean cuentas distintas.
  6. El sistema valida que `monto > 0` y `saldoOrigen >= monto`.
  7. En una única transacción atómica, resta el monto de origen y suma al destino.
  8. Registra dos movimientos de tipo `TRANSFERENCIA` (egreso e ingreso).
  9. Redirige al menú principal confirmando el éxito.
- **Flujos Alternos / Excepciones (Casos de Prueba):**
  - *3a. Cuenta origen no pertenece al cliente:* Redirige con error de pertenencia.
  - *4a. Cuenta destino no existe:* Redirige con error *"Cuenta destino no encontrada."*.
  - *5a. Origen y destino idénticos:* Operación denegada.
  - *6a. Saldo insuficiente:* Redirige con *"No se pudo realizar la transferencia (ej. saldo insuficiente)."*.
- **Postcondición:** Balances de ambas cuentas actualizados de forma atómica.

#### CU-07: Cambiar Clave / PIN
- **Actor:** Cliente.
- **Precondición:** Cliente autenticado en sesión.
- **Flujo Principal:**
  1. El cliente ingresa a `/cajero/cambiar-clave`.
  2. Digita clave actual, nueva clave y confirma nueva clave.
  3. El sistema valida que la clave actual sea correcta.
  4. El sistema valida que nueva clave y confirmación coincidan.
  5. El sistema valida que la nueva clave tenga 4 dígitos numéricos (`\\d{4}`) y sea distinta a la actual.
  6. Actualiza el PIN en base de datos y en la sesión.
- **Flujos Alternos / Excepciones (Casos de Prueba):**
  - *3a. Clave actual errónea:* Error *"Clave actual incorrecta."*.
  - *4a. Claves no coinciden:* Error *"Las nuevas claves no coinciden."*.
  - *5a. Formato no numérico o longitud != 4:* Error *"La nueva clave debe tener exactamente 4 dígitos numéricos."*.
  - *5b. Clave igual a la actual:* Error *"La nueva clave debe ser diferente a la actual."*.

#### CU-11: Desbloquear Cliente
- **Actor:** Administrador.
- **Precondición:** El cliente existe y se encuentra en estado `bloqueado = true`.
- **Flujo Principal:**
  1. El administrador ingresa a `/admin/desbloquear`.
  2. Ingresa cédula del cliente y nuevo PIN asignado.
  3. El sistema verifica existencia y valida que `isBloqueado() == true`.
  4. Asigna `bloqueado = false`, `intentosFallidos = 0` y nuevo PIN.
  5. Redirige a `/admin/` con mensaje de confirmación.
- **Flujos Alternos / Excepciones (Casos de Prueba):**
  - *3a. Cliente no existe:* Error *"Cliente no encontrado"*.
  - *3b. Cliente no está bloqueado:* Error *"El cliente no está bloqueado"*.

### 6.3. Matriz de Trazabilidad: Necesidad → Requisito → Caso de Uso → Pruebas

| Código Necesidad | Requisito (FO-ERS) | Caso de Uso | Método de Prueba Asociado (Fases 4-6) |
|---|---|---|---|
| **N-02** | RF-01, RF-02 | CU-01 | `CajeroControllerFunctionalTest.testLoginExitoso` |
| **N-02** | RF-01, RF-02 | CU-01 | `CajeroControllerFunctionalTest.testLoginCuentaInexistente` |
| **N-02** | RF-01, RF-02 | CU-01 | `CajeroControllerFunctionalTest.testLoginPinIncorrecto` |
| **N-02** | RF-02 | CU-01 | `CajeroControllerFunctionalTest.testLoginBloqueoAlTercerIntento` *(Fase 5)* |
| **N-03** | RF-03 | CU-02 | `CajeroControllerFunctionalTest.testMenuConSesion` |
| **N-03** | RF-03 | CU-02 | `CajeroControllerFunctionalTest.testConsultasConSesion` *(Fase 5)* |
| **N-03, N-05** | RF-04 | CU-03 | `CajeroControllerFunctionalTest.testMovimientosCuentaPropia` *(Fase 5)* |
| **N-03** | RF-04 | CU-03 | `CajeroControllerFunctionalTest.testMovimientosCuentaAjenaDenegado` *(Fase 5)* |
| **N-06** | RF-05 | CU-04 | `CajeroControllerFunctionalTest.testRetirarDinero` |
| **N-06** | RF-05 | CU-04 | `RetiroServiceUnitTest.testRetiroSaldoInsuficiente` *(Fase 4)* |
| **N-06** | RF-05 | CU-04 | `RetiroServiceUnitTest.testRetiroMontoNegativo` *(Fase 4)* |
| **N-07** | RF-06 | CU-05 | `CajeroControllerFunctionalTest.testConsignarDinero` |
| **N-07** | RF-06 | CU-05 | `MovimientoServiceUnitTest.testConsignarMontoInvalido` *(Fase 4)* |
| **N-04, N-05** | RF-07, RNF-01 | CU-06 | `CajeroControllerFunctionalTest.testTransferenciaExitosa` *(Fase 5)* |
| **N-04** | RF-07 | CU-06 | `MovimientoServiceUnitTest.testTransferirSaldoInsuficiente` *(Fase 4)* |
| **N-04** | RF-07 | CU-06 | `MovimientoServiceUnitTest.testTransferirMismaCuenta` *(Fase 4)* |
| **N-08** | RF-08 | CU-07 | `ClienteServiceUnitTest.testCambiarPinFormatoInvalido` *(Fase 4)* |
| **N-08** | RF-08 | CU-07 | `CajeroControllerFunctionalTest.testCambiarClaveExitoso` *(Fase 5)* |
| **N-09** | RF-09 | CU-09 | `AdminControllerFunctionalTest.testCrearClienteExitoso` |
| **N-09** | RF-10 | CU-10 | `AdminControllerFunctionalTest.testCrearCuentaExitoso` |
| **N-10** | RF-11 | CU-11 | `AdminControllerFunctionalTest.testDesbloquearCliente` |
| **N-10** | RF-11 | CU-11 | `AdminControllerFunctionalTest.testDesbloquearClienteNoBloqueado` *(Fase 5)* |
| **N-01** | RF-12 | General | `SecurityIntegrationTest.testClienteAccesoDenegadoAdmin` *(Fase 6)* |

---

## 7. MODELADO DE LAS CLASES DEL SISTEMA

### 7.1. Diagrama de Clases del Dominio Real

```mermaid
classDiagram
    class Cliente {
        -long id
        -String nombre
        -String identificacionCliente
        -String pin
        -boolean bloqueado
        -int intentosFallidos
        -List~Cuenta~ cuentas
    }

    class Cuenta {
        -Long id
        -String numeroCuenta
        -double saldo
        -String identificacionCliente
        -TipoCuenta tipoCuenta
        -Cliente cliente
        -List~Movimiento~ movimientos
    }

    class Movimiento {
        -Long id
        -TipoMovimiento tipo
        -double monto
        -LocalDateTime fecha
        -Cuenta cuenta
    }

    class TipoCuenta {
        <<enumeration>>
        AHORROS
        CORRIENTE
    }

    class TipoMovimiento {
        <<enumeration>>
        CONSULTA
        RETIRO
        TRANSFERENCIA
        CONSIGNACION
    }

    Cliente "1" --> "0..*" Cuenta : posee
    Cuenta "1" --> "0..*" Movimiento : registra
    Cuenta --> TipoCuenta : categorizada en
    Movimiento --> TipoMovimiento : clasificado por
```

### 7.2. Codificación de las Clases del Modelo

- **`Cliente.java`:** Define la identidad del usuario en el sistema bancario, con unicidad sobre `identificacionCliente` y `nombre`, y flags de estado (`bloqueado`, `intentosFallidos`).
- **`Cuenta.java`:** Representa el producto financiero con saldo monetario y relación muchos-a-uno hacia `Cliente` (`cliente_id` FK no nula).
- **`Movimiento.java`:** Bitácora inmutable de transacciones con fecha automática (`LocalDateTime.now()`) y relación hacia la cuenta impactada.
- **Enums:** `TipoCuenta` (`AHORROS`, `CORRIENTE`) y `TipoMovimiento` (`RETIRO`, `CONSIGNACION`, `TRANSFERENCIA`, `CONSULTA`).

---

## 8. DISEÑO DE INTERFACES Y CONTRATOS POR ROL

### 8.1. Vistas del Rol Cliente (Cajero ATM)
Todas las vistas residen en `src/main/resources/templates/cajero/` y comparten los estilos de `cajero.css`:
1. `login.html`: Teclado numérico simulado para ingreso de cuenta y PIN.
2. `menu.html`: Dashboard del cajero con accesos directos a operaciones y saldo consolidado.
3. `consultas.html`: Tabla con listado de cuentas propias y saldo disponible.
4. `movimientos.html`: Tabla cronológica con tipo de transacción, monto debitado/acreditado y fecha.
5. `retiro.html`: Formulario con selector de cuenta origen y monto numérico.
6. `consignar.html`: Formulario para depósito de efectivo.
7. `transferir.html`: Formulario con selector de cuenta origen, campo de cuenta destino y monto.
8. `cambiar-clave.html`: Formulario con clave actual, nueva clave y confirmación.

### 8.2. Vistas del Rol Administrador (Backoffice)
Ubicadas en `src/main/resources/templates/admin/`:
1. `index.html`: Panel administrativo con botones de acceso a creación y desbloqueo.
2. `crear-cliente.html`: Formulario de captura de datos personales y PIN inicial.
3. `crear-cuenta.html`: Formulario para asignar cuenta a una cédula existente con selección de `TipoCuenta`.
4. `desbloquear.html`: Formulario para ingresar cédula y nuevo PIN de cliente suspendido.

---

## 9. ANEXOS

### Anexo 1: Reporte de Cobertura Inicial JaCoCo (Línea Base)
Tras la ejecución de la Fase 1, el proyecto generó la línea base de cobertura en `target/site/jacoco/index.html`:
- **Instrucciones totales cubiertas:** 10 clases analizadas en `com.sistemabancario02.banco02`.
- **Capa Controller:** Cubierta parcialmente por las pruebas iniciales de `CajeroControllerFunctionalTest` y `AdminControllerFunctionalTest`.
- **Capa Service:** Cobertura primaria baja (pendiente de implementar pruebas unitarias exhaustivas con Mockito en la Fase 4).

---

## 10. REFERENCIAS BIBLIOGRÁFICAS

1. **Spring Boot Reference Documentation (v3.4.4):** Testing Web Layer with MockMvc & Data JPA. [https://docs.spring.io/spring-boot/docs/3.4.4/reference/html/](https://docs.spring.io/spring-boot/docs/3.4.4/reference/html/)
2. **JUnit 5 User Guide:** Parameterized Tests, Assertions & Lifecycle. [https://junit.org/junit5/docs/current/user-guide/](https://junit.org/junit5/docs/current/user-guide/)
3. **Mockito Framework:** Clean unit tests with `@ExtendWith(MockitoExtension.class)`. [https://site.mockito.org/](https://site.mockito.org/)
4. **JaCoCo Java Code Coverage Library:** Maven Plugin integration guide (`prepare-agent`, `report`). [https://www.jacoco.org/jacoco/trunk/doc/maven.html](https://www.jacoco.org/jacoco/trunk/doc/maven.html)
