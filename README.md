# Inventario de Arepas de Medellín — proyecto unificado

Incluye el Maven Wrapper y `pom.xml` del proyecto anterior, el backend Java nuevo y el frontend React + Vite nuevo. El código Java anterior fue sustituido completamente para evitar controladores y servicios duplicados.

## Configuración inicial
1. Abre esta carpeta en Visual Studio Code.
2. Abre `backend/src/main/resources/application.properties`.
3. Reemplaza `CAMBIA_ESTA_CONTRASENA_POR_LA_TUYA` por la contraseña local del usuario PostgreSQL `postgres`. No compartas ni publiques esa contraseña.
4. En pgAdmin, verifica que exista la base de datos `inventario_restaurante`.

## Ejecutar backend
En una terminal PowerShell de VS Code:
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
Deja esa terminal abierta. El backend debe iniciar en `http://localhost:8080`.

## Ejecutar frontend
Abre una segunda terminal de VS Code:
```powershell
cd frontend
npm install
npm run dev
```
Abre la URL que indique Vite, normalmente `http://localhost:5173`.

## Datos existentes
Se conserva `spring.jpa.hibernate.ddl-auto=update`. No borra automáticamente las tablas, pero el modelo nuevo es distinto del anterior. Haz una copia de seguridad de la base de datos antes de usarla con información que quieras conservar.
La carga inicial está habilitada con `app.seed.enabled=true`. No ejecutes `TRUNCATE`, `DROP` ni borres la base de datos salvo que hayas confirmado que puedes perder esos datos.

## Nota de compilación
El código nuevo no pudo compilarse aquí contra Maven Central. En la primera ejecución Maven descargará dependencias. Si aparece `BUILD FAILURE`, copia el error completo para revisarlo; no cambies versiones ni borres archivos por tu cuenta.


## Inicio de sesión y permisos

La aplicación usa una sola base de datos y un solo inventario compartido. Los dos accesos iniciales son:

- `CAJA` / `123`: inventario y carga de ventas.
- `ADMIN` / `1301`: acceso completo, incluidos productos, recetas y pendientes.

Las contraseñas se convierten a hash PBKDF2 al iniciar el backend. Para cambiar las claves, modifica `app.auth.caja-password` y `app.auth.admin-password` en `backend/src/main/resources/application.properties`, o define las variables de entorno `CAJA_PASSWORD` y `ADMIN_PASSWORD`. No compartas ese archivo si contiene claves propias.

Cada cambio manual de Sale o Queda exige un motivo. El historial se consulta desde el botón **Ver novedades** de cada producto. Los registros nuevos guardan tipo de cambio, cantidades anterior/nueva, motivo, usuario y fecha/hora. Los ajustes antiguos se conservan; como antes no se guardaba el usuario, aparecen como **Registro anterior**.

### Arrancar en Windows

Terminal 1:
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Terminal 2:
```powershell
cd frontend
npm.cmd run dev
```

Abrir `http://localhost:5173`.

## Actualización de diciembre: decimales, Viene editable y permisos de Productos

Antes de iniciar esta versión, realiza una copia de seguridad de la base de datos PostgreSQL. Después, abre pgAdmin, selecciona `inventario_restaurante` y ejecuta una sola vez el archivo `MIGRACION_AJUSTES_DICIEMBRE.sql`. Esta migración convierte los stocks de productos a decimales, agrega el indicador para conservar un Viene editado y permite guardar ajustes sin comentario.

En esta versión, CAJA puede consultar Productos y editar únicamente el stock inicial. ADMIN conserva la administración completa del catálogo y puede cargar varios productos en una sola operación desde la tabla de carga múltiple.
