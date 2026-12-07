-- La aplicación también aplica estas columnas automáticamente porque
-- spring.jpa.hibernate.ddl-auto=update. Este script es informativo/opcional.
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS tipo VARCHAR(30);
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS usuario VARCHAR(30);
