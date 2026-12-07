-- =====================================================================
--  Datos iniciales y de demostracion - Inventario M&M
--  Usuarios por defecto (cambie las contrasenas al primer ingreso):
--    admin    / Admin2026*    (ADMINISTRADOR)
--    tendero  / Tendero2026*  (TENDERO)
-- =====================================================================
USE inventario_mm;

INSERT INTO usuario (nombre_usuario, nombre_completo, password_hash, rol) VALUES
 ('admin',   'Administrador de la tienda', '$2a$10$9nF38VlmDV37dE3Bhoy0BettcG1a1nw3xOOSfG/VTcX.ypFzELU92', 'ADMINISTRADOR'),
 ('tendero', 'Tendero de mostrador',       '$2a$10$LUMA4O23h0.nZ5LdPCH.He.XpRIWYwo4DSSe0ys4AwlCxrl9xuhmS', 'TENDERO');

INSERT INTO categoria (nombre, descripcion) VALUES
 ('Granos',  'Arroz, frijol, lenteja y similares'),
 ('Lacteos', 'Leche, queso, yogur'),
 ('Bebidas', 'Gaseosas, jugos y agua'),
 ('Aseo',    'Productos de limpieza y aseo personal'),
 ('Aceites', 'Aceites y grasas'),
 ('Huevos',  'Huevos por panal y por unidad');

INSERT INTO proveedor (nit, nombre, telefono, email) VALUES
 ('900123456-1', 'Distribuidora La Cosecha', '3001234567', 'pedidos@lacosecha.example'),
 ('800987654-2', 'Lacteos del Valle',        '3109876543', 'ventas@lacteosvalle.example'),
 ('901555222-3', 'Avicola San Jose',         '3205552222', 'avicola@sanjose.example');

-- Productos (id fijo para enlazar Padre-Hijo)
INSERT INTO producto (id, codigo, nombre, categoria_id, proveedor_id, unidad_medida, es_fraccionado, es_perecedero,
                      precio_compra, precio_venta, stock_actual, stock_minimo, stock_maximo,
                      producto_padre_id, factor_conversion) VALUES
 (1, '7701001000011', 'Arroz bulto x 25 kg',        1, 1, 'UNIDAD', FALSE, FALSE, 70000, 85000, 0, 1, 10, NULL, NULL),
 (2, '7701001000028', 'Arroz a granel (kg)',        1, 1, 'KG',     TRUE,  FALSE,  2800,  4000, 0, 5, 60, 1, 25.000),
 (3, '7701002000017', 'Frijol a granel (kg)',       1, 1, 'KG',     TRUE,  FALSE,  6500,  9000, 0, 3, 40, NULL, NULL),
 (4, '7702001000014', 'Leche entera 1 L',           2, 2, 'UNIDAD', FALSE, TRUE,   3200,  4200, 0, 12, 48, NULL, NULL),
 (5, '7702002000011', 'Queso campesino (kg)',       2, 2, 'KG',     TRUE,  TRUE,  16000, 22000, 0, 1, 8, NULL, NULL),
 (6, '7703001000010', 'Gaseosa 1.5 L',              3, 1, 'UNIDAD', FALSE, FALSE,  3500,  5000, 0, 6, 36, NULL, NULL),
 (7, '7704001000017', 'Jabon de barra',             4, 1, 'UNIDAD', FALSE, FALSE,  1800,  2800, 0, 10, 60, NULL, NULL),
 (8, '7705001000013', 'Aceite a granel (L)',        5, 1, 'L',      TRUE,  FALSE,  7500, 10500, 0, 4, 40, NULL, NULL),
 (9, '7706001000010', 'Huevos panal x 30',          6, 3, 'UNIDAD', FALSE, TRUE,  13500, 16500, 0, 2, 12, NULL, NULL),
 (10,'7706002000017', 'Huevo por unidad',           6, 3, 'UNIDAD', FALSE, TRUE,    450,   600, 0, 30, 90, 9, 30.000);

-- Lotes iniciales (fechas relativas a hoy para que la demo muestre alertas)
INSERT INTO lote (producto_id, codigo_lote, fecha_vencimiento, cantidad_inicial, cantidad_disponible, costo_unitario) VALUES
 (1, 'ARZ-B-01', DATE_ADD(CURDATE(), INTERVAL 300 DAY),  4,      4,      70000),
 (2, 'ARZ-G-01', DATE_ADD(CURDATE(), INTERVAL 280 DAY), 12.500, 12.500,  2800),
 (3, 'FRJ-G-01', DATE_ADD(CURDATE(), INTERVAL 200 DAY),  2.750,  2.750,  6500),
 (4, 'LCH-01',   DATE_ADD(CURDATE(), INTERVAL 6 DAY),   20,     20,      3200),
 (4, 'LCH-00',   DATE_SUB(CURDATE(), INTERVAL 1 DAY),    3,      3,      3200),
 (5, 'QSO-01',   DATE_ADD(CURDATE(), INTERVAL 12 DAY),   3.200,  3.200, 16000),
 (6, 'GAS-01',   DATE_ADD(CURDATE(), INTERVAL 180 DAY), 40,     40,      3500),
 (7, 'JAB-01',   DATE_ADD(CURDATE(), INTERVAL 720 DAY), 25,     25,      1800),
 (8, 'ACE-G-01', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 18.000, 18.000,  7500),
 (9, 'HUE-P-01', DATE_ADD(CURDATE(), INTERVAL 20 DAY),   5,      5,     13500),
 (10,'HUE-U-01', DATE_ADD(CURDATE(), INTERVAL 18 DAY),   0,      0,       450);

-- El stock del producto es la suma de sus lotes
UPDATE producto p SET stock_actual = (SELECT COALESCE(SUM(l.cantidad_disponible),0) FROM lote l WHERE l.producto_id = p.id);

-- Movimiento de entrada inicial por cada lote con existencias
INSERT INTO movimiento_inventario (producto_id, lote_id, tipo, cantidad, stock_resultante, costo_unitario, referencia, motivo, usuario_id)
SELECT l.producto_id, l.id, 'ENTRADA', l.cantidad_inicial, l.cantidad_inicial, l.costo_unitario, 'INV-INICIAL', 'Inventario inicial', 1
FROM lote l WHERE l.cantidad_inicial > 0;
