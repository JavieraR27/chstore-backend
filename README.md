# Ch.Store API (backend)

API REST de la tienda online **Ch.Store** (DSY1104 Desarrollo Fullstack II - Evaluación Parcial 3).
Spring Boot 3.5 + MySQL 8 + Spring Security con JWT, documentada en Swagger.

El frontend React está en su propio repositorio: <https://github.com/JavieraR27/chstore-frontend>

## Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 17 o superior |
| MySQL | 8.x |
| Maven | No hace falta instalarlo: se usa el wrapper `mvnw` incluido |

## Base de datos

Crear la base y un usuario para la aplicación (una sola vez):

```sql
CREATE DATABASE chstore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'chstore'@'localhost' IDENTIFIED BY 'tu_clave';
GRANT ALL PRIVILEGES ON chstore.* TO 'chstore'@'localhost';
```

Las tablas se crean solas al iniciar (`spring.jpa.hibernate.ddl-auto=update`) y, si la base está vacía,
se cargan los datos de demostración de `src/main/resources/seed/datos.json`.

## Configuración (variables de entorno)

| Variable | Por defecto | Descripción |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/chstore?...` | URL JDBC de MySQL |
| `DB_USER` | `chstore` | Usuario de MySQL |
| `DB_PASSWORD` | *(vacío)* | Contraseña de MySQL |
| `JWT_SECRET` | clave de desarrollo | Clave para firmar los JWT (mínimo 32 caracteres). **Cambiarla fuera de desarrollo.** |
| `JWT_ACCESS_MINUTOS` | `30` | Vida del access token |
| `JWT_REFRESH_DIAS` | `7` | Vida del refresh token |
| `CORS_ORIGENES` | `http://localhost:5173,http://127.0.0.1:5173` | Orígenes del frontend permitidos |
| `DEMO_PASSWORD` | `demo1234` | Contraseña de las cuentas demo |
| `PORT` | `8080` | Puerto HTTP |

## Ejecutar

```bash
# Linux / macOS / Git Bash
DB_PASSWORD=tu_clave ./mvnw spring-boot:run

# PowerShell
$env:DB_PASSWORD="tu_clave"; .\mvnw.cmd spring-boot:run
```

- API: <http://localhost:8080/api/v1>
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI (JSON): <http://localhost:8080/v3/api-docs>

### Cuentas de demostración

| Perfil | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@duoc.cl` | `demo1234` |
| Vendedor | `vendedor@duoc.cl` | `demo1234` |
| Cliente | `cliente@gmail.com` | `demo1234` |

### Probar en Swagger

1. Ejecutar `POST /api/v1/auth/login` con una cuenta demo.
2. Copiar el `token` de la respuesta.
3. Presionar **Authorize** y pegarlo. Desde ahí las rutas protegidas se pueden probar con ese perfil.

## Pruebas

```bash
./mvnw test
```

116 pruebas (JUnit 5 + MockMvc) sobre una base H2 en memoria, sin necesidad de MySQL.
El reporte de cobertura (JaCoCo) queda en `target/site/jacoco/index.html`.

## Arquitectura

```
controller/   Controladores REST (/api/v1/...) con anotaciones de Swagger
service/      Lógica de negocio y validaciones
repository/   Acceso a datos (Spring Data JPA)
model/        Entidades JPA (tablas)
dto/          Objetos de entrada y salida de la API
security/     JWT, filtro de autenticación, permisos por perfil y límite de intentos
config/       CORS, OpenAPI, BCrypt y carga de datos de demostración
exception/    Errores de negocio y manejador global ({exito, mensaje, campo})
```

### Modelo de datos

```
USUARIO  - - ->  BOLETA  ---->  DETALLE_BOLETA  <----  PRODUCTO  <----  CATEGORIA
(opcional)                                                 |
                                                     producto_galeria
```

- Una **boleta** puede pertenecer a un usuario registrado o a un invitado.
- **detalle_boleta** guarda una copia del código, nombre y precio cobrado, así la boleta no cambia si después se edita o elimina el producto.
- **refresh_token** es una tabla de apoyo de la seguridad: guarda las sesiones abiertas.

### Perfiles y permisos

| Recurso | Invitado | Cliente | Vendedor | Administrador |
|---|---|---|---|---|
| Ver productos y categorías | Sí | Sí | Sí | Sí |
| Crear, editar o eliminar productos y categorías | No | No | No | Sí |
| Registrarse e iniciar sesión | Sí | - | - | - |
| Comprar (`POST /boletas`) | Sí | Sí | Sí | Sí |
| Ver sus compras (`/boletas/mias`) | No | Sí | Sí | Sí |
| Ver todas las órdenes y su detalle | No | No | Sí | Sí |
| Cambiar el estado o eliminar órdenes | No | No | No | Sí |
| Ver y editar su propia cuenta | No | Sí | Sí | Sí |
| Gestionar usuarios | No | No | No | Sí |

### Seguridad

- Contraseñas con **BCrypt**.
- **Access token** JWT (HS256, 30 min) en el header `Authorization: Bearer <token>`.
- **Refresh token** JWT (7 días) para renovar la sesión en `POST /auth/refresh`. Cada uno sirve una sola vez
  (rotación); si se reutiliza uno ya canjeado, se cierran todas las sesiones de la cuenta. `POST /auth/logout` lo invalida.
- El rol se lee desde la base en cada petición: un cambio de perfil o una cuenta eliminada se aplican de inmediato.
- Tras 5 intentos fallidos de login con el mismo correo e IP, se bloquea 15 minutos (`429` con `Retry-After`).
- `401` = falta iniciar sesión o el token venció; `403` = el perfil no tiene permiso.

### Reglas de negocio principales

- El servidor recalcula precios, cupón y total de cada compra con el catálogo; no confía en lo que envía el navegador.
- Una compra con pago aprobado descuenta el stock en la misma transacción; si no alcanza, se rechaza completa (`409`).
- Solo las órdenes pagadas avanzan de estado; al eliminar una orden aún no despachada, las unidades vuelven al stock.
- RUN validado con dígito verificador; correos `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`; RUN y correo únicos.
- No se puede eliminar una categoría con productos ni la propia cuenta.

### Reiniciar los datos de demostración

Borrar las tablas y volver a iniciar el backend (se recargan desde `seed/datos.json`):

```sql
USE chstore;
DROP TABLE IF EXISTS refresh_token, detalle_boleta, boleta, producto_galeria, producto, categoria, usuario;
```
