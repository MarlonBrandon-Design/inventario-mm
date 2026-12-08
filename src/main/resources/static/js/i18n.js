// Interfaz en espanol e ingles (restriccion de idioma del SRS, seccion 2.4)
import { FRASES, PATRONES } from './frases-en.js';
const TEXTOS = {
  es: {
    usuario: 'Usuario', contrasena: 'Contraseña', ingresar: 'Ingresar', salir: 'Salir', cambiarClave: 'Cambiar contraseña',
    idiomaOtro: 'English', menuOperacion: 'Operación', menuGestion: 'Gestión', menuAdmin: 'Administración',
    panel: 'Panel', pos: 'Punto de venta', consulta: 'Consultar precios y stock', merma: 'Registrar merma', recepcion: 'Registrar entrada',
    misVentas: 'Mis ventas de hoy', catalogo: 'Catálogo', inventario: 'Inventario', compras: 'Compras', alertas: 'Alertas',
    reportes: 'Reportes', usuarios: 'Usuarios', bitacora: 'Bitácora', parametros: 'Parámetros', ventas: 'Ventas',
    buscar: 'Buscar', buscarProducto: 'Código de barras / SKU o nombre del producto', codigo: 'Código', nombre: 'Nombre',
    categoria: 'Categoría', proveedor: 'Proveedor', empresaMarca: 'Empresa / marca', preventista: 'Preventista', telefono: 'Teléfono', stockInicial: 'Stock inicial', vencimientoStockInicial: 'Vencimiento del stock inicial', unidad: 'Unidad', precio: 'Precio', precioCompra: 'Precio de compra',
    precioVenta: 'Precio de venta', stock: 'Stock', stockMin: 'Stock mínimo', stockMax: 'Stock máximo', estado: 'Estado',
    vence: 'Próx. vencimiento', acciones: 'Acciones', guardar: 'Guardar', cancelar: 'Cancelar', cerrar: 'Cerrar', editar: 'Editar',
    nuevo: 'Nuevo', cantidad: 'Cantidad', peso: 'Peso leído en la báscula', subtotal: 'Subtotal', total: 'Total', agregar: 'Agregar',
    quitar: 'Quitar', cobrar: 'Cobrar', cancelarVenta: 'Cancelar venta', carritoVacio: 'Agregue productos digitando el código o buscando por nombre.',
    efectivo: 'Efectivo', transferencia: 'Transferencia', recibido: 'Dinero recibido', cambio: 'Cambio', referencia: 'Referencia de la transferencia',
    confirmarPago: 'Confirmar pago', imprimir: 'Imprimir comprobante', nuevaVenta: 'Nueva venta', ventaCompletada: 'Venta completada',
    causa: 'Causa', justificacion: 'Justificación', registrar: 'Registrar', fecha: 'Fecha', desde: 'Desde', hasta: 'Hasta',
    consultar: 'Consultar', exportar: 'Exportar CSV', leida: 'Marcar como leída', sinDatos: 'Sin datos', cargando: 'Cargando…',
    rol: 'Rol', activo: 'Activo', inactivo: 'Inactivo', activar: 'Activar', inactivar: 'Inactivar', lotes: 'Lotes', ajuste: 'Ajuste manual',
    abrirEmpaque: 'Abrir empaque', documento: 'N.º factura o remisión', facturada: 'Facturada', recibida: 'Recibida', costo: 'Costo unitario',
    vencimiento: 'Fecha de vencimiento', lote: 'Lote', motivo: 'Motivo', sugerencias: 'Sugerencias de compra', ordenes: 'Órdenes de compra',
    proveedores: 'Proveedores', recepciones: 'Recepciones', crearOrden: 'Crear orden', enviar: 'Marcar enviada', categorias: 'Categorías',
    bienvenido: 'Bienvenido', loginSub: 'Ingrese con su usuario de la tienda.', loginTitulo1: 'Cada gramo,', loginTitulo2: 'en su lugar.',
    loginTexto: 'Ventas por peso, lotes con vencimiento, mermas y compras de la tienda en un solo lugar, en tiempo real.',
    loginPunto1: 'Venta a granel con 3 decimales', loginPunto2: 'Alertas de vencimiento y stock mínimo', loginPunto3: 'Pedidos y recepción de proveedores',
    clave: 'Clave', administrador: 'Administrador', tendero: 'Tendero', productosFrecuentes: 'Productos', ventaActual: 'Venta actual',
    buenosDias: 'Buenos días', buenasTardes: 'Buenas tardes', buenasNoches: 'Buenas noches',
    productos: 'Productos', sesionExpirada: 'Su sesión expiró. Ingrese de nuevo.', guardado: 'Guardado correctamente.'
  },
  en: {
    usuario: 'Username', contrasena: 'Password', ingresar: 'Sign in', salir: 'Sign out', cambiarClave: 'Change password',
    idiomaOtro: 'Español', menuOperacion: 'Operations', menuGestion: 'Management', menuAdmin: 'Administration',
    panel: 'Dashboard', pos: 'Point of sale', consulta: 'Price & stock lookup', merma: 'Record shrinkage', recepcion: 'Receive goods',
    misVentas: 'My sales today', catalogo: 'Catalog', inventario: 'Inventory', compras: 'Purchasing', alertas: 'Alerts',
    reportes: 'Reports', usuarios: 'Users', bitacora: 'Audit log', parametros: 'Settings', ventas: 'Sales',
    buscar: 'Search', buscarProducto: 'Barcode / SKU or product name', codigo: 'Code', nombre: 'Name',
    categoria: 'Category', proveedor: 'Supplier', empresaMarca: 'Company / brand', preventista: 'Sales rep', telefono: 'Phone', stockInicial: 'Initial stock', vencimientoStockInicial: 'Initial stock expiry date', unidad: 'Unit', precio: 'Price', precioCompra: 'Cost price',
    precioVenta: 'Sale price', stock: 'Stock', stockMin: 'Min stock', stockMax: 'Max stock', estado: 'Status',
    vence: 'Next expiry', acciones: 'Actions', guardar: 'Save', cancelar: 'Cancel', cerrar: 'Close', editar: 'Edit',
    nuevo: 'New', cantidad: 'Quantity', peso: 'Weight read on the scale', subtotal: 'Subtotal', total: 'Total', agregar: 'Add',
    quitar: 'Remove', cobrar: 'Charge', cancelarVenta: 'Cancel sale', carritoVacio: 'Add products by typing the code or searching by name.',
    efectivo: 'Cash', transferencia: 'Bank transfer', recibido: 'Cash received', cambio: 'Change', referencia: 'Transfer reference',
    confirmarPago: 'Confirm payment', imprimir: 'Print receipt', nuevaVenta: 'New sale', ventaCompletada: 'Sale completed',
    causa: 'Cause', justificacion: 'Justification', registrar: 'Record', fecha: 'Date', desde: 'From', hasta: 'To',
    consultar: 'Run', exportar: 'Export CSV', leida: 'Mark as read', sinDatos: 'No data', cargando: 'Loading…',
    rol: 'Role', activo: 'Active', inactivo: 'Inactive', activar: 'Activate', inactivar: 'Deactivate', lotes: 'Batches', ajuste: 'Manual adjustment',
    abrirEmpaque: 'Open pack', documento: 'Invoice / delivery note #', facturada: 'Invoiced', recibida: 'Received', costo: 'Unit cost',
    vencimiento: 'Expiry date', lote: 'Batch', motivo: 'Reason', sugerencias: 'Purchase suggestions', ordenes: 'Purchase orders',
    proveedores: 'Suppliers', recepciones: 'Receipts', crearOrden: 'Create order', enviar: 'Mark sent', categorias: 'Categories',
    bienvenido: 'Welcome', loginSub: 'Sign in with your store account.', loginTitulo1: 'Every gram,', loginTitulo2: 'in its place.',
    loginTexto: 'Sales by weight, batches with expiry dates, shrinkage and purchasing for the store in one place, in real time.',
    loginPunto1: 'Bulk sales with 3 decimals', loginPunto2: 'Expiry and minimum-stock alerts', loginPunto3: 'Supplier orders and receiving',
    clave: 'Password', administrador: 'Administrator', tendero: 'Shopkeeper', productosFrecuentes: 'Products', ventaActual: 'Current sale',
    buenosDias: 'Good morning', buenasTardes: 'Good afternoon', buenasNoches: 'Good evening',
    productos: 'Products', sesionExpirada: 'Your session expired. Please sign in again.', guardado: 'Saved.'
  }
};

let idioma = localStorage.getItem('mm-idioma') || 'es';

export function t(clave) {
  return (TEXTOS[idioma] && TEXTOS[idioma][clave]) || TEXTOS.es[clave] || clave;
}

export function idiomaActual() { return idioma; }

export function alternarIdioma() {
  idioma = idioma === 'es' ? 'en' : 'es';
  localStorage.setItem('mm-idioma', idioma);
  aplicarTextos();
}

/** Traduce los elementos estaticos marcados con data-t. */
export function aplicarTextos(raiz = document) {
  document.documentElement.lang = idioma;
  raiz.querySelectorAll('[data-t]').forEach(el => { el.textContent = t(el.dataset.t); });
  raiz.querySelectorAll('[data-accion="idioma"]').forEach(el => {
    const txt = el.querySelector('.idioma-txt');
    (txt || el).textContent = t('idiomaOtro');
  });
}

// --- Frases de las vistas (frases-en.js) ---
const norm = x => x.replace(/\s+/g, ' ').trim();
const FRASES_N = Object.fromEntries(Object.entries(FRASES).map(([k, v]) => [norm(k), v]));

/** Devuelve el texto en el idioma activo; si no hay traduccion lo deja igual. */
export function traducirTexto(texto) {
  if (idioma !== 'en' || !texto) return texto;
  const n = norm(texto);
  if (!n) return texto;
  if (FRASES_N[n]) return FRASES_N[n];
  for (const [re, rep] of PATRONES) if (re.test(n)) return n.replace(re, rep);
  return texto;
}

const ATRIBUTOS = ['placeholder', 'title', 'aria-label'];

/** Traduce los textos y atributos visibles de un elemento (y sus hijos). */
export function traducirArbol(raiz) {
  if (idioma !== 'en' || !raiz) return;
  if (raiz.nodeType === Node.TEXT_NODE) { traducirNodo(raiz); return; }
  if (raiz.nodeType !== Node.ELEMENT_NODE || raiz.closest('script,style')) return;
  const w = document.createTreeWalker(raiz, NodeFilter.SHOW_TEXT);
  let n;
  while ((n = w.nextNode())) traducirNodo(n);
  [raiz, ...raiz.querySelectorAll('[placeholder],[title],[aria-label]')].forEach(el => ATRIBUTOS.forEach(a => {
    const v = el.getAttribute && el.getAttribute(a);
    if (v) { const tr = traducirTexto(v); if (tr !== v) el.setAttribute(a, tr); }
  }));
}

function traducirNodo(n) {
  const v = n.nodeValue;
  if (!v || !/[a-záéíóúñ]/i.test(v)) return;
  const tr = traducirTexto(v);
  if (tr !== v) {
    const ini = v.match(/^\s*/)[0], fin = v.match(/\s*$/)[0];
    n.nodeValue = ini + tr + fin;
  }
}

/** Traduce automaticamente todo lo que las vistas agreguen a la pagina (contenido, ventanas y avisos). */
export function observarTraduccion() {
  new MutationObserver(cambios => {
    if (idioma !== 'en') return;
    for (const c of cambios) c.addedNodes.forEach(traducirArbol);
  }).observe(document.body, { childList: true, subtree: true });
}
