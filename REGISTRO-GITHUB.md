# Registro de esta actualización

Aplicar el ZIP sobre 1. DESARROLLO(3), con backend y frontend detenidos y respaldo previo. No aplicar los dos parches anteriores por separado.

Después de validar, desde el repositorio local, comprobar `git status` y `git remote -v`. Crear una rama `feature/productos-limpieza` desde la rama de desarrollo correspondiente. No usar `git add .`.

Registrar cambios mediante los siguientes comandos PowerShell (revisar cada diff antes de confirmar):

```powershell
git switch -c feature/productos-limpieza
git add backend/src/main/java/com/inventario/backend/config/AutenticacionConfig.java backend/src/main/java/com/inventario/backend/controller/ProductoController.java backend/src/main/java/com/inventario/backend/controller/GrupoProductoController.java backend/src/main/java/com/inventario/backend/service/ProductoService.java frontend/src/pages/Productos.jsx
git commit -m "feat(products): ampliar permisos de caja y editar catalogo"
git add backend/src/main/java/com/inventario/backend/model/LimpiezaInventario.java backend/src/main/java/com/inventario/backend/repository/LimpiezaInventarioRepository.java backend/src/main/java/com/inventario/backend/repository/AjusteRepository.java backend/src/main/java/com/inventario/backend/service/InventarioService.java backend/src/main/java/com/inventario/backend/controller/InventarioController.java frontend/src/pages/Inventario.jsx frontend/src/api.js
git commit -m "feat(inventory): limpiar dia y recuperar valores anteriores"
git add CHANGELOG.md REGISTRO-GITHUB.md
git commit -m "docs: registrar actualizacion de productos e inventario"
git push -u origin feature/productos-limpieza
```

El archivo api.js integra ambas funcionalidades; los commits son grupos de cambios, no versiones independientes ejecutables. No publicar main ni release hasta validar. Nunca subir datos, respaldos, credenciales ni PDFs reales. Si ya existe CHANGELOG.md, integrar esta entrada sin borrar el historial.
