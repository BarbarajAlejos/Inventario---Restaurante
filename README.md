# BA Inventario — v1.0.0

Primera versión pública (v1.0.0), sujeta a mejoras y modificaciones continuas.
Aplicación full stack de inventario gastronómico. Edición pública de demostración, sin datos ni credenciales de producción.

## Funcionalidades
- Inventario semanal, historial y ajustes con motivo.
- Importación de ventas PDF con formato compatible, recetas y alias.
- Cantidades decimales, alertas y reporte semanal imprimible.
- Roles ADMIN y CAJA; persistencia H2 local o PostgreSQL configurable.

## Arquitectura
React 18 / Vite → API REST Spring Boot / Java 17 → JPA / H2 o PostgreSQL. PDFBox extrae texto de documentos.

## Ejecutar en Windows (PowerShell)
Requiere JDK 17 y Node.js. Desde la raíz:
```powershell
$env:ADMIN_PASSWORD = Read-Host "Clave ADMIN"
$env:CAJA_PASSWORD = Read-Host "Clave CAJA"
cd backend
.\mvnw.cmd spring-boot:run
```
En otra terminal, desde la raíz:
```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```
Abre la dirección que indica Vite. Usa ADMIN o CAJA y la clave que configuraste. El catálogo inicial es ficticio y las existencias empiezan en cero. No uses claves de producción.

## Distribución local
`PREPARAR.cmd` compila el frontend y empaqueta el backend. Copia un runtime Java compatible en `entrega/java` y configura las variables de acceso antes de ejecutar `ABRIR.cmd`. `RESPALDAR.cmd` copia la base H2 con el servidor detenido.

## Alcance
El parser admite un formato textual específico de informe de ventas; otros formatos requieren adaptación. Aplicación local, no diseñada para exposición directa a Internet. La edición pública no es un instalador de actualización para producción.
