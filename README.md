# BA Gestion Empresarial

Sistema de gestion empresarial orientado a la automatizacion
de inventarios, ventas y operaciones de caja.

## Version 1.1.0

### Funcionalidades

- Gestion de inventario semanal.
- Procesamiento automatizado de documentos PDF del POS.
- Control de productos, grupos y recetas.
- Gestion de productos activos e inactivos.
- Limpieza diaria de inventario con recuperacion.
- Cierre de caja y conciliacion financiera.
- Historial de operaciones de caja.
- Autenticacion y permisos por roles.
- Generacion de informes PDF.
- Identidad visual corporativa.

### Tecnologias

- Java y Spring Boot
- React y Vite
- PostgreSQL y H2
- Maven
- Git y GitHub

### Configuracion

Copiar application.example.properties como application.properties
y configurar las variables de entorno DB_PASSWORD,
CAJA_PASSWORD y ADMIN_PASSWORD.

Utilizar una base de datos independiente para las pruebas.

### Ejecucion

Backend:

    cd backend
    .\mvnw.cmd spring-boot:run

Frontend:

    cd frontend
    npm ci
    npm run dev

### Pruebas

Backend:

    .\mvnw.cmd clean test

Frontend:

    node --test tests/cuadre.test.mjs

### Privacidad

La edicion publica utiliza datos ficticios.
Los datos operativos, credenciales y respaldos privados
no forman parte de la distribucion publica actual.

### Autora

Barbara Alejos - Ingenieria de Sistemas.
