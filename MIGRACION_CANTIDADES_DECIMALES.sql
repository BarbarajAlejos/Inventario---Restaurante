-- Migración segura: convierte cantidades de receta e inventario a decimales.
-- Ejecutar una sola vez en la base inventario_restaurante (pgAdmin > Query Tool).
ALTER TABLE receta_detalle
  ALTER COLUMN cantidad TYPE numeric(12,3) USING cantidad::numeric;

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
