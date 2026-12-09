# Garantías sin Fricción — AutoBaterías API

API REST en **Spring Boot 4 (Java 21)** para el proyecto **Garantías sin Fricción** (*Grupo 1 – RedPill Tech*). Permite a la administradora del negocio registrar baterías, clientes y ventas con la **fecha límite de garantía calculada automáticamente**, buscar las compras de un cliente por cédula y **validar garantías** (vigente, vencida o excepción de hasta 8 días), dejando trazabilidad de cada decisión.

Toda la API se sirve bajo **`/api/v1`** y exige un **token JWT** (salvo el inicio de sesión y los archivos de la interfaz web).

## Paquete de entrega

| Necesito... | Ver |
|---|---|
| Configurar y ejecutar el proyecto | [Secciones 1 a 5](#1-requisitos-previos) |
| Entender la arquitectura (C4, niveles 1 y 2) | [`docs/arquitectura.md`](docs/arquitectura.md) |
| Saber por qué se construyó así (ADR) | [`docs/adr/`](docs/adr/README.md) |
| Consultar el contrato de la API (OpenAPI 3.1) | [`docs/openapi.yaml`](docs/openapi.yaml) |
| Saber qué falta, en orden de prioridad | [`docs/backlog-pendiente.md`](docs/backlog-pendiente.md) |
| Relacionar requisitos e implementación | [Sección 10](#10-trazabilidad-con-el-documento-del-proyecto) |

> Para ver el contrato de forma interactiva, abre `docs/openapi.yaml` en [Swagger Editor](https://editor.swagger.io) o impórtalo en Postman.

---

## 1. Requisitos previos

- **Java JDK 21** o superior. El proyecto compila con `release 21`, así que funciona con JDK más nuevos (p. ej. 25 o 26), pero se recomienda JDK 21 LTS para que todo el equipo use la misma versión.
- **PostgreSQL 15+** (local o mediante **Docker**).
- **Maven**: no requiere instalación global; el proyecto incluye Maven Wrapper (`mvnw.cmd` en Windows, `./mvnw` en Linux/macOS).
- **Postman** (para importar y ejecutar la colección de pruebas de la API).

---

## 2. Estructura del proyecto

```text
MVP----Baterias/
├── docs/                              # Arquitectura, ADR, OpenAPI y backlog pendiente
└── demo/
    └── demo/                          # Raíz del proyecto Maven / Spring Boot
        ├── .env.example               # Plantilla de variables de entorno
        ├── .gitignore                 # Ignora .env, target/, .idea/, .vscode/
        ├── mvnw / mvnw.cmd            # Maven Wrapper
        ├── pom.xml                    # Dependencias (Spring Boot 4.1.2, JPA, Flyway, Security, JWT)
        ├── postman/
        │   └── AutoBaterias.postman_collection.json
        └── src/
            ├── main/java/autobaterias/demo/
            │   ├── configuracion/     # Seguridad, JWT, reloj
            │   ├── controladores/     # Endpoints REST
            │   ├── dtos/              # Solicitudes y respuestas
            │   ├── entidades/         # Modelo JPA
            │   ├── excepciones/       # Errores {estado, mensaje}
            │   ├── mapeadores/
            │   ├── repositorios/
            │   ├── seguridad/         # Login, usuario actual, administradora inicial
            │   └── servicios/         # Reglas de negocio
            ├── main/resources/
            │   ├── application.properties
            │   ├── dataBase/migrations/   # V1 a V7 (Flyway)
            │   └── static/                # Interfaz web
            └── test/java/autobaterias/demo/
```

> **Nota importante sobre el directorio de trabajo:** el proyecto utiliza `springboot4-dotenv`, que busca el archivo `.env` en el **directorio de trabajo** desde donde se inicia la aplicación (`demo/demo/`).

---

## 3. Configuración del archivo `.env`

1. Ve a la carpeta `demo/demo/`.
2. Copia el archivo `.env.example` y guárdalo como `.env` en esa **misma carpeta** (`demo/demo/.env`).
3. Completa los valores:

```env
DB_URL=jdbc:postgresql://localhost:5432/autobaterias
DB_USERNAME=postgres
DB_PASSWORD=tu_contrasena_aqui
JWT_SECRETO=una_clave_aleatoria_de_al_menos_32_caracteres
ADMIN_USERNAME=admin_central
ADMIN_CONTRASENA=una_contrasena_segura
```

| Variable | Para qué sirve |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión a PostgreSQL. |
| `JWT_SECRETO` | Clave con la que se firman los tokens. **Obligatoria**, mínimo 32 caracteres; la app no arranca sin ella. |
| `ADMIN_USERNAME`, `ADMIN_CONTRASENA` | Si no existe un usuario con ese `username`, al arrancar se crea la **administradora inicial** (rol `ADMINISTRADORA`) con esa contraseña cifrada en BCrypt. Si se dejan vacías, no se crea ninguna. |

> El archivo `.env` está en `demo/demo/.gitignore`, por lo que **nunca se sube a Git**. No compartas tu `JWT_SECRETO` ni tu contraseña.

---

## 4. Base de datos (PostgreSQL + Flyway)

La aplicación usa **Flyway** con `spring.jpa.hibernate.ddl-auto=validate`: al arrancar aplica las migraciones pendientes y luego Hibernate valida que las entidades coincidan con las tablas.

| Migración | Qué hace |
|---|---|
| `V1__crear_tablas.sql` | Tablas `rol`, `marca`, `usuario` y `bateria` (y las primeras versiones de `venta`/`detalle_venta`, reemplazadas en V6). |
| `V2__insertar_roles.sql` | Rol inicial `ADMINISTRADORA` (`id = 1`). |
| `V3__insertar_marcas.sql` | Marcas `MAC` (1), `WILLARD` (2), `BOSCH` (3), `VARTA` (4) y `TUDOR` (5). |
| `V4__agregar_username_usuario.sql` | Columna `username` (única) para iniciar sesión. |
| `V5__crear_tabla_cliente.sql` | Tabla `cliente` (cédula única). |
| `V6__rehacer_tabla_venta.sql` | Tabla `venta` según el documento técnico y **trigger que impide modificar la fecha de venta y la fecha límite** (RNF-02). |
| `V7__crear_tabla_solicitud_garantia.sql` | Tabla `solicitud_garantia` con el resultado de cada solicitud (RF-08). |

Solo necesitas un servidor PostgreSQL activo con la base de datos `autobaterias` creada:

### Opción A: Usando Docker
```powershell
docker run --name autobaterias-postgres `
  -e POSTGRES_DB=autobaterias `
  -e POSTGRES_USER=postgres `
  -e POSTGRES_PASSWORD=change_me `
  -p 5432:5432 -d postgres:16-alpine
```
Asegúrate de que `DB_PASSWORD` en `demo/demo/.env` coincida con `POSTGRES_PASSWORD`.

### Opción B: PostgreSQL instalado localmente
```sql
CREATE DATABASE autobaterias;
```
Coloca tu usuario y contraseña reales en `demo/demo/.env`.

---

## 5. Cómo ejecutar el proyecto

### Desde Terminal (PowerShell / Bash)
```powershell
cd demo/demo
.\mvnw.cmd spring-boot:run
```
*(En Linux/macOS usa `./mvnw spring-boot:run`.)*

### Desde IntelliJ IDEA
1. Abre la carpeta `demo/demo` (o haz clic derecho en `demo/demo/pom.xml` → **Add as Maven Project**).
2. Verifica en **File → Project Structure** que el SDK sea **Java 21**.
3. Ejecuta `AutoBateriasAplicacion`.
4. Si aparece error de variables `${DB_URL}` o `${JWT_SECRETO}`, revisa **Run → Edit Configurations...** y confirma que **Working directory** apunte a `.../MVP----Baterias/demo/demo` (donde está `.env`).

### Desde Visual Studio Code
1. Instala el **Extension Pack for Java** y **Spring Boot Extension Pack**.
2. Abre la carpeta `demo/demo` (o, si abres la raíz, usa `"cwd": "${workspaceFolder}/demo/demo"` en `.vscode/launch.json`).
3. Ejecuta `autobaterias.demo.AutoBateriasAplicacion`.

Cuando arranque correctamente verás que Flyway aplicó las migraciones, el mensaje `Administradora inicial '...' creada` (solo la primera vez) y Tomcat escuchando en `http://localhost:8080`. La API queda en **`http://localhost:8080/api/v1`**.

### Interfaz web

Con la aplicación en marcha, abre **`http://localhost:8080/api/v1/`** e ingresa con `ADMIN_USERNAME` y `ADMIN_CONTRASENA` de tu `.env`. Permite registrar baterías, clientes y ventas, buscar las compras por cédula, validar la garantía, decidir (otorgar, autorizar excepción o rechazar) y consultar el historial. Son archivos estáticos (`src/main/resources/static`) que consumen la misma API con el token; las reglas de negocio siguen en el backend.

---

## 6. Pruebas automatizadas

Las pruebas unitarias y de controladores (`MockMvc`) no requieren base de datos activa:

```powershell
cd demo/demo
.\mvnw.cmd verify
```

Cubren las reglas de negocio de usuarios, roles, baterías, clientes, ventas (cálculo de fecha límite, CA-01) y garantías (CA-02 a CA-05, límites de 0, 1, 8 y 9 días).

---

## 7. Autenticación

1. Inicia sesión con la administradora (o cualquier usuario activo):

```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "username": "admin_central",
  "password": "<ADMIN_CONTRASENA de tu .env>"
}
```

Respuesta `200`:
```json
{ "token": "eyJhbGciOiJIUzI1NiJ9...", "tipo": "Bearer", "expiraEnSegundos": 3600 }
```

2. Envía el token en todas las demás peticiones:

```http
Authorization: Bearer <token>
```

| Situación | Respuesta |
|---|---|
| Credenciales incorrectas o cuenta deshabilitada | `401` |
| Sin token, token inválido o expirado | `401` |
| Usuario sin rol `ADMINISTRADORA` en `/usuarios`, `/roles` o `POST /garantias/excepciones` | `403` |

Todos los errores responden en formato `{"estado": <codigo>, "mensaje": "<detalle>"}`.

---

## 8. Endpoints REST

> Todas las rutas son relativas a `http://localhost:8080/api/v1` y requieren `Authorization: Bearer <token>`.

### Roles (`/roles`) — solo `ADMINISTRADORA`
| Método | Ruta | Descripción | Códigos |
|---|---|---|---|
| `GET` | `/roles` | Lista todos los roles | `200` |
| `GET` | `/roles/{id}` | Busca un rol por ID | `200`, `400`, `404` |
| `POST` | `/roles` | Crea rol (`nombre` obligatorio, máx. 50, se normaliza a MAYÚSCULAS) | `201`, `400`, `409` |
| `PUT` | `/roles/{id}` | Actualiza el nombre del rol | `200`, `400`, `404`, `409` |
| `DELETE` | `/roles/{id}` | Elimina rol si no tiene usuarios asignados | `204`, `404`, `409` |

### Usuarios (`/usuarios`) — solo `ADMINISTRADORA`
| Método | Ruta | Descripción | Códigos |
|---|---|---|---|
| `GET` | `/usuarios` | Lista todos los usuarios | `200` |
| `GET` | `/usuarios/{id}` | Busca un usuario por ID | `200`, `400`, `404` |
| `POST` | `/usuarios` | Registra usuario (contraseña cifrada con BCrypt, nunca se devuelve) | `201`, `400`, `404`, `409` |
| `PUT` | `/usuarios/{id}` | Actualiza datos del usuario (sin modificar contraseña) | `200`, `400`, `404`, `409` |
| `DELETE` | `/usuarios/{id}` | Borrado lógico (`activo = false`); el usuario ya no puede iniciar sesión | `204`, `404` |

Ejemplo `POST /usuarios` (`username` es opcional; si no se envía, se usa el correo):
```json
{
  "identificacion": "1053000111",
  "nombre": "Ana",
  "apellido": "Gomez",
  "telefono": "3001234567",
  "correo": "ana@autobaterias.com",
  "rolId": 1,
  "contrasena": "Secreta123",
  "username": "ana_gomez"
}
```

### Baterías (`/baterias`) — RF-01
| Método | Ruta | Descripción | Códigos |
|---|---|---|---|
| `GET` | `/baterias` | Lista todas las baterías | `200` |
| `GET` | `/baterias/{id}` | Busca una batería por ID | `200`, `400`, `404` |
| `POST` | `/baterias` | Crea batería (`codigo` único en MAYÚSCULAS, `precio >= 0.00` con máx. 2 decimales, `mesesGarantia >= 0`, `existencias >= 0`) | `201`, `400`, `404`, `409` |
| `PUT` | `/baterias/{id}` | Actualiza una batería existente | `200`, `400`, `404`, `409` |
| `DELETE` | `/baterias/{id}` | Borrado lógico (`activo = false`); una batería inactiva no se puede vender | `204`, `404` |

> Cada venta registrada descuenta una unidad de `existencias` de forma atómica; una batería con `existencias = 0` no se puede vender (`409`).

```json
{
  "codigo": "BAT-12V-75AH",
  "modelo": "Batería Alto Rendimiento 75Ah",
  "marcaId": 1,
  "precio": 450000.00,
  "mesesGarantia": 18,
  "existencias": 8
}
```

### Clientes (`/clientes`) — RF-02
| Método | Ruta | Descripción | Códigos |
|---|---|---|---|
| `POST` | `/clientes` | Registra cliente; **todos los campos son obligatorios** y la cédula es única (RN-01, CA-07) | `201`, `400`, `409` |
| `GET` | `/clientes` | Lista los clientes | `200` |
| `GET` | `/clientes/{cedula}` | Busca un cliente por cédula | `200`, `404` |

```json
{
  "cedula": "1002345678",
  "nombreCompleto": "Carlos Andrés Mendoza",
  "direccion": "Calle 45 # 23-10, Bogotá",
  "correo": "carlos.mendoza@email.com",
  "telefono": "+573001234567"
}
```

### Ventas (`/ventas`) — RF-03, RF-04, RF-05
| Método | Ruta | Descripción | Códigos |
|---|---|---|---|
| `POST` | `/ventas` | Registra la venta. El responsable se toma del token. La **fecha límite = fecha de venta + meses de garantía** de la batería (RN-02). La fecha de venta no puede ser futura. **Descuenta una unidad de `existencias`**; si la batería está agotada responde `409` | `201`, `400`, `404`, `409` |
| `GET` | `/ventas?cedula={cedula}` | Compras del cliente con fecha límite e indicador `garantiaVigente` | `200`, `400`, `404` |
| `GET` | `/ventas/{id}` | Detalle de una venta | `200`, `404` |

```json
{ "cedulaCliente": "1002345678", "codigoBateria": "BAT-12V-75AH", "fechaVenta": "2024-03-15" }
```
Respuesta `201`:
```json
{
  "id": 302,
  "cliente": { "cedula": "1002345678", "nombreCompleto": "Carlos Andrés Mendoza" },
  "bateria": { "codigo": "BAT-12V-75AH", "nombre": "Batería Alto Rendimiento 75Ah" },
  "fechaVenta": "2024-03-15",
  "fechaLimiteGarantia": "2025-09-15",
  "fechaHoraRegistro": "2024-03-15T10:45:22",
  "registradoPor": "admin_central"
}
```

> **Inmutabilidad (RNF-02):** no existe endpoint para modificar ventas (`PUT /ventas/{id}` responde `405`) y la base de datos rechaza cualquier cambio a `fecha_venta` o `fecha_limite_garantia`.

### Garantías (`/garantias`) — RF-06, RF-07, RF-08
| Método | Ruta | Descripción | Códigos |
|---|---|---|---|
| `POST` | `/garantias/validar` | Compara la fecha de solicitud con la fecha límite y responde `VIGENTE` o `VENCIDA` con días restantes o transcurridos (RN-05). Si lleva **más de 8 días vencida**, registra automáticamente el rechazo (CA-03) | `200`, `400`, `404` |
| `POST` | `/garantias/otorgar` | Registra como `OTORGADA` una garantía vigente | `201`, `400`, `404`, `409` |
| `POST` | `/garantias/excepciones` | **Solo `ADMINISTRADORA`.** Otorga por excepción una garantía vencida **entre 1 y 8 días**; `observacion` es obligatoria y el responsable se toma del token (RN-06, CA-04, CA-05) | `201`, `400`, `403`, `404`, `409` |
| `POST` | `/garantias/rechazos` | Registra como `RECHAZADA` la decisión de no otorgar (flujo alternativo A2); `motivo` obligatorio | `201`, `400`, `404`, `409` |
| `GET` | `/garantias` | Historial de solicitudes con resultado, fecha, hora y usuario. Acepta `?ventaId=` | `200` |

`POST /garantias/validar`:
```json
{ "ventaId": 302, "fechaSolicitud": "2025-09-18" }
```
```json
{ "estado": "VENCIDA", "diasRestantes": 0, "diasTranscurridos": 3, "permitirOtorgar": false, "permitirExcepcion": true }
```

`POST /garantias/excepciones` (`fechaSolicitud` es opcional; por defecto, hoy):
```json
{ "ventaId": 302, "observacion": "Cliente VIP. Retraso atribuido a fallas comprobadas en el centro de atención." }
```

Reglas comunes: la fecha de solicitud no puede ser anterior a la fecha de venta ni posterior a hoy (`400`), y una garantía ya otorgada no se puede volver a otorgar ni rechazar (`409`).

---

## 9. Pruebas con Postman

1. Inicia la base de datos y levanta la aplicación.
2. En **Postman → Import**, selecciona `demo/demo/postman/AutoBaterias.postman_collection.json`.
3. En las **variables de la colección**, define:
   - `baseUrl`: `http://localhost:8080/api/v1`
   - `adminUsername` y `adminPassword`: los valores `ADMIN_USERNAME` y `ADMIN_CONTRASENA` de tu `.env`.
4. Ejecuta la colección completa con **Run collection**, en orden. La carpeta **Autenticacion** inicia sesión y guarda el `token`, que el resto de peticiones usan automáticamente.
5. Las carpetas **Clientes**, **Ventas** y **Garantias** generan sus propios datos (cédula, código de batería y fechas relativas a hoy), así que la colección se puede ejecutar varias veces sobre la misma base de datos.

Prueba rápida desde terminal (PowerShell):
```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/auth/login `
  -ContentType 'application/json' -Body '{"username":"admin_central","password":"<tu ADMIN_CONTRASENA>"}'
Invoke-RestMethod -Uri http://localhost:8080/api/v1/roles -Headers @{ Authorization = "Bearer $($login.token)" }
```

---

## 10. Trazabilidad con el documento del proyecto

| Requisito | Implementación |
|---|---|
| RF-01 Registrar batería | `POST /baterias` |
| RF-02 Registrar cliente | `POST /clientes` |
| RF-03 Registrar venta | `POST /ventas` |
| RF-04 Calcular fecha límite | Automático en `POST /ventas` |
| RF-05 Buscar compras por cédula | `GET /ventas?cedula=` |
| RF-06 Validar garantía | `POST /garantias/validar`, `POST /garantias/otorgar` |
| RF-07 Registrar excepción | `POST /garantias/excepciones` |
| RF-08 Historial de solicitudes | `GET /garantias` |
| RNF-01 Trazabilidad | Ventas y solicitudes guardan fecha, hora y usuario responsable |
| RNF-02 Fechas inmutables | Sin endpoint de edición + trigger en la base de datos |
| RNF-03 Rechazo sin alterar datos | Los rechazos solo crean registros en `solicitud_garantia` |
| RNF-04 Privacidad | JWT obligatorio; `401`/`403` |
| RNF-05 Validaciones en backend | Bean Validation y reglas en los servicios |
| RNF-06 Rendimiento | Índices en `venta.cliente_id` y `cliente.cedula`; [medido con 5.000 ventas](docs/backlog-pendiente.md#verificación-de-rnf-06) |
