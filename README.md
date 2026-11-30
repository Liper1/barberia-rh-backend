# Barbería RH — Backend (API REST)

Backend de la tienda **Barbería RH** para la Evaluación Parcial 3 de DSY1104 Desarrollo Fullstack II (Duoc UC).
Reemplaza al json-server que usaba el frontend (`barberia-rh-tienda`) y devuelve los datos con los mismos nombres de campo.

Autor: Felipe Riquelme Montt.

## Tecnologías

- Java 21 y Spring Boot 3.5 (Web, Data JPA, Security, Validation)
- MySQL / MariaDB (XAMPP) con el driver `mysql-connector-j`
- JWT con `jjwt` 0.12 (access token + refresh token) y claves cifradas con BCrypt
- Swagger / OpenAPI con `springdoc-openapi`
- Pruebas: JUnit 5, Mockito, MockMvc y H2 en memoria

## Requisitos

- JDK 21
- XAMPP (MySQL/MariaDB). No hace falta instalar Maven: el proyecto trae Maven Wrapper (`mvnw` / `mvnw.cmd`).

## Base de datos con XAMPP

1. Abre el panel de XAMPP y presiona **Start** en **MySQL**
   (o en una terminal: `C:\xampp\mysql\bin\mysqld.exe --defaults-file=C:\xampp\mysql\bin\my.ini`).
2. Nada más: la base `barberia_rh` se crea sola (`createDatabaseIfNotExist=true`) y Hibernate crea las tablas.
3. Usuario por defecto: `root` sin contraseña (el de XAMPP). Si es distinto, usa las variables de entorno de abajo.

Al iniciar por primera vez, si la base está vacía, se cargan los datos de `src/main/resources/datos_prueba.json`
(los mismos del frontend): 3 categorías, 7 servicios, 4 usuarios y 2 boletas.

> **Si ya tenías una base `barberia_rh` de una versión anterior, bórrala antes de arrancar**
> (`C:\xampp\mysql\bin\mysql.exe -u root -e "DROP DATABASE barberia_rh"` o desde phpMyAdmin).
> `ddl-auto=update` agrega columnas nuevas pero no cambia las que ya existen (por ejemplo `boleta.numero`
> pasó a aceptar NULL un instante y `producto.version` es nueva), así que con una base vieja las compras fallan.
> La base se vuelve a crear sola con los datos de prueba.

### Modelo relacional

```
CATEGORIA 1 ── N PRODUCTO 1 ── N DETALLE_BOLETA N ── 1 BOLETA N ── 1 USUARIO
```

| Tabla | Columnas principales |
|-------|----------------------|
| `categoria` | id, nombre (único), descripcion, imagen |
| `producto` | id, codigo (único), nombre, descripcion, duracion, precio, precio_oferta, stock, stock_critico, imagen, categoria_id (FK) |
| `usuario` | id, run (único), nombre, apellidos, correo (único), clave (BCrypt), tipo, fecha_nacimiento, region, comuna, direccion |
| `boleta` | id, numero (único), fecha, usuario_id (FK), estado, motivo, total, cliente_nombre, cliente_apellidos, cliente_correo, cliente_region, cliente_comuna, cliente_calle, cliente_departamento, cliente_indicaciones |
| `detalle_boleta` | id, boleta_id (FK), producto_id (FK), nombre, precio, cantidad |

Las "órdenes" del frontend son las **boletas**. El detalle guarda el nombre y el precio cobrado en el momento de la compra.

## Cómo correr

```bash
# Git Bash / Linux / Mac
./mvnw spring-boot:run

# Windows (cmd o PowerShell)
mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080`.

### Variables de entorno (opcionales)

| Variable | Valor por defecto | Para qué |
|----------|-------------------|----------|
| `DB_URL` | `jdbc:mysql://localhost:3306/barberia_rh?createDatabaseIfNotExist=true...` | Conexión a la base |
| `DB_USUARIO` | `root` | Usuario de MySQL |
| `DB_CLAVE` | (vacía) | Contraseña de MySQL |
| `JWT_SECRETO` | clave de desarrollo | Clave para firmar los JWT (HS256, mínimo 32 caracteres). Ver abajo. |
| `CORS_ORIGEN` | `http://localhost:3000` | Origen permitido del frontend |
| `PORT` | `8080` | Puerto |

**Clave JWT.** Si no defines `JWT_SECRETO`, la API arranca igual con una clave de desarrollo que está
escrita en el código (así se puede correr sin configurar nada) y muestra al iniciar un aviso
`WARN ... JWT: se esta usando la clave de DESARROLLO`. Como esa clave es pública, cualquiera podría
firmar tokens válidos: **antes de publicar la API hay que definir `JWT_SECRETO`** con un valor propio
de 32 caracteres o más, por ejemplo `JWT_SECRETO=$(openssl rand -base64 48)`.

Nota: al arrancar con MariaDB de XAMPP, Hibernate muestra la advertencia `HHH000511: The 5.5.5 version ... is no longer supported`.
Es porque el driver de MySQL ve a MariaDB 10.4 como versión "5.5.5"; no afecta a este proyecto.

## Swagger

- Interfaz: <http://localhost:8080/swagger-ui.html>
- JSON OpenAPI: <http://localhost:8080/v3/api-docs>

Para probar rutas protegidas: ejecuta `POST /api/v1/auth/login`, copia el `accessToken`, presiona **Authorize** y pégalo.

## Cuentas de prueba

| Correo | Clave | Tipo (rol) |
|--------|-------|------------|
| admin@duoc.cl | admin123 | Administrador (ADMIN) |
| vendedor@duoc.cl | vende123 | Vendedor (VENDEDOR) |
| cliente@gmail.com | cliente1 | Cliente (CLIENTE) |
| javiera@gmail.com | javi1234 | Cliente (CLIENTE) |

## Seguridad

- Sin sesiones: cada petición manda `Authorization: Bearer <accessToken>`.
- `accessToken` dura 15 minutos; `refreshToken` dura 7 días y solo sirve en `/api/v1/auth/refresh`.
  El claim `uso` (`access` / `refresh`) impide usar uno en lugar del otro.
- **Rotación**: cada `refreshToken` sirve **una sola vez**. `/auth/refresh` entrega un `accessToken` y un
  `refreshToken` nuevos; el usado deja de servir (401). El frontend debe guardar siempre el último y no
  pedir dos refresh a la vez.
- **Revocación**: el usuario tiene una columna `version_token` y el refresh lleva esa versión. Al hacer
  `POST /auth/logout`, al cambiar la clave o al renovar, la versión sube y los refresh anteriores dejan de servir.
  Consecuencia: hay **una sesión renovable por usuario**; si entra desde dos navegadores, el primero que renueve
  deja al otro con un refresh inválido y tendrá que volver a iniciar sesión.
- El `accessToken` no se guarda en la base: después del logout sigue sirviendo hasta que vence (máximo 15 minutos).
- Roles: **ADMIN** puede todo; **VENDEDOR** solo lee servicios y boletas; **CLIENTE** ve el catálogo,
  compra, ve sus propias boletas y ve/edita su propio perfil.
- `401` = no hay token o no sirve. `403` = el token es válido pero el rol no alcanza.

## Endpoints

Todas las rutas empiezan con `/api/v1`. "Público" = no necesita token.

| Método | Ruta | Rol | Qué hace |
|--------|------|-----|----------|
| POST | `/auth/login` | Público | Login. Devuelve `accessToken`, `refreshToken`, `tipoToken`, `expiraEn` y `usuario` |
| POST | `/auth/refresh` | Público | Recibe `{refreshToken}` y entrega un `accessToken` y un `refreshToken` nuevos (el usado deja de servir) |
| POST | `/auth/logout` | Cualquier usuario con token | Invalida los refresh token del usuario (204) |
| POST | `/auth/registro` | Público | Crea un usuario tipo Cliente (201) |
| GET | `/auth/yo` | Cualquier usuario con token | Datos del usuario del token |
| GET | `/productos` | Público | Lista de servicios |
| GET | `/productos/{id}` | Público | Detalle de un servicio |
| POST | `/productos` | ADMIN | Crea un servicio (201) |
| PUT | `/productos/{id}` | ADMIN | Reemplaza un servicio. Si se envía `version` y no es la actual: 409 |
| DELETE | `/productos/{id}` | ADMIN | Borra un servicio (204; 409 si está en boletas) |
| GET | `/categorias` | Público | Lista de categorías |
| GET | `/categorias/{id}` | Público | Detalle de una categoría |
| POST | `/categorias` | ADMIN | Crea una categoría (201) |
| PUT | `/categorias/{id}` | ADMIN | Reemplaza una categoría |
| DELETE | `/categorias/{id}` | ADMIN | Borra una categoría (204; 409 si tiene servicios) |
| GET | `/usuarios` | ADMIN | Lista de usuarios |
| GET | `/usuarios/{id}` | ADMIN, o CLIENTE si es su propio id | Detalle de un usuario |
| POST | `/usuarios` | ADMIN | Crea un usuario de cualquier tipo (201) |
| PUT | `/usuarios/{id}` | ADMIN, o CLIENTE si es su propio id | Edita un usuario (clave vacía = no cambiarla; solo ADMIN cambia el tipo de otros) |
| DELETE | `/usuarios/{id}` | ADMIN | Borra un usuario (204; 409 si tiene boletas, es tu propia cuenta o es el último Administrador) |
| GET | `/boletas` | ADMIN, VENDEDOR, CLIENTE | ADMIN/VENDEDOR: todas (filtro opcional `?usuarioId=`). CLIENTE: solo las suyas |
| GET | `/boletas/{id}` | ADMIN, VENDEDOR, CLIENTE | Detalle (CLIENTE: 403 si no es suya) |
| POST | `/boletas` | ADMIN, CLIENTE | Registra una compra (201) |
| PATCH | `/boletas/{id}` | ADMIN | Cambia el estado: `{"estado": "Pagada" \| "Atendida" \| "Rechazada"}` |
| DELETE | `/boletas/{id}` | ADMIN | Borra una boleta y su detalle (204). Si no estaba Rechazada, devuelve su stock |

### Reglas de negocio (en los servicios)

- **Compra** (`POST /boletas`): el servidor toma el precio vigente de cada servicio (`precioOferta` si existe, si no `precio`),
  calcula el total y descuenta el stock en una sola transacción (bloqueando las filas de los productos).
  Rechaza con 400 las cantidades ≤ 0 o mayores a 99 por servicio (sumando si el servicio se repite)
  y con 404 los productos que no existen.
- **Número de boleta**: siempre `10000 + id` (id 1 → 10001). Se asigna en la misma transacción después de
  insertar, así dos compras simultáneas nunca reciben el mismo número.
- **Pago simulado** (igual que el frontend): si falta stock o la tarjeta es `4000000000000002`, la boleta se guarda
  con estado `Rechazada` y un `motivo`, y no se descuenta stock. La respuesta es 201 igual, para que el frontend
  pueda mostrar `/compra/error/{id}`.
- **Cambio de estado**: la boleta se lee bloqueada (`SELECT ... FOR UPDATE`). Pasar a `Rechazada` devuelve el stock
  y deja el motivo "Rechazada por el administrador."; salir de `Rechazada` lo vuelve a descontar (409 si ya no alcanza)
  y limpia el motivo. El `motivo` se recorta a 255 caracteres.
- **Edición de servicios**: cada servicio tiene `version` (bloqueo optimista con `@Version`). Si el panel envía la
  `version` que leyó y alguien cambió el servicio entre medio (otra edición o una compra que descontó stock),
  el PUT responde 409 "El servicio fue modificado por otra persona. Recarga y vuelve a intentar.".
- **Usuarios**: RUN chileno con dígito verificador, correo único (409), RUN único (409), correo `@duoc.cl`,
  `@profesor.duoc.cl` o `@gmail.com` (se quitan espacios y se pasa a minúsculas antes de validar), clave de 4 a 10 caracteres.
  Un Administrador no puede cambiar su propio tipo y siempre debe quedar al menos un Administrador (409).
- **Categorías**: no se puede borrar una categoría con servicios (409).

### Ejemplos de JSON

Compra (`POST /api/v1/boletas`):

```json
{
  "cliente": {
    "nombre": "Matías", "apellidos": "González Rojas", "correo": "cliente@gmail.com",
    "region": "Valparaíso", "comuna": "Viña del Mar", "calle": "Calle 5 Norte 220",
    "departamento": "", "indicaciones": ""
  },
  "items": [ { "productoId": 1, "cantidad": 2 } ],
  "tarjeta": "4111 1111 1111 1111"
}
```

Error (formato único de toda la API):

```json
{
  "fecha": "2026-11-30T22:13:29.93",
  "estado": 400,
  "error": "Bad Request",
  "mensaje": "Hay datos inválidos en la solicitud",
  "ruta": "/api/v1/boletas",
  "errores": { "items[0].cantidad": "La cantidad debe ser mayor a 0." }
}
```

## Pruebas

Las pruebas usan H2 en memoria (perfil `test`), así que **no necesitan MySQL encendido**.

```bash
./mvnw test          # Windows: mvnw.cmd test
```

- `BoletaServicioTest` (Mockito): descuento de stock, total con precio de oferta, stock insuficiente, tarjeta rechazada,
  cantidad 0, límite de 99 y desborde, producto inexistente, motivo recortado, cambio de estado (ida y vuelta),
  eliminar con devolución de stock y boleta ajena.
- `UsuarioServicioTest` (Mockito): RUN inválido, correo duplicado, registro con clave cifrada, cliente que intenta cambiar
  su tipo o editar a otro, admin que cambia su propio tipo, último Administrador, cambio de clave que revoca tokens.
- `ValidadorRunTest`: RUN válidos e inválidos.
- `JwtServicioTest`: firma HS256, token vencido, token firmado con otra clave y que un refresh token no sirva como access (ni al revés).
- `AuthYPermisosIntegracionTest` (MockMvc): login correcto e incorrecto, 401 sin token, 403 del vendedor al crear un servicio,
  admin crea un servicio, PUT con `version` vieja (409), refresh con rotación, logout, cambio de clave que invalida el refresh,
  compra de un cliente que baja el stock, cantidad 100 (400), registro.

## Estructura

```
src/main/java/cl/duoc/barberia
├── config/        Seguridad, CORS, Swagger, BCrypt y carga inicial
├── controlador/   Controladores REST (/api/v1/...)
├── dto/           Datos de entrada y salida (records)
├── excepcion/     Excepciones y manejador global de errores
├── modelo/        Entidades JPA (las 5 tablas)
├── repositorio/   Repositorios Spring Data JPA
├── seguridad/     JWT: servicio, filtro y respuestas 401/403
├── servicio/      Lógica de negocio
└── util/          Validador de RUN
```
