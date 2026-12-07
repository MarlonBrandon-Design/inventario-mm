-- =====================================================================
--  Sistema de Gestion de Inventario M&M - Tienda El Manantial
--  Autores: Marlon Mier y Melissa Torres
--  Motor: MySQL 8.0 o superior (IS-01)
--  Cantidades, pesos y volumenes en DECIMAL(10,3) (RD-03)
-- =====================================================================
CREATE DATABASE IF NOT EXISTS inventario_mm
  CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci;
USE inventario_mm;

-- ---------------------------------------------------------------------
-- Paquete: Usuarios y Accesos
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre_usuario  VARCHAR(50)  NOT NULL UNIQUE,
  nombre_completo VARCHAR(120) NOT NULL,
  password_hash   VARCHAR(100) NOT NULL,              -- BCrypt (AS-01)
  rol             ENUM('ADMINISTRADOR','TENDERO') NOT NULL,
  activo          BOOLEAN NOT NULL DEFAULT TRUE,
  creado_en       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE bitacora_auditoria (                     -- AS-07
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  usuario_id  BIGINT NOT NULL,
  accion      VARCHAR(40)  NOT NULL,
  entidad     VARCHAR(40)  NOT NULL,
  entidad_id  BIGINT NULL,
  detalle     VARCHAR(500) NOT NULL,
  fecha       DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_bitacora_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Paquete: Compras y Proveedores (proveedor se crea antes que producto)
-- ---------------------------------------------------------------------
CREATE TABLE proveedor (                              -- clase Proveedor
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,   -- idProveedor
  empresa_marca       VARCHAR(120) NOT NULL UNIQUE,         -- empresaMarca
  preventista_nombre  VARCHAR(120) NULL,                    -- preventistaNombre
  telefono            VARCHAR(30)  NULL,
  activo              BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Paquete: Catalogo e Inventario
-- ---------------------------------------------------------------------
CREATE TABLE categoria (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre      VARCHAR(60)  NOT NULL UNIQUE,
  descripcion VARCHAR(200) NULL,
  activa      BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE producto (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo            VARCHAR(40)  NOT NULL UNIQUE,      -- codigo de barras / SKU
  nombre            VARCHAR(120) NOT NULL,
  categoria_id      BIGINT NOT NULL,
  proveedor_id      BIGINT NULL,
  unidad_medida     ENUM('UNIDAD','KG','L') NOT NULL DEFAULT 'UNIDAD',
  es_fraccionado          BOOLEAN NOT NULL DEFAULT FALSE,     -- se vende por peso (3 decimales)
  es_perecedero     BOOLEAN NOT NULL DEFAULT FALSE,
  precio_compra     DECIMAL(12,2) NOT NULL,
  precio_venta      DECIMAL(12,2) NOT NULL,
  stock_actual      DECIMAL(10,3) NOT NULL DEFAULT 0,
  stock_minimo      DECIMAL(10,3) NOT NULL DEFAULT 0,
  stock_maximo      DECIMAL(10,3) NOT NULL DEFAULT 0,
  producto_padre_id BIGINT NULL,                        -- RF-04: empaque mayorista (no puede ser el mismo producto: se valida en la capa de negocio)
  factor_conversion DECIMAL(10,3) NULL,                 -- unidades de hijo por 1 padre
  activo            BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT fk_producto_categoria FOREIGN KEY (categoria_id) REFERENCES categoria(id),
  CONSTRAINT fk_producto_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedor(id),
  CONSTRAINT fk_producto_padre FOREIGN KEY (producto_padre_id) REFERENCES producto(id),
  CONSTRAINT ck_producto_factor CHECK (factor_conversion IS NULL OR factor_conversion > 0),
  CONSTRAINT ck_producto_stock CHECK (stock_actual >= 0),
  INDEX idx_producto_nombre (nombre)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Paquete: Compras y Proveedores
-- ---------------------------------------------------------------------
CREATE TABLE orden_compra (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  proveedor_id  BIGINT NOT NULL,
  usuario_id    BIGINT NOT NULL,
  fecha         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  estado        ENUM('PENDIENTE','RECIBIDA_PARCIAL','RECIBIDA','CANCELADA') NOT NULL DEFAULT 'PENDIENTE',
  total         DECIMAL(14,2) NOT NULL DEFAULT 0,
  observaciones VARCHAR(300) NULL,
  CONSTRAINT fk_oc_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedor(id),
  CONSTRAINT fk_oc_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id)
) ENGINE=InnoDB;

CREATE TABLE detalle_orden_compra (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  orden_compra_id BIGINT NOT NULL,
  producto_id     BIGINT NOT NULL,
  cantidad        DECIMAL(10,3) NOT NULL,
  costo_unitario  DECIMAL(12,2) NOT NULL,
  CONSTRAINT fk_doc_orden FOREIGN KEY (orden_compra_id) REFERENCES orden_compra(id) ON DELETE CASCADE,
  CONSTRAINT fk_doc_producto FOREIGN KEY (producto_id) REFERENCES producto(id),
  CONSTRAINT ck_doc_cantidad CHECK (cantidad > 0)
) ENGINE=InnoDB;

CREATE TABLE recepcion_mercancia (                    -- RF-12
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  orden_compra_id  BIGINT NULL,
  proveedor_id     BIGINT NOT NULL,
  numero_documento VARCHAR(40) NOT NULL,                 -- factura o remision
  usuario_id       BIGINT NOT NULL,
  fecha            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  peso_facturado   DECIMAL(10,3) NOT NULL DEFAULT 0,      -- pesoFacturado (RF-12)
  peso_recibido    DECIMAL(10,3) NOT NULL DEFAULT 0,      -- pesoRecibido (RF-12)
  total            DECIMAL(14,2) NOT NULL DEFAULT 0,
  CONSTRAINT fk_rec_orden FOREIGN KEY (orden_compra_id) REFERENCES orden_compra(id),
  CONSTRAINT fk_rec_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedor(id),
  CONSTRAINT fk_rec_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id),
  CONSTRAINT uq_rec_documento UNIQUE (proveedor_id, numero_documento)  -- documento duplicado
) ENGINE=InnoDB;

CREATE TABLE nota_rechazo_parcial (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  recepcion_id        BIGINT NOT NULL,
  producto_id         BIGINT NOT NULL,
  cantidad_facturada  DECIMAL(10,3) NOT NULL,
  cantidad_recibida   DECIMAL(10,3) NOT NULL,
  diferencia          DECIMAL(10,3) NOT NULL,
  valor_diferencia    DECIMAL(14,2) NOT NULL,
  motivo              VARCHAR(300) NOT NULL,
  fecha               DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_nrp_recepcion FOREIGN KEY (recepcion_id) REFERENCES recepcion_mercancia(id),
  CONSTRAINT fk_nrp_producto FOREIGN KEY (producto_id) REFERENCES producto(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Lotes, movimientos, mermas y alertas
-- ---------------------------------------------------------------------
CREATE TABLE lote (                                   -- RF-06
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  producto_id         BIGINT NOT NULL,
  codigo_lote         VARCHAR(40) NOT NULL,
  fecha_vencimiento   DATE NOT NULL,
  cantidad_inicial    DECIMAL(10,3) NOT NULL,
  cantidad_disponible DECIMAL(10,3) NOT NULL,
  costo_unitario      DECIMAL(12,2) NOT NULL,
  fecha_ingreso       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  recepcion_id        BIGINT NULL,
  CONSTRAINT fk_lote_producto FOREIGN KEY (producto_id) REFERENCES producto(id),
  CONSTRAINT fk_lote_recepcion FOREIGN KEY (recepcion_id) REFERENCES recepcion_mercancia(id),
  CONSTRAINT ck_lote_disponible CHECK (cantidad_disponible >= 0),
  INDEX idx_lote_vencimiento (producto_id, fecha_vencimiento)
) ENGINE=InnoDB;

CREATE TABLE movimiento_inventario (                  -- RF-13
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  producto_id      BIGINT NOT NULL,
  lote_id          BIGINT NULL,
  tipo             ENUM('ENTRADA','SALIDA_VENTA','MERMA','AJUSTE_POSITIVO','AJUSTE_NEGATIVO',
                        'APERTURA_PADRE','APERTURA_HIJO') NOT NULL,
  cantidad         DECIMAL(10,3) NOT NULL,
  stock_resultante DECIMAL(10,3) NOT NULL,
  costo_unitario   DECIMAL(12,2) NOT NULL DEFAULT 0,
  referencia       VARCHAR(60)  NULL,                   -- p. ej. VENTA-15, REC-3
  motivo           VARCHAR(300) NULL,
  usuario_id       BIGINT NOT NULL,
  fecha            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_mov_producto FOREIGN KEY (producto_id) REFERENCES producto(id),
  CONSTRAINT fk_mov_lote FOREIGN KEY (lote_id) REFERENCES lote(id),
  CONSTRAINT fk_mov_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id),
  INDEX idx_mov_fecha (fecha),
  INDEX idx_mov_producto_fecha (producto_id, fecha)
) ENGINE=InnoDB;

-- Merma hereda de MovimientoInventario (tabla por subclase)
CREATE TABLE merma (                                  -- RF-14
  movimiento_id     BIGINT PRIMARY KEY,
  causa             ENUM('DERRAME','DANO','VENCIMIENTO','MANIPULACION','OTRA') NOT NULL,
  porcentaje        DECIMAL(6,3) NOT NULL,
  costo_perdida     DECIMAL(14,2) NOT NULL,
  supera_tolerancia BOOLEAN NOT NULL DEFAULT FALSE,
  justificacion     VARCHAR(300) NULL,
  CONSTRAINT fk_merma_movimiento FOREIGN KEY (movimiento_id) REFERENCES movimiento_inventario(id)
) ENGINE=InnoDB;

CREATE TABLE alerta (                                 -- RF-15
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  producto_id BIGINT NOT NULL,
  lote_id     BIGINT NULL,
  tipo        ENUM('STOCK_BAJO','STOCK_EXCESO','PROXIMO_VENCER','LOTE_VENCIDO',
                   'MERMA_TOLERANCIA','MERMA_CRITICA') NOT NULL,
  nivel       ENUM('ROJO','AMARILLO') NOT NULL,
  mensaje     VARCHAR(300) NOT NULL,
  fecha       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  leida    BOOLEAN NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_alerta_producto FOREIGN KEY (producto_id) REFERENCES producto(id),
  CONSTRAINT fk_alerta_lote FOREIGN KEY (lote_id) REFERENCES lote(id),
  INDEX idx_alerta_pendiente (leida, tipo)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Paquete: Ventas y Recaudo
-- ---------------------------------------------------------------------
CREATE TABLE venta (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  usuario_id  BIGINT NOT NULL,
  fecha       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  total       DECIMAL(14,2) NOT NULL DEFAULT 0,
  estado      ENUM('PENDIENTE','COMPLETADA','CANCELADA') NOT NULL DEFAULT 'PENDIENTE',
  CONSTRAINT fk_venta_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id),
  INDEX idx_venta_fecha (fecha)
) ENGINE=InnoDB;

CREATE TABLE detalle_venta (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  venta_id        BIGINT NOT NULL,
  producto_id     BIGINT NOT NULL,
  cantidad        DECIMAL(10,3) NOT NULL,             -- peso con 3 decimales o unidades
  precio_unitario DECIMAL(12,2) NOT NULL,
  subtotal        DECIMAL(14,2) NOT NULL,             -- Subtotal = cantidad x precio (RF-05)
  CONSTRAINT fk_dv_venta FOREIGN KEY (venta_id) REFERENCES venta(id),
  CONSTRAINT fk_dv_producto FOREIGN KEY (producto_id) REFERENCES producto(id),
  CONSTRAINT ck_dv_cantidad CHECK (cantidad > 0)
) ENGINE=InnoDB;

CREATE TABLE pago (                                   -- RF-09
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  venta_id        BIGINT NOT NULL UNIQUE,
  medio           ENUM('EFECTIVO','TRANSFERENCIA') NOT NULL,
  monto           DECIMAL(14,2) NOT NULL,
  valor_recibido  DECIMAL(14,2) NULL,
  cambio          DECIMAL(14,2) NULL,
  referencia      VARCHAR(60) NULL,                   -- IS-02: referencia de la transferencia
  fecha           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_pago_venta FOREIGN KEY (venta_id) REFERENCES venta(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Parametros del sistema
-- ---------------------------------------------------------------------
CREATE TABLE parametro (
  clave       VARCHAR(40) PRIMARY KEY,
  valor       VARCHAR(100) NOT NULL,
  descripcion VARCHAR(200) NOT NULL
) ENGINE=InnoDB;

INSERT INTO parametro (clave, valor, descripcion) VALUES
 ('TOLERANCIA_MERMA_PCT', '2.0',  'Tolerancia de merma por registro, entre 1% y 3% (RF-14)'),
 ('DIAS_ALERTA_VENCIMIENTO', '10', 'Dias antes del vencimiento para alertar (RF-15)'),
 ('LIMITE_MERMA_MARGEN_PCT', '15', 'Porcentaje del margen proyectado que dispara alerta critica (RN-01)');

-- ---------------------------------------------------------------------
-- Bitacora inalterable (AS-07): se impide modificar o borrar registros
-- ---------------------------------------------------------------------
DELIMITER $$
CREATE TRIGGER trg_bitacora_no_update BEFORE UPDATE ON bitacora_auditoria
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'La bitacora de auditoria es inalterable';
END$$
CREATE TRIGGER trg_bitacora_no_delete BEFORE DELETE ON bitacora_auditoria
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'La bitacora de auditoria es inalterable';
END$$
DELIMITER ;
