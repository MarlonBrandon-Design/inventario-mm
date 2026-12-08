// Restriccion de idioma (SRS 2.4): frases de las vistas en ingles.
// La clave es el texto en espanol tal como aparece en pantalla; i18n.js las aplica cuando el idioma es ingles.
export const FRASES = {
  // Panel del administrador
  'Así va la tienda hoy y en lo que lleva el mes.': 'How the store is doing today and so far this month.',
  'Nueva venta': 'New sale', 'Registrar entrada': 'Receive goods', 'Pedir a proveedores': 'Order from suppliers',
  'Ventas de hoy': "Today's sales", 'Ventas del mes': 'Sales this month', 'Valor del inventario (costo)': 'Inventory value (cost)',
  'Pérdida por merma del mes': 'Shrinkage loss this month', 'Productos en o bajo el mínimo': 'Products at or below minimum',
  'Alertas pendientes': 'Pending alerts', 'Ver sugerencias de compra': 'See purchase suggestions', 'Revisar alertas': 'Review alerts',
  'Ventas de los últimos 7 días': 'Sales in the last 7 days', 'Alertas recientes': 'Recent alerts', 'Sin alertas pendientes.': 'No pending alerts.',
  // Tipos de alerta y semaforo
  'Stock bajo': 'Low stock', 'Exceso de stock': 'Overstock', 'Próximo a vencer': 'Expiring soon', 'Lote vencido': 'Expired batch',
  'Merma fuera de tolerancia': 'Shrinkage over tolerance', 'Pérdida crítica por merma': 'Critical shrinkage loss',
  'Crítico': 'Critical', 'Atención': 'Warning', 'Óptimo': 'Optimal', 'Rojo': 'Red', 'Amarillo': 'Yellow', 'Verde': 'Green',
  'Stock optimo': 'Optimal stock', 'Lote proximo a vencer': 'Batch expiring soon', 'Perecedero en o sobre el stock maximo': 'Perishable at or above maximum stock', 'En o bajo el stock minimo': 'At or below minimum stock', 'Tiene lote caducado': 'Has an expired batch',
  'Sin existencias': 'Out of stock', 'Caducado': 'Expired', 'Pendientes': 'Pending', 'Todas': 'All', 'Todos': 'All',
  'Evaluar ahora': 'Evaluate now', 'Sin alertas': 'No alerts', 'Sin alertas .': 'No alerts.', 'Sin alertas pendientes': 'No pending alerts',
  'El sistema evalúa las alertas después de cada movimiento y cada hora. Las de stock y vencimiento se cierran solas cuando la condición desaparece.':
    'Alerts are evaluated after every movement and every hour. Stock and expiry alerts close by themselves when the condition goes away.',
  // Punto de venta
  'Escanee o digite el código y presione Enter, busque por nombre o toque un producto. A granel: digite el peso de la báscula (3 decimales).':
    'Scan or type the code and press Enter, search by name, or tap a product. Bulk items: type the weight from the scale (3 decimals).',
  'buscar': 'search', 'agregar': 'add', 'cobrar': 'charge', 'cancelar': 'cancel', 'merma': 'shrinkage', 'cerrar': 'close',
  'Digite la cantidad o el peso.': 'Type the quantity or weight.',
  'Producto no encontrado. Verifique el código o el nombre.': 'Product not found. Check the code or the name.',
  '¿Cancelar la venta y vaciar el carrito? El stock no se modifica.': 'Cancel the sale and empty the cart? Stock is not changed.',
  'Comprobante de venta no fiscal': 'Non-fiscal sales receipt', '¡Gracias por su compra!': 'Thank you for your purchase!',
  // Consulta del tendero
  'Rojo: sin existencias o con lote caducado. Amarillo: en el mínimo o próximo a vencer. Verde: óptimo.':
    'Red: out of stock or with an expired batch. Yellow: at the minimum or expiring soon. Green: optimal.',
  'Empaque padre': 'Parent pack', 'Sugerencias de compra': 'Purchase suggestions', '(productos en o bajo el mínimo)': '(products at or below minimum)',
  'Sugerido': 'Suggested', 'Ningún producto está en o por debajo de su stock mínimo.': 'No product is at or below its minimum stock.',
  // Inventario
  'Existencias': 'Stock on hand', 'Movimientos': 'Movements', 'Mín / Máx': 'Min / Max', 'Mín': 'Min', 'Máx': 'Max',
  'Valor (costo)': 'Value (cost)', 'Valor costo': 'Cost value', 'Próx. venc.': 'Next exp.', 'Disponible': 'Available', 'Inicial': 'Initial',
  'Entrada': 'Goods in', 'Venta': 'Sale', 'Merma': 'Shrinkage', 'Ajuste +': 'Adjustment +', 'Ajuste −': 'Adjustment −',
  'Apertura (padre)': 'Pack opened (parent)', 'Apertura (hijo)': 'Pack opened (child)', 'Tipo': 'Type', 'Producto': 'Product',
  'Stock resultante': 'Resulting stock', 'Stock actual': 'Current stock', 'Detalle': 'Detail', 'Creado': 'Created', 'Vencimiento': 'Expiry',
  'Aumentar (sobrante en conteo)': 'Increase (surplus in count)', 'Disminuir (conteo físico, autoconsumo…)': 'Decrease (physical count, own use…)',
  'Ninguno': 'None', 'Seleccione…': 'Select…', 'Seleccione el producto.': 'Select the product.', 'Seleccione el producto': 'Select the product',
  'Código o nombre del producto': 'Product code or name', 'Movimientos de entrada y salida': 'Stock in and out',
  // Catalogo
  'Mostrar inactivos': 'Show inactive', 'Activo': 'Active', 'Inactivo': 'Inactive', 'Activa': 'Active', 'Inactiva': 'Inactive',
  'Perecedero': 'Perishable', 'Padre': 'Parent', 'Descripción': 'Description', '+ Nueva categoría': '+ New category',
  '+ New producto': '+ New product', 'New producto': 'New product', 'Edit producto': 'Edit product', '+ New proveedor': '+ New supplier',
  'New proveedor': 'New supplier', 'Edit proveedor': 'Edit supplier', '+ New usuario': '+ New user', 'New usuario': 'New user',
  'Edit usuario': 'Edit user', 'Edit categoría': 'Edit category', 'Nueva categoría': 'New category',
  'Code (código de barras / SKU)': 'Code (barcode / SKU)', 'Initial stock (opcional)': 'Initial stock (optional)',
  'Se vende a granel (por peso, 3 decimales)': 'Sold in bulk (by weight, 3 decimals)',
  'Fraccionamiento Padre-Hijo (opcional)': 'Parent-child split (optional)', 'Producto padre (empaque mayorista)': 'Parent product (wholesale pack)',
  'Factor de conversión (unidades de este producto por 1 padre)': 'Conversion factor (units of this product per 1 parent)',
  '¿Inactivar el producto? Se conserva su historial y deja de aparecer en ventas.': 'Deactivate the product? Its history is kept and it no longer appears in sales.',
  // Compras y recepcion
  'Productos en o por debajo del stock mínimo, agrupados por proveedor. La cantidad sugerida lleva el stock hasta el máximo. Ajuste cantidades y cree la orden.':
    'Products at or below minimum stock, grouped by supplier. The suggested quantity brings stock up to the maximum. Adjust quantities and create the order.',
  'Asigne un proveedor a estos productos en el catálogo': 'Assign a supplier to these products in the catalog',
  'Generada desde sugerencias de compra': 'Created from purchase suggestions', 'Cancelar orden': 'Cancel order',
  '¿Cancelar la orden de compra?': 'Cancel the purchase order?', 'Seleccione al menos un producto': 'Select at least one product',
  'Agregue al menos un producto': 'Add at least one product', 'Orden de compra (opcional)': 'Purchase order (optional)', 'Sin orden': 'No order',
  'Busque y agregue cada producto recibido.': 'Search and add each product received.', 'Productos recibidos': 'Products received',
  'Peso facturado': 'Invoiced weight', 'Peso recibido': 'Received weight', 'Facturado': 'Invoiced', 'Recibido': 'Received', 'Diferencia': 'Difference',
  'Novedad': 'Discrepancy', 'Conforme': 'OK', 'Recepción conforme': 'Receipt OK', 'Ver nota de rechazo': 'See rejection note',
  'Nota de Rechazo Parcial': 'Partial Rejection Note', 'Imprimir nota': 'Print note', 'Recibió': 'Received by', 'Documento': 'Document',
  'Hubo diferencias entre lo facturado y lo recibido': 'There were differences between what was invoiced and what was received',
  'Entrada registrada. El stock se actualizó.': 'Goods received. Stock was updated.', 'Receipts recientes': 'Recent receipts',
  'Quantity / peso': 'Quantity / weight', 'Recepcion de mercancia': 'Goods receipt',
  'Registre la mercancía que entrega el proveedor. Si lo recibido (unidades o peso real) no coincide con lo facturado, se genera una Nota de Rechazo Parcial. La fecha de vencimiento es obligatoria.':
    'Record the goods the supplier delivers. If what was received (units or real weight) does not match the invoice, a Partial Rejection Note is created. The expiry date is required.',
  'Proveedor:': 'Supplier:', 'Proveedor': 'Supplier', 'Referencia': 'Reference', 'Motivo': 'Reason',
  // Merma
  'Registre la baja de mercancía por derrame, daño, manipulación o vencimiento. Si supera la tolerancia (1 % a 3 % del stock), el sistema pide una justificación y avisa al Administrador.':
    'Record goods written off due to spillage, damage, handling or expiry. If it exceeds the tolerance (1 % to 3 % of stock), the system asks for a justification and notifies the Administrator.',
  'Derrame': 'Spillage', 'Daño': 'Damage', 'Manipulación': 'Handling', 'Otra': 'Other', 'Justification (obligatoria)': 'Justification (required)',
  'Pérdida': 'Loss',
  // Ventas y reportes
  'Ventas completadas': 'Completed sales', 'Canceladas': 'Cancelled', 'Total vendido': 'Total sold', 'Medio de pago': 'Payment method',
  'Ver': 'View', 'Atendió': 'Served by', 'Estado del inventario': 'Inventory status', 'Ventas por producto': 'Sales by product',
  'Pérdidas acumuladas por merma': 'Accumulated shrinkage losses', 'Ganancia estimada': 'Estimated profit', 'Reporte': 'Report',
  'Imprimir': 'Print', 'Imprimir / PDF': 'Print / PDF', 'Registros': 'Records', 'Valor': 'Value', 'Hacer respaldo ahora': 'Back up now',
  'Copia de seguridad (AS-04)': 'Backup (AS-04)',
  'El sistema hace un respaldo automático cada noche a las 11:00 p. m. y guarda los últimos 30. También puede hacerlo ahora.':
    'The system makes an automatic backup every night at 11:00 p.m. and keeps the last 30. You can also make one now.',
  // Usuarios, bitacora y parametros
  'Name completo': 'Full name', 'Contraseña inicial (mínimo 8)': 'Initial password (at least 8)', 'Restablecer contraseña': 'Reset password',
  'Contraseña actual': 'Current password', 'Nueva contraseña (mínimo 8 caracteres)': 'New password (at least 8 characters)',
  'Nueva contraseña (mínimo 8)': 'New password (at least 8)',
  'El Tendero opera el punto de venta, las mermas y la recepción; no ve precios de compra, reportes ni la bitácora.':
    'The Shopkeeper runs the point of sale, shrinkage and receiving; they do not see purchase prices, reports or the audit log.',
  'ADMINISTRADOR': 'ADMINISTRATOR', 'TENDERO': 'SHOPKEEPER', 'Acción': 'Action', 'Entidad': 'Entity', 'Ingreso': 'Sign-in',
  'Registro inalterable de ajustes de inventario, cambios de precio, inactivaciones y demás acciones sensibles. La base de datos impide modificarlo o borrarlo.':
    'Tamper-proof record of inventory adjustments, price changes, deactivations and other sensitive actions. The database prevents changing or deleting it.',
  'Dias antes del vencimiento para alertar (RF-15)': 'Days before expiry to alert (RF-15)',
  'Porcentaje del margen proyectado que dispara alerta critica (RN-01)': 'Percentage of projected margin that triggers a critical alert (RN-01)',
  'Tolerancia de merma por registro, entre 1% y 3% (RF-14)': 'Shrinkage tolerance per record, between 1% and 3% (RF-14)',
  'Nueva orden': 'New order', 'Nueva orden de compra': 'New purchase order', 'Agregar producto': 'Add product',
  'Observaciones (opcional)': 'Notes (optional)', 'Busque los productos que quiere pedir y agréguelos a la orden.': 'Search for the products you want to order and add them.',
  'Aceptar': 'OK', 'Menú': 'Menu', 'Alertas': 'Alerts', 'Categoría': 'Category', 'Código': 'Code', 'Cantidad': 'Quantity', 'Causa': 'Cause',
  'Fecha': 'Date', 'Precio': 'Price', 'Unidad': 'Unit', 'Usuario': 'User', 'Estado': 'Status', 'Costo': 'Cost', 'Nombre': 'Name',
  'Productos': 'Products', 'Acciones': 'Actions', 'Lote': 'Batch', 'Lotes': 'Batches',
  'El Tendero opera el punto de venta, las mermas y la recepción; no ve precios de compra, reportes ni configuración.':
    'The Shopkeeper runs the point of sale, shrinkage and receiving; they do not see purchase prices, reports or settings.',
  // Estados guardados en la base de datos
  'PENDIENTE': 'PENDING', 'COMPLETADA': 'COMPLETED', 'CANCELADA': 'CANCELLED', 'RECIBIDA': 'RECEIVED', 'RECIBIDA_PARCIAL': 'PARTIALLY RECEIVED',
  'EFECTIVO': 'CASH', 'TRANSFERENCIA': 'TRANSFER'
};

/** Frases con datos variables: [expresion, reemplazo]. */
export const PATRONES = [
  [/^(\d+) producto\(s\)$/, '$1 item(s)'],
  [/^(\d+) productos$/, '$1 items'],
  [/^(\d+) producto\(s\) · Total: (.+)$/, '$1 item(s) · Total: $2'],
  [/^(\d+) disponibles$/, '$1 available'],
  [/^(.+) en stock$/, '$1 in stock'],
  [/^· stock actual (.+)$/, '· current stock $1'],
  [/^(.+) · leída$/, '$1 · read'],
  [/^(\d+) venta\(s\) · efectivo (.+) · transf\. (.+)$/, '$1 sale(s) · cash $2 · transfer $3'],
  [/^Charge · venta #(\d+)$/, 'Charge · sale #$1'],
  [/^Venta #(\d+) cancelada\. El stock no se modificó\.$/, 'Sale #$1 cancelled. Stock was not changed.'],
  [/^Se abrió 1 (.+): \+(.+?) (?:de )?(.+)$/, 'Opened 1 $1: +$2 $3'],
  [/^Orden #(\d+) creada por (.+)$/, 'Order #$1 created for $2'],
  [/^Orden de compra #(\d+)$/, 'Purchase order #$1'],
  [/^Recepción #(\d+)$/, 'Receipt #$1'],
  [/^Recepción #(\d+) registrada$/, 'Receipt #$1 recorded'],
  [/^(\d+) alerta\(s\) pendientes$/, '$1 pending alert(s)'],
  [/^Respaldo creado: (.+)$/, 'Backup created: $1'],
  [/^(.+) ya está en la lista$/, '$1 is already in the list'],
  [/^Merma registrada: (.+) de (.+) \((.+)\)$/, 'Shrinkage recorded: $1 of $2 ($3)'],
  [/^¿Registrar la entrada por (.+)\? Se sumará al stock lo realmente recibido\.$/, 'Record the delivery for $1? What was actually received will be added to stock.'],
  [/^Lotes · (.+)$/, 'Batches · $1'],
  [/^Orden de compra por (.+)$/, 'Purchase order for $1'],
  // Mensajes de alertas que arma el servidor
  [/^(.+): stock (.+) por debajo del minimo (.+)\.$/, '$1: stock $2 below the minimum $3.'],
  [/^(.+): lote (.+) vence en (\d+) dia\(s\) \((.+)\), quedan (.+)\.$/, '$1: batch $2 expires in $3 day(s) ($4), $5 left.'],
  [/^(.+): lote (.+) vencio el (.+) con (.+) en existencia\. Venta bloqueada; registre la merma\.$/, '$1: batch $2 expired on $3 with $4 in stock. Sale blocked; record the shrinkage.'],
  [/^(.+): stock (.+) supera el maximo (.+)\.?$/, '$1: stock $2 exceeds the maximum $3.'],
  [/^(.+): merma de (.+) \((.+)\) supera la tolerancia de (.+)\. Causa (.+)\. Justificacion: (.+)$/, '$1: shrinkage of $2 ($3) exceeds the tolerance of $4. Cause $5. Justification: $6'],
  [/^(.+): perdida por merma del mes (.+) supera el (.+) del margen proyectado \((.+)\)\.?$/, '$1: shrinkage loss this month $2 exceeds $3 of the projected margin ($4).'],
  [/^(\S+) · (.+)$/, (m, codigo, estado) => FRASES[estado] ? `${codigo} · ${FRASES[estado]}` : m]
];
