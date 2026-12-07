-- Ejecutar UNA vez como root de MySQL para crear el usuario de la aplicacion.
-- Cambie la contrasena y use la misma en la variable MM_DB_CLAVE.
CREATE USER IF NOT EXISTS 'mm_app'@'localhost' IDENTIFIED BY 'mm_clave_2026';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, DROP, TRIGGER, REFERENCES, LOCK TABLES
  ON inventario_mm.* TO 'mm_app'@'localhost';
FLUSH PRIVILEGES;
