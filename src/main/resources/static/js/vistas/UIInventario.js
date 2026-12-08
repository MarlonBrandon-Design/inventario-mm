// UIInventario: CU Consultar stock, lotes, movimientos (RF-13) y ajustes manuales (AS-07)
import { get, post } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, cant, unidad, fecha, hoyISO, chipEstado, tabla, abrirModal, cerrarModal, aviso, leerFormulario, medidor } from '../ui.js';

const TIPOS = { ENTRADA: 'Entrada', SALIDA_VENTA: 'Venta', MERMA: 'Merma', AJUSTE_POSITIVO: 'Ajuste +', AJUSTE_NEGATIVO: 'Ajuste −',
  APERTURA_PADRE: 'Apertura (padre)', APERTURA_HIJO: 'Apertura (hijo)' };

export async function render(cont) {
  cont.innerHTML = `<h1>${t('inventario')}</h1>
    <div class="pestanas"><button class="activa" data-tab="stock">Existencias</button><button data-tab="mov">Movimientos</button></div><div id="vista"></div>`;
  const vista = cont.querySelector('#vista');
  cont.querySelectorAll('[data-tab]').forEach(b => b.onclick = () => {
    cont.querySelectorAll('[data-tab]').forEach(x => x.classList.toggle('activa', x === b));
    b.dataset.tab === 'stock' ? existencias(vista) : movimientos(vista);
  });
  await existencias(vista);
}

async function existencias(v) {
  v.innerHTML = `<div class="fila" style="margin-bottom:12px"><label style="flex:3">${t('buscar')}<input type="search" id="q" placeholder="${t('buscarProducto')}"></label>
    <label>${t('estado')}<select id="filtro"><option value="">Todos</option><option value="ROJO">Rojo</option><option value="AMARILLO">Amarillo</option><option value="VERDE">Verde</option></select></label></div>
    <div id="lista"></div>`;
  let lista = [];
  const pintar = () => {
    const f = v.querySelector('#filtro').value;
    v.querySelector('#lista').innerHTML = tabla([
      { t: t('estado'), html: r => chipEstado(r.estado, r.motivoEstado) },
      { t: t('nombre'), html: r => `${esc(r.producto.nombre)}<br><small class="sub">${esc(r.producto.codigo)} · ${esc(r.motivoEstado)}</small>` },
      { t: t('stock'), num: true, html: r => medidor(r.producto.stockActual, r.producto.stockMinimo, r.producto.stockMaximo, r.estado, `${cant(r.producto.stockActual)} ${unidad(r.producto.unidadMedida)}`) },
      { t: 'Mín / Máx', num: true, v: r => `${cant(r.producto.stockMinimo)} / ${cant(r.producto.stockMaximo)}` },
      { t: t('vence'), v: r => r.proximoVencimiento || '' },
      { t: 'Valor (costo)', num: true, v: r => pesos(Number(r.producto.stockActual) * Number(r.producto.precioCompra)) },
      { t: t('acciones'), html: r => `<button class="btn enlace" data-lotes="${r.producto.id}">${t('lotes')}</button>
        <button class="btn enlace" data-aj="${r.producto.id}">${t('ajuste')}</button>
        ${r.producto.productoPadreId ? `<button class="btn enlace" data-abrir="${r.producto.id}">${t('abrirEmpaque')}</button>` : ''}` }
    ], f ? lista.filter(r => r.estado === f) : lista);
  };
  const cargar = async () => { lista = await get('/catalogo/productos?q=' + encodeURIComponent(v.querySelector('#q').value)); pintar(); };
  let temporizador;
  v.querySelector('#q').oninput = () => { clearTimeout(temporizador); temporizador = setTimeout(cargar, 250); };
  v.querySelector('#filtro').onchange = pintar;
  v.querySelector('#lista').onclick = async ev => {
    const prod = id => lista.find(r => r.producto.id === Number(id)).producto;
    const l = ev.target.closest('[data-lotes]');
    if (l) verLotes(prod(l.dataset.lotes));
    const a = ev.target.closest('[data-aj]');
    if (a) ajuste(prod(a.dataset.aj), cargar);
    const ab = ev.target.closest('[data-abrir]');
    if (ab) {
      try { const r = await post('/inventario/apertura', { productoId: Number(ab.dataset.abrir) }); aviso(`Se abrió 1 ${r.padre}: +${cant(r.cantidadGenerada)} ${r.hijo}`, 'ok'); cargar(); }
      catch (e) { aviso(e.message, 'error'); }
    }
  };
  await cargar();
}

async function verLotes(p) {
  const lotes = await get(`/catalogo/productos/${p.id}/lotes`);
  const hoy = hoyISO();
  abrirModal(`<h3>${t('lotes')} · ${esc(p.nombre)}</h3>` + tabla([
    { t: t('lote'), v: l => l.codigoLote }, { t: t('vencimiento'), html: l => `${esc(l.fechaVencimiento)} ${l.fechaVencimiento <= hoy && Number(l.cantidadDisponible) > 0 ? '<span class="chip ROJO">Caducado</span>' : ''}` },
    { t: 'Inicial', num: true, v: l => cant(l.cantidadInicial) }, { t: 'Disponible', num: true, v: l => cant(l.cantidadDisponible) },
    { t: t('costo'), num: true, v: l => pesos(l.costoUnitario) }, { t: 'Ingreso', v: l => fecha(l.fechaIngreso) }
  ], lotes) + `<div class="acciones"><button class="btn primario" data-cerrar>${t('cerrar')}</button></div>`, { ancho: true });
}

function ajuste(p, recargar) {
  const m = abrirModal(`<h3>${t('ajuste')} · ${esc(p.nombre)}</h3>
    <p class="sub">Stock actual: ${cant(p.stockActual)} ${unidad(p.unidadMedida)}. El ajuste queda registrado en la bitácora de auditoría.</p>
    <form class="rejilla">
      <label>Tipo<select name="positivo"><option value="false">Disminuir (conteo físico, autoconsumo…)</option><option value="true">Aumentar (sobrante en conteo)</option></select></label>
      <label>${t('cantidad')}<input type="number" name="cantidad" min="0.001" step="0.001" required></label>
      <label id="venc" hidden>${t('vencimiento')} del sobrante<input type="date" name="fechaVencimiento"></label>
      <label>${t('motivo')}<input name="motivo" required maxlength="300"></label>
      <div id="e"></div>
      <div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button><button class="btn primario">${t('guardar')}</button></div>
    </form>`);
  const tipo = m.querySelector('[name=positivo]');
  tipo.onchange = () => { m.querySelector('#venc').hidden = tipo.value !== 'true'; };
  m.querySelector('form').onsubmit = async ev => {
    ev.preventDefault();
    const d = leerFormulario(ev.target);
    try {
      await post('/inventario/ajustes', { productoId: p.id, positivo: d.positivo === 'true', cantidad: d.cantidad, motivo: d.motivo,
        fechaVencimiento: d.fechaVencimiento });
      cerrarModal(); aviso(t('guardado'), 'ok'); recargar();
    } catch (e) { m.querySelector('#e').innerHTML = `<div class="mensaje error">${esc(e.message)}</div>`; }
  };
}

async function movimientos(v) {
  const hace7 = new Date(Date.now() - 6 * 864e5).toLocaleDateString('en-CA');
  v.innerHTML = `<div class="tarjeta fila" style="margin-bottom:12px">
    <label>${t('desde')}<input type="date" id="d" value="${hace7}"></label><label>${t('hasta')}<input type="date" id="h" value="${hoyISO()}"></label>
    <label>Tipo<select id="tipo"><option value="">Todos</option>${Object.entries(TIPOS).map(([k, x]) => `<option value="${k}">${x}</option>`).join('')}</select></label>
    <button class="btn primario" id="ir">${t('consultar')}</button></div><div id="lista"></div>`;
  const cargar = async () => {
    const tipo = v.querySelector('#tipo').value;
    const lista = await get(`/inventario/movimientos?desde=${v.querySelector('#d').value}&hasta=${v.querySelector('#h').value}${tipo ? '&tipo=' + tipo : ''}`);
    v.querySelector('#lista').innerHTML = tabla([
      { t: t('fecha'), v: m => fecha(m.fecha) }, { t: 'Producto', v: m => m.productoNombre },
      { t: 'Tipo', html: m => `<span class="chip ${['ENTRADA', 'AJUSTE_POSITIVO', 'APERTURA_HIJO'].includes(m.tipo) ? 'VERDE' : m.tipo === 'MERMA' ? 'ROJO' : 'gris'}">${TIPOS[m.tipo]}</span>` },
      { t: t('cantidad'), num: true, v: m => cant(m.cantidad) }, { t: 'Stock resultante', num: true, v: m => cant(m.stockResultante) },
      { t: 'Referencia', v: m => m.referencia || '' }, { t: t('motivo'), v: m => m.motivo || '' }, { t: t('usuario'), v: m => m.usuarioNombre }
    ], lista);
  };
  v.querySelector('#ir').onclick = cargar;
  await cargar();
}
