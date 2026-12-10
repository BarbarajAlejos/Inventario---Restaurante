# Historial de cambios — BA Gestión Empresarial

## v1.1.0 — En desarrollo (2026-12-10)

- Productos: edición de nombres, reasignación de grupos y acceso completo para CAJA.
- Grupos: edición de nombres conservando orden y asociaciones.
- Inventario: limpieza diaria selectiva y recuperación persistente; protección de ventas y bloqueo por movimientos posteriores.
- Recetas: acceso exclusivo de ADMIN.
- Eliminación de semanas: excluida de esta entrega.
- Validación pendiente: compilación, PostgreSQL, H2 y pruebas funcionales.
# Historial de versiones

## 1.0.0
- Edición pública con catálogo ficticio y claves externas.
- Inventario semanal, importación PDF, recetas, roles, ajustes y persistencia local.
## Actualización del cierre de caja · diciembre de 2026

- Registro por operación, borrador persistente y revisiones justificadas con nuevas confirmaciones.
- Detalle individual de PDF, ventas del día, ventas del periodo y asignación única por documento.
- Responsables administrables, confirmación con PIN individual o justificación manual y conservación de la firma histórica.
- Compatibilidad de lectura con el conteo histórico de once campos y el formulario de nueve campos de fase 1.
- Base para mañana, conteos sin venta conocida, gastos, pagos electrónicos y conceptos adicionales incluidos en el informe de cierre.
- Arranque local con catálogo preexistente sin marcador y escritura inmediata de transacciones H2.



## Corrección del importe total del POS · 9 de diciembre de 2026

El lector de venta total admite el pie del POS con SUBTOTAL, TOTAL, VENTA e importes en líneas separadas. Conserva la lectura en una línea. El contenido del nuevo JAR difiere del anterior únicamente en TotalPos.class.


## Cierre de caja · validación del 9 de diciembre de 2026

Informe de caja A4 rediseñado: resumen del cuadre, documentos individuales con turno y pertenencia al periodo, acumulado diario, efectivo registrado, conceptos, bases y responsables. La comparación del JAR con la entrega previa mostró cambios únicamente en el frontend empaquetado.


## Confirmación individual · 9 de diciembre de 2026

Distribución en dos mitades y resultado debajo en formulario y PDF. Confirmación individual por responsable, con validación del PIN en servidor y justificación para la firma manual. Lectura de las confirmaciones anteriores.


## Presentación del total diario

Se retiró el indicador «Ventas del periodo» del formulario y del PDF. Cada documento del cierre se identifica como «En este cierre».
