# 🛡️ SICA — Sistema Integrado de Control de Acceso para Zona Acme

Aplicación de escritorio en **Java 21 + JavaFX** que automatiza el control de entrada y salida del Complejo Empresarial **Zona Acme**, con permisos por rol (RBAC), auditoría de acciones, códigos QR y reconocimiento facial.

---

## 📑 Contenido

1. [Descripción del proyecto](#-descripción-del-proyecto)
2. [Funcionalidades](#-funcionalidades)
3. [Tecnologías](#-tecnologías)
4. [Arquitectura y estructura](#-arquitectura-y-estructura)
5. [Modelo de base de datos](#-modelo-de-base-de-datos)
6. [Decisiones de diseño](#-decisiones-de-diseño)
7. [Instalación y ejecución](#-instalación-y-ejecución)
8. [Guía de uso](#-guía-de-uso)
9. [Flujo de trabajo Git](#-flujo-de-trabajo-git)
10. [Autor](#-autor)

---

## 📖 Descripción del proyecto

### El problema
Zona Acme alberga más de 30 empresas, pero su control de acceso es manual (libros de registro en papel y radio). Esto genera:

- **Inseguridad:** no se sabe quién está dentro del complejo en un momento dado.
- **Ineficiencia:** filas en horas pico e invitados sin anunciar que bloquean la entrada.
- **Falta de trazabilidad:** investigar un incidente implica revisar libros ilegibles.
- **Gestión reactiva:** no se puede restringir a una persona de inmediato en todos los accesos.

### La solución
SICA digitaliza el proceso completo: registro de personas y visitas, aprobación por parte del anfitrión, check-in/check-out con QR o rostro, reporte de incidentes y una **bitácora de auditoría** de las operaciones críticas. Todo bajo un esquema de **roles y permisos configurables desde la base de datos**.

## ✨ Funcionalidades

| Módulo | Descripción |
|---|---|
| 🔐 **Login seguro** | Autenticación con contraseñas cifradas con **BCrypt**; los usuarios inactivos no ingresan. |
| 👥 **Usuarios y roles (RBAC)** | 4 roles y 24 permisos granulares guardados en la base de datos. Cada servicio verifica el permiso antes de operar. |
| 🏢 **Empresas** | Alta, edición, consulta y eliminación de empresas del complejo. |
| 🧑‍💼 **Personas** | Registro de trabajadores e invitados, con estado de acceso (*Activo* / *Con Prohibición de Ingreso*). |
| 📅 **Visitas** | Programación de visitas con estados: Pendiente, Aprobado, Rechazado, Dentro, Fuera, etc. |
| ✅ **Aprobaciones** | El funcionario de empresa aprueba o rechaza visitas pendientes. |
| 🚪 **Control de acceso** | Registro de entradas y salidas identificando a la persona por **código QR** o **reconocimiento facial**. |
| ⚠️ **Incidentes** | Registro de incidentes asociados a una visita. |
| 📊 **Dashboard y reportes** | Resumen de personas, visitas por estado e incidentes. |
| 🧾 **Auditoría** | Registro en `bitacora_auditoria` de las acciones críticas realizadas por cada usuario. |

## 🛠 Tecnologías

| Tecnología | Versión | Uso |
|---|---|---|
| Java | 21 | Lenguaje |
| JavaFX (controls + FXML) | 21.0.2 | Interfaz gráfica y estilos CSS |
| Maven | 3.9+ | Dependencias y ejecución |
| MySQL | 8.4 (Docker) | Base de datos |
| jBCrypt | 0.4 | Cifrado de contraseñas |
| ZXing | 3.5.4 | Generación y lectura de códigos QR |
| OpenCV (JavaCV / bytedeco) | 4.14.0 | Detección y reconocimiento facial (Haar + LBPH) |
| JUnit Jupiter | 5.10.2 | Pruebas |

## 🏛 Arquitectura y estructura

El proyecto sigue el patrón **MVC** con una capa de servicios y repositorios:

```
Vista (FXML + CSS)  ◄──►  Controller  ──►  Service  ──►  Repository  ──►  MySQL
                                              │
                                   Permisos (RBAC) + Auditoría
```

```
Proyec_Sica_ZonaAcme/
├── database/
│   ├── schema.sql                 # Creación de tablas
│   ├── data.sql                   # Roles, permisos y estados
│   ├── complemento.sql            # Tablas de QR/rostros/accesos + usuarios de ejemplo
│   └── migrations/
├── docker-compose.yml             # MySQL en el puerto 3307
├── pom.xml
└── src/main/
    ├── java/com/sica/acme/
    │   ├── Main.java
    │   ├── model/                 # Entidades (Usuario, Persona, Visita, ...)
    │   ├── view → resources/…/view     # Pantallas FXML
    │   ├── controller/            # Controladores JavaFX
    │   ├── service/               # Lógica de negocio, permisos y auditoría
    │   ├── repository/            # Acceso a datos (interfaces + implementaciones JDBC)
    │   └── infrastructure/database/    # ConnectionFactory
    └── resources/com/sica/acme/
        ├── view/                  # *.fxml
        ├── styles/                # *.css (un archivo por módulo)
        └── facial/                # Clasificador Haar Cascade
```

## 🗄 Modelo de base de datos

**14 tablas:** 11 del modelo base más 3 de apoyo para QR, rostros y registro de movimientos.

### Diagrama Entidad-Relación

```mermaid
erDiagram
    ROLES ||--o{ USUARIOS : "asigna"
    ROLES ||--o{ ROL_PERMISOS : "agrupa"
    PERMISOS ||--o{ ROL_PERMISOS : "pertenece a"
    EMPRESAS ||--o{ USUARIOS : "emplea"
    EMPRESAS ||--o{ PERSONAS : "agrupa"
    PERSONA_ESTADOS_ACCESO ||--o{ PERSONAS : "define estado"
    PERSONAS ||--o{ VISITAS : "realiza"
    PERSONAS ||--o{ VISITAS : "recibe (anfitrión)"
    VISITA_ESTADOS ||--o{ VISITAS : "define estado"
    USUARIOS ||--o{ VISITAS : "aprueba"
    VISITAS ||--o{ INCIDENTES : "origina"
    USUARIOS ||--o{ INCIDENTES : "reporta"
    USUARIOS ||--o{ BITACORA_AUDITORIA : "genera"
    PERSONAS ||--o{ REGISTROS_ACCESO : "registra"
    USUARIOS ||--o{ REGISTROS_ACCESO : "guarda que registra"
    VISITAS ||--o{ REGISTROS_ACCESO : "asociado a"
    PERSONAS ||--o| CREDENCIALES_PERSONA : "tiene QR"
    PERSONAS ||--o| PERSONAS_ROSTROS : "tiene rostro"

    ROLES { int id PK
            varchar nombre_rol UK }
    PERMISOS { int id PK
               varchar nombre_permiso UK
               text descripcion }
    ROL_PERMISOS { int rol_id PK,FK
                   int permiso_id PK,FK }
    EMPRESAS { int id PK
               varchar nombre
               varchar contacto_principal }
    USUARIOS { int id PK
               varchar nombre
               varchar email UK
               varchar password
               int rol_id FK
               int empresa_id FK
               boolean esta_activo }
    PERSONA_ESTADOS_ACCESO { int id PK
                             varchar nombre_estado UK }
    VISITA_ESTADOS { int id PK
                     varchar nombre_estado UK }
    PERSONAS { int id PK
               varchar nombre
               varchar documento_identidad UK
               int empresa_id FK
               enum tipo_persona
               int estado_acceso_id FK
               varchar url_foto }
    VISITAS { int id PK
              int persona_id FK
              int anfitrion_id FK
              datetime fecha_programada
              datetime fecha_entrada
              datetime fecha_salida
              int estado_visita_id FK
              varchar vehiculo_placa
              int visita_aprobada_por FK }
    INCIDENTES { int id PK
                 int visita_id FK
                 int reportado_por_id FK
                 datetime fecha
                 text descripcion }
    BITACORA_AUDITORIA { bigint id PK
                         int usuario_id FK
                         timestamp fecha_hora
                         varchar accion_realizada
                         varchar tabla_afectada
                         int registro_id_afectado
                         text detalles }
    REGISTROS_ACCESO { int id PK
                       int persona_id FK
                       int usuario_guardia_id FK
                       int visita_id FK
                       varchar tipo_movimiento
                       timestamp fecha_hora }
    CREDENCIALES_PERSONA { int persona_id PK,FK
                           varchar token_hash UK
                           timestamp fecha_generacion
                           boolean activo }
    PERSONAS_ROSTROS { int persona_id PK,FK
                       varchar ruta_modelo }
```

### Roles y permisos

| Rol | Alcance |
|---|---|
| **Superusuario** | Todos los permisos. |
| **Supervisor de Seguridad** | Gestión de usuarios, empresas y personas; bloqueo/desbloqueo; visitas, incidentes y reportes de auditoría. |
| **Guarda de Seguridad** | Consultar personas y visitas, registrar entradas/salidas e incidentes. |
| **Funcionario de Empresa** | Registrar personas y visitas de su empresa; aprobar o rechazar visitas. |

Los permisos (`registrar_visita`, `aprobar_visita`, `bloquear_persona`, …) viven en la tabla `permisos` y se asignan a los roles en `rol_permisos`: **no están definidos en el código**.

## 🧩 Decisiones de diseño

### Principios SOLID

| Principio | Dónde y por qué |
|---|---|
| **S** — Responsabilidad única | Cada servicio atiende un solo dominio (`VisitaService`, `PersonaService`, `EmpresaService`…); `PermisoService` solo valida permisos y `AuditoriaService` solo registra la bitácora. |
| **O** — Abierto/cerrado | Agregar un permiso o rol nuevo no requiere tocar el código: basta insertar filas en la base de datos. |
| **L** — Sustitución de Liskov | Los servicios dependen de interfaces (`VisitaRepositoryInterface`, `PersonaRepositoryInterface`, …); cualquier implementación (JDBC, en memoria para pruebas) puede sustituirlas. |
| **I** — Segregación de interfaces | Una interfaz de repositorio por entidad, con solo las operaciones que ese dominio necesita. |
| **D** — Inversión de dependencias | Los servicios reciben sus repositorios, `PermisoService` y `AuditoriaService` **por constructor** (con `Objects.requireNonNull`), en lugar de crearlos internamente. |

### Patrones de diseño

| Patrón | Dónde | Por qué |
|---|---|---|
| **MVC** | `model` · FXML · `controller` | Separa datos, pantallas y control de eventos. |
| **Repository** | `repository/*Repository` + `*RepositoryInterface` | Aísla el acceso a MySQL del resto de la aplicación. |
| **Service Layer** | `service/*` | Concentra reglas de negocio, validación de permisos y auditoría fuera de los controladores. |
| **Inyección de dependencias** | Constructores de los servicios | Facilita pruebas y reduce el acoplamiento. |
| **Simple Factory** | `ConnectionFactory.getConnection()` | Centraliza la creación de conexiones a la base de datos. |
| **Result Object** | `ResultadoAccesoQR` | Encapsula persona + visita identificadas por QR o rostro. |

### Programación funcional
Se usan **lambdas y Stream API** para filtrar y agrupar datos, por ejemplo en `PermisoService` (conjunto de permisos del rol) y `ReporteService` (conteo de trabajadores/invitados y visitas por estado).

### Seguridad
- Contraseñas con **BCrypt**.
- Los tokens de QR se guardan **hasheados** (`credenciales_persona.token_hash`), nunca en claro.
- Toda operación sensible pasa por `verificarPermiso(...)` y lanza `SecurityException` con un mensaje claro si no hay permiso.

## 🚀 Instalación y ejecución

### Requisitos
- [JDK 21](https://adoptium.net/)
- [Maven 3.9+](https://maven.apache.org/)
- [Docker Desktop](https://www.docker.com/products/docker-desktop/)
- Cámara web (solo para reconocimiento facial)

### Pasos

```bash
# 1. Clonar el repositorio
git clone https://github.com/andresfeliperocharodriguez13-coder/Proyec_Sica_ZonaAcme.git
cd Proyec_Sica_ZonaAcme

# 2. Levantar MySQL (carga schema.sql y data.sql automáticamente)
docker compose up -d

# 3. Cargar tablas de apoyo y usuarios de ejemplo
docker exec -i sica-mysql mysql -usica_user -psica_dev_2026 sica_acme < database/complemento.sql

# 4. Ejecutar la aplicación
mvn clean javafx:run
```

> `schema.sql` y `data.sql` solo se ejecutan la **primera vez**. Para empezar de cero:
> `docker compose down -v && docker compose up -d`
>
> La primera compilación descarga OpenCV (varios cientos de MB); puede tardar.

### Configuración de la base de datos

| Parámetro | Valor |
|---|---|
| Host / puerto | `localhost` : `3307` |
| Base de datos | `sica_acme` |
| Usuario | `sica_user` |
| Contraseña | `sica_dev_2026` |

> ⚠️ Credenciales solo para desarrollo local.

## 🖥 Guía de uso

### Credenciales de ejemplo

Contraseña para todos: **`Sica2026*`**

| Rol | Usuario (correo) |
|---|---|
| Superusuario | `admin@sica.com` |
| Supervisor de Seguridad | `supervisor@sica.com` |
| Guarda de Seguridad | `guarda@sica.com` |
| Funcionario de Empresa | `funcionario@sica.com` |

### Flujo recomendado

1. **Funcionario** → *Personas*: registra a un invitado → *Visitas*: programa la visita (queda **Aprobada**).
2. **Guarda** → *Control de acceso*: identifica a la persona por **QR** o **rostro** y registra la **entrada**; al salir, registra la **salida**.
3. Si la visita queda **Pendiente de Aprobación**, el **Funcionario** la aprueba o rechaza en *Aprobaciones*.
4. **Supervisor** → *Incidentes*: registra eventos de seguridad; *Reportes*: consulta el resumen.
5. Cada acción crítica queda guardada en `bitacora_auditoria`.

### Qué ve cada rol
El menú lateral solo habilita los módulos para los que el rol tiene permiso. Si se intenta una acción no autorizada, el sistema la deniega con el mensaje *"No tienes permiso para realizar esta operación."*

## 🌿 Flujo de trabajo Git

Se sigue **Git Flow**: `main` (producción) · `develop` (integración) · `feature/*` (cada funcionalidad).

Los commits siguen **Conventional Commits**:

```
feat: agregar reconocimiento facial en control de acceso
fix: corregir validación de fecha programada
docs: actualizar README
refactor: extraer estados de visita a enum
```

## 👤 Autor

**Andrés Felipe Rocha Rodríguez** — Desarrollador Full Stack Junior · Campuslands
GitHub: [@andresfeliperocharodriguez13-coder](https://github.com/andresfeliperocharodriguez13-coder)
