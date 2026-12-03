# Juguetería Luquitas – Backend

API REST del sistema Juguetería Luquitas, desarrollada con Spring Boot, Java, Spring Security, JWT, Spring Data JPA y MySQL.

## 1. Tecnologías

- Java 25 (toolchain configurado en `build.gradle`).
- Spring Boot 4.1.1.
- Spring Web MVC.
- Spring Data JPA e Hibernate.
- Spring Security y BCrypt.
- JWT mediante JJWT 0.12.6.
- MySQL y MySQL Connector/J.
- Gradle Wrapper.
- JUnit 5 y Mockito para pruebas.

## 2. Estructura principal

```text
src/main/java/com/jugueterialuquitas/proyectofinal/
├── Config/       # Configuración de seguridad, CORS y archivos
├── Controller/   # Controladores REST y vistas heredadas
├── Dto/          # Objetos de transferencia
├── Model/        # Entidades JPA
├── Repository/   # Repositorios Spring Data JPA
├── Security/     # JWT, filtro y UserDetailsService
└── Service/      # Lógica de negocio y transacciones

src/main/resources/
└── application.properties

sql/
├── bd_jugutes_luquitas.sql
├── migracion_fase4_pagos_comprobantes.sql
└── migracion_recojo_tienda.sql

uploads/          # Imágenes de productos almacenadas localmente
```

## 3. Requisitos previos

- JDK 25 instalado y disponible en `JAVA_HOME`/`PATH`.
- MySQL Server en ejecución.
- Git (opcional).
- Windows PowerShell para utilizar `run-local.ps1`.

Verifica las versiones:

```powershell
java -version
.
```

## 4. Base de datos MySQL

La base de datos utilizada localmente es `juguetes_luquitas`, en `localhost:3306`.

La aplicación se conecta con el usuario dedicado `luquitas_user`, no con `root`. El usuario debe contar únicamente con los permisos de lectura y escritura necesarios sobre `juguetes_luquitas`:

```sql
GRANT SELECT, INSERT, UPDATE, DELETE
ON juguetes_luquitas.*
TO 'luquitas_user'@'localhost';
```

Si el usuario ya fue creado y probado, no es necesario volver a crearlo.

### Base nueva

Para una instalación desde cero, utilizar `sql/bd_jugutes_luquitas.sql` únicamente sobre una base que se pueda recrear. **Este archivo contiene `DROP TABLE` y elimina las tablas existentes antes de crearlas. No ejecutarlo sobre una base de datos con información que se desea conservar.**

### Base existente

Si la base ya está creada, no ejecutar el script completo. Revisar primero si ya se aplicaron las migraciones incrementales:

- `sql/migracion_fase4_pagos_comprobantes.sql`
- `sql/migracion_recojo_tienda.sql`

Ejecutarlas solo cuando falten los cambios que agregan. No es necesario repetir una migración ya aplicada.

La propiedad `spring.jpa.hibernate.ddl-auto=validate` hace que Hibernate valide el esquema; no crea ni altera las tablas automáticamente.

## 5. Variables de entorno (.env)

Spring Boot no carga automáticamente un archivo `.env`. En este proyecto, `run-local.ps1` lee ese archivo, establece las variables para el proceso actual y ejecuta Gradle. No se incorpora una dependencia adicional para dotenv.

1. Copiar `.env.example` y crear un archivo llamado `.env` en la raíz del backend.
2. Completar `DB_PASSWORD` con la contraseña local de `luquitas_user`.
3. Generar una clave JWT aleatoria y reemplazar `JWT_SECRET`.

Para generar una clave aleatoria en PowerShell:

```powershell
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 48
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Copiar el resultado en `JWT_SECRET`. `JwtService` utiliza la cadena como bytes UTF-8; mantener una clave aleatoria de al menos 32 bytes.

Variables disponibles:

| Variable | Uso |
|---|---|
| `DB_URL` | URL JDBC de MySQL |
| `DB_USERNAME` | Usuario MySQL; por defecto `luquitas_user` |
| `DB_PASSWORD` | Contraseña del usuario MySQL |
| `JWT_SECRET` | Clave privada de firma/verificación JWT |
| `JWT_EXPIRATION_MS` | Duración del token en milisegundos; por defecto 3600000 |
| `APP_UPLOAD_DIR` | Carpeta de imágenes; por defecto `uploads` |

El archivo `.env` está excluido por `.gitignore`. Subir únicamente `.env.example`, nunca el archivo `.env` real.

## 6. Ejecutar el backend

Abrir PowerShell en la raíz del proyecto backend:

```powershell
Copy-Item .env.example .env
# Editar .env y completar DB_PASSWORD y JWT_SECRET
.\run-local.ps1 bootRun
```

El backend se inicia en:

```text
http://localhost:8080
```

La API se encuentra bajo:

```text
http://localhost:8080/api
```

Si PowerShell bloquea la ejecución de scripts, habilitar la política solo para la sesión actual:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\run-local.ps1 bootRun
```

También es posible configurar las variables directamente en la configuración de ejecución del IDE. En ese caso, ejecutar Gradle después de definir `DB_PASSWORD` y `JWT_SECRET` como variables del proceso.

## 7. Ejecutar pruebas

Las pruebas automatizadas se desarrollan con JUnit 5 y Mockito.

```powershell
.\run-local.ps1 test
```

El resultado debe finalizar con `BUILD SUCCESSFUL`. Para consultar el reporte HTML:

```text
build/reports/tests/test/index.html
```

El proyecto incluye el parámetro `-parameters` en la tarea `JavaCompile`, requerido para que Spring pueda resolver nombres de parámetros en determinados endpoints.

## 8. Endpoints principales

Todos los endpoints REST utilizan el prefijo `/api`.

| Módulo | Rutas principales | Uso |
|---|---|---|
| Autenticación | `/api/auth/login`, `/api/auth/perfil`, `/api/auth/registro` | Login JWT, perfil y registro |
| Productos | `/api/productos` | Catálogo y CRUD administrativo |
| Categorías | `/api/categorias` | Consulta y CRUD administrativo |
| Clientes | `/api/clientes` | Consulta administrativa de clientes |
| Contactos | `/api/contactos` | Registro público de consultas |
| Inventario | `/api/inventario`, `/api/inventario/movimientos`, `/api/inventario/entradas`, `/api/inventario/ajustes` | Existencias y Kardex |
| Pedidos | `/api/pedidos` | Creación, consulta, estados y recojo |
| Pagos | `/api/pagos` | Simulación Yape/Plin, efectivo y consultas |
| Comprobantes | `/api/comprobantes` | Consulta de comprobantes de clientes y administración |

Las operaciones administrativas requieren el rol `ADMINISTRADOR`. Los endpoints protegidos requieren el encabezado:

```http
Authorization: Bearer <token-jwt>
```

El catálogo y el registro de contactos tienen operaciones públicas definidas en `SecurityConfig`.

## 9. Pagos académicos simulados

Yape y Plin se simulan en el backend; no se conectan a bancos ni a pasarelas reales. Los códigos de prueba configurados son:

- `123456`: simula aprobación.
- `000000`: simula rechazo.

No ingresar OTP reales ni datos bancarios. El pago en efectivo queda pendiente hasta que el administrador confirme la recepción en tienda.

Los comprobantes son representaciones académicas y no documentos tributarios electrónicos autorizados por SUNAT.

## 10. Imágenes de productos

Las imágenes se almacenan en la carpeta indicada por `APP_UPLOAD_DIR` (por defecto `uploads/`). Esta carpeta está excluida de Git. Realizar copias de seguridad de sus contenidos si se desea conservar las imágenes.

## 11. Seguridad y publicación

- No usar `root` desde la aplicación.
- No subir `.env`, contraseñas ni claves JWT al repositorio.
- No compartir capturas que muestren secretos.
- Para despliegue, configurar variables equivalentes en el entorno del servidor y establecer una URL/CORS acorde al dominio publicado.
