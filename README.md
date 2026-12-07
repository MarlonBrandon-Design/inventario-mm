# Sistema de Gestión de Inventario M&M · Tienda El Manantial

Aplicación web para el control de inventario, ventas en mostrador, mermas y compras de una tienda de barrio.
Autores del análisis y diseño: **Marlon Mier y Melissa Torres**.

- **Backend:** Java 21 + Spring Boot 3.5 (controladores REST que responden JSON, IC-02).
- **Persistencia:** DAO con JDBC sobre **MySQL 8.0 o superior** (IS-01). Cantidades y pesos en `DECIMAL(10,3)` (RD-03).
- **Vista:** HTML, CSS y JavaScript sin frameworks, servida por la misma aplicación. Es responsive: computador, tableta y celular (IU-01).
- **Seguridad:** HTTPS obligatorio (IC-01), contraseñas con BCrypt (AS-01), la sesión expira a los 30 minutos sin actividad (AS-02) y los permisos dependen del rol (RF-02).

---

## 1. Requisitos para instalarla

| Recurso | Versión | Para qué |
|---|---|---|
| Java JDK | 21 o superior | Ejecutar la aplicación |
| Apache Maven | 3.9 o superior | Compilar (o use el JAR ya compilado) |
| MySQL Server | 8.0 o superior | Base de datos |

## 2. Instalación paso a paso

```bash
# 1) Crear la base de datos, las tablas, los disparadores y los datos de demostración (como root de MySQL)
mysql -u root -p < database/01_esquema.sql
mysql -u root -p < database/02_datos_iniciales.sql
mysql -u root -p < database/00_crear_usuario.sql      # usuario mm_app que usa la aplicación

# 2) Compilar
mvn clean package

# 3) Ejecutar (https://localhost:8443)
java -jar target/inventario-mm-1.0.0.jar
```

La primera vez, la aplicación crea un certificado HTTPS autofirmado en `certificados/`. El navegador mostrará un aviso
de "conexión no privada": acéptelo para pruebas. En producción se reemplaza por un certificado real (por ejemplo, Let's Encrypt).

### Variables de configuración (opcionales)

| Variable | Valor por defecto | Descripción |
|---|---|---|
| `MM_DB_URL` | `jdbc:mysql://localhost:3306/inventario_mm?...` | Conexión a MySQL |
| `MM_DB_USUARIO` / `MM_DB_CLAVE` | `mm_app` / `mm_clave_2026` | Credenciales de MySQL |
| `MM_PUERTO` | `8443` | Puerto web |
| `MM_SSL` | `true` | `false` solo para pruebas locales sin HTTPS |
| `MM_KEYSTORE` / `MM_KEYSTORE_CLAVE` | `certificados/mm-keystore.p12` | Certificado HTTPS |
| `MM_ZONA` / `MM_ZONA_SQL` | `America/Bogota` / `-05:00` | Zona horaria de la tienda |

### Usuarios de demostración

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `Admin2026*` | ADMINISTRADOR |
| `tendero` | `Tendero2026*` | TENDERO |

Cámbielas desde el botón **Cambiar contraseña** después del primer ingreso.

### Datos de demostración

Las fechas de los lotes se calculan desde el día de la instalación, para que la demo siempre muestre alertas:
la leche tiene un lote vencido (venta bloqueada) y otro que vence en 6 días; el frijol y el huevo por unidad están bajo el mínimo;
el arroz a granel es hijo del bulto de 25 kg y el huevo por unidad es hijo del panal de 30.

---

## 3. Arquitectura (coincide con los diagramas de paquetes, componentes y despliegue)

```
Navegador (Vista)  --HTTPS + JSON-->  Controlador  -->  Modelo (4 paquetes)  -->  Persistencia (DAO)  -->  MySQL 8
```

| Capa / paquete UML | Código |
|---|---|
| **Vista** (UIlogin, UIPanelAdministrador, UIPanelTendero, UIPuntoVenta, UIRegistroMerma, UICatalogoProductos, UIInventario, UIOrdenCompra, UIRecepcionMercancia, UIAlertas, UIReportes, UIHistorialVentas, UIGestionUsuarios, UIBitacora, UIParametros) | `src/main/resources/static/` (`js/vistas/*.js`) |
| **Controlador** (ControlAcceso, ControlVenta + ControlPago, ControlCatalogo, ControlInventario + ControlMerma, ControlCompra + ControlRecepcion, ControlAlertas + ControlReportes) | `controlador/` |
| **Configuración transversal** (InterceptorSeguridad, RequiereRol, Sesion, ManejadorErrores, NegocioException, CertificadoHttps) | `config/` |
| **Modelo · Usuarios y Accesos** (Usuario, Rol, BitacoraAuditoria) | `modelo/usuarios/` |
| **Modelo · Catálogo e Inventario** (Producto, Categoria, Lote, MovimientoInventario, Merma ← hereda, Alerta) | `modelo/catalogo/` |
| **Modelo · Ventas y Recaudo** (Venta, DetalleVenta, Pago, MedioPago, EstadoVenta: PENDIENTE, COMPLETADA, CANCELADA) | `modelo/ventas/` |
| **Modelo · Compras y Proveedores** (Proveedor, OrdenCompra, DetalleOrdenCompra, RecepcionMercancia, NotaRechazoParcial, EstadoOrden: PENDIENTE, RECIBIDA_PARCIAL, RECIBIDA, CANCELADA) | `modelo/compras/` |
| **Persistencia** (ConexionBD, UsuarioDAO, BitacoraDAO, ProductoDAO, CategoriaDAO, LoteDAO, MovimientoDAO, AlertaDAO, ParametroDAO, VentaDAO, ProveedorDAO, OrdenCompraDAO, RecepcionDAO, ReporteDAO, RespaldoBD) | `persistencia/` |

Las interfaces son las del diagrama de componentes y los controladores solo dependen de ellas:
`IAutenticar` (la implementa `GestionUsuarios`), `ICobrar` (`GestionVentas`),
`ICatalogo` (`CatalogoInventario`, que agrupa `GestionCatalogo`, `GestionInventario` y `EvaluadorAlertas`)
e `IStock` (`GestionCompras`). Todos los DAO y `RespaldoBD` implementan `Repositorio`.

Atributos alineados con el diagrama de clases final: `Usuario(idUsuario, nombreUsuario, contraseñaHash, rol)` con `autenticar()`,
`Proveedor(idProveedor, empresaMarca, preventistaNombre, telefono)`, `RecepcionMercancia(pesoFacturado, pesoRecibido)` con
`hayDiscrepancia()`, `Producto.abrirEmpaque()` y `OrdenCompra.generarSugerencia()`. Al crear un producto se puede
registrar un stock inicial con su fecha de vencimiento (CUS-11).

---

## 4. Trazabilidad de requisitos

| Requisito | Dónde se cumple |
|---|---|
| RF-01 Autenticación | `ControlAcceso`, `GestionUsuarios.autenticar` |
| RF-02 Restricción por rol | `@RequiereRol` + `InterceptorSeguridad`; menú por rol en `app.js`; el Tendero no ve precios de compra |
| RF-03 Productos y categorías | `GestionCatalogo`, vista Catálogo. No se borran: se inactivan |
| RF-04 Padre-Hijo | `GestionCatalogo.validar`: no puede ser su propio padre, factor > 0, sin padres anidados |
| RF-05 / RF-07 Venta a granel | `GestionVentas.subtotal` = peso × precio; peso con 3 decimales (IH-01) |
| RF-06 Vencimiento obligatorio | Cada entrada crea un `Lote` con `fecha_vencimiento NOT NULL` |
| RF-08 Apertura de empaque | `GestionInventario.abrirEmpaque` y `Producto.calcularCostoReal`; el punto de venta lo ofrece cuando faltan unidades sueltas |
| RF-09 Pagos | `ControlPago` → `GestionVentas.confirmar`: efectivo con cambio (`Pago.valorRecibido`), transferencia con referencia; comprobante imprimible |
| RF-10 Cancelación | La venta nace PENDIENTE y no toca el stock; cancelar la deja CANCELADA |
| RF-11 Sugerencias de compra | `GestionCompras.generarSugerencias` → crear orden de compra |
| RF-12 Recepción y nota de rechazo | `GestionCompras.recibir` compara facturado con recibido y emite `NotaRechazoParcial` |
| RF-13 Stock en tiempo real | Cada venta, entrada, merma o ajuste actualiza `producto.stock_actual` y el lote dentro de una transacción |
| RF-14 Merma con tolerancia | `GestionInventario.registrarMerma`; tolerancia parametrizable entre 1 % y 3 % (por defecto 2 %) |
| RF-15 Alertas | `EvaluadorAlertas`: stock bajo, exceso en perecederos, vencimiento a menos de 10 días, lote vencido |
| RF-16 Bloqueo de caducados | Solo se venden lotes con vencimiento posterior a hoy (FEFO) |
| RF-17 Reportes | Inventario, movimientos, mermas y ventas por rango de fechas; exportación CSV e impresión a PDF |
| RN-01 Pérdida por merma | Alerta crítica si la merma del mes supera el 15 % del margen proyectado |
| IU-03 Semáforo | Rojo / amarillo / verde en catálogo, consulta e inventario |
| AS-05 Teclado | Punto de venta: F2 buscar, Enter agregar, F4 cobrar, F8 cancelar, F9 merma, E/T medio de pago |
| AS-07 Bitácora | Tabla `bitacora_auditoria` con disparadores que impiden UPDATE y DELETE |
| AS-04 Respaldos | `RespaldoBD`: mysqldump automático cada día a las 23:00 (conserva 30 copias en `respaldos/`), botón "Hacer respaldo ahora" en Parámetros, y `scripts/respaldo.sh` / `respaldo.bat` como alternativa |
| Idioma ES/EN | Botón English/Español en la barra superior (los mensajes del servidor quedan en español) |

## 5. Decisiones de interpretación

1. **RF-16:** el SRS dice "vencimiento igual o superior a la fecha actual", lo que bloquearía los productos vigentes.
   Se implementó como **vencimiento igual o anterior a hoy** (lote ya vencido), que coincide con la excepción del caso de uso
   de venta ("Fecha Vencimiento <= Fecha Actual").
2. **Porcentaje de merma (RF-14):** cantidad dada de baja ÷ stock del producto antes de la merma × 100.
3. **Margen proyectado (RN-01):** (precio de venta − precio de compra) × (stock actual + unidades vendidas en el mes + unidades perdidas por merma en el mes).
4. **Semáforo (IU-03):** rojo si el stock es 0 o hay un lote vencido; amarillo si está en o bajo el mínimo, si hay un lote a menos de 10 días de vencer o si un perecedero está en o sobre el máximo; verde en otro caso.
5. **Pasarela de pago:** fuera del alcance de la fase 1. La transferencia se registra con su número de referencia (IS-02).

## 6. Pruebas

```bash
mvn test     # 20 pruebas unitarias (JUnit 5 + Mockito) de las reglas del negocio
```

- `ReglasNegocioTest`: subtotal (RF-05), 3 decimales (IH-01), enteros por unidad, caducidad (RF-16).
- `ServiciosNegocioTest`: Padre-Hijo (RF-04), código duplicado, justificación de merma (RF-14), `Merma.excedeTolerancia`, pago insuficiente y transferencia sin referencia (RF-09), cancelar solo lo pendiente (RF-10), `Venta.calcularTotal`, factura duplicada (RF-12), `Producto.calcularCostoReal`, `Lote.diasParaVencer`.

Rendimiento medido: búsqueda de productos en 15–19 ms (RP-01, límite 2 s); 4 peticiones simultáneas × 25 con mediana de 24 ms y p95 de 34 ms (RP-02).

La matriz de trazabilidad completa y el documento de arquitectura están en la carpeta `documentacion/` del proyecto.

---

## 7. Publicar en la nube (Railway)

El proyecto trae un `Dockerfile`. En la nube el proveedor pone el HTTPS (IC-01) delante de la aplicación, que escucha HTTP en `$PORT`.
Con `MM_INICIALIZAR_BD=true` (ya viene así en la imagen) la aplicación crea las tablas, los triggers de la bitácora y los datos
iniciales la primera vez que encuentra la base vacía (clase `persistencia/InicializadorBD`). Si las tablas ya existen no toca nada.

1. Crear una cuenta en https://railway.com (se puede entrar con GitHub). La prueba gratuita da 5 USD por 30 días, sin tarjeta.
2. **New Project → Deploy from GitHub repo** y elegir este repositorio. Railway detecta el `Dockerfile`.
3. En el mismo proyecto: **+ New → Database → MySQL**.
4. En el servicio de la aplicación, pestaña **Variables**, agregar:

   | Variable | Valor |
   |---|---|
   | `MM_DB_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useSSL=false&allowPublicKeyRetrieval=true` |
   | `MM_DB_USUARIO` | `${{MySQL.MYSQLUSER}}` |
   | `MM_DB_CLAVE` | `${{MySQL.MYSQLPASSWORD}}` |

5. **Settings → Networking → Generate Domain**. Esa es la URL pública (https://…up.railway.app).
6. Entrar con admin / Admin2026* y **cambiar las contraseñas de admin y tendero** en Gestión de usuarios, porque la URL es pública.

Nota: los respaldos (AS-04) se guardan dentro del contenedor y se pierden al volver a desplegar; para producción se montaría un volumen.
