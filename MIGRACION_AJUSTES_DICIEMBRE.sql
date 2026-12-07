-- Ejecutar UNA SOLA VEZ en pgAdmin > inventario_restaurante > Query Tool.
-- Antes de ejecutarlo, crear una copia de seguridad de la base de datos.
-- Convierte stocks de productos, recetas e inventario a decimales y habilita Viene editable.

ALTER TABLE receta_detalle
  ALTER COLUMN cantidad TYPE numeric(12,3) USING cantidad::numeric;

ALTER TABLE productos
  ALTER COLUMN stock_actual TYPE numeric(12,3) USING stock_actual::numeric,
  ALTER COLUMN stock_minimo TYPE numeric(12,3) USING stock_minimo::numeric;

ALTER TABLE inventario_diario
  ADD COLUMN IF NOT EXISTS viene_editado boolean NOT NULL DEFAULT false;

ALTER TABLE ajustes
  ALTER COLUMN motivo DROP NOT NULL;

-- Asegura precisión decimal en los campos de inventario y bitácora.
ALTER TABLE inventario_diario
  ALTER COLUMN stock_inicial TYPE numeric(12,3) USING stock_inicial::numeric,
  ALTER COLUMN entradas TYPE numeric(12,3) USING entradas::numeric,
  ALTER COLUMN salidas TYPE numeric(12,3) USING salidas::numeric,
  ALTER COLUMN salidas_manuales TYPE numeric(12,3) USING salidas_manuales::numeric,
  ALTER COLUMN ajuste TYPE numeric(12,3) USING ajuste::numeric,
  ALTER COLUMN stock_final TYPE numeric(12,3) USING stock_final::numeric;

ALTER TABLE ajustes
  ALTER COLUMN cantidad_calculada TYPE numeric(12,3) USING cantidad_calculada::numeric,
  ALTER COLUMN cantidad_real TYPE numeric(12,3) USING cantidad_real::numeric;
