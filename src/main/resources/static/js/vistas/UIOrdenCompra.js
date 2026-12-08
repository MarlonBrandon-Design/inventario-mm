// UIOrdenCompra: sugerencias automaticas (RF-11), ordenes de compra y proveedores
import { get, post, put } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, cant, unidad, fecha, tabla, abrirModal, cerrarModal, aviso, mostrarError, leerFormulario, confirmar, imprimir } from '../ui.js';
import { selectorProducto } from './selector.js';
import { icono } from '../iconos.js';

export async function render(cont) {
  cont.innerHTML = `<h1>${t('compras')}</h1>
    <div class="pestanas"><button class="activa" data-tab="sug">${t('sugerencias')}</button><button data-tab="ord">${t('ordenes')}</button>
    <button data-tab="prov">${t('proveedores')}</button>
    <button class="btn primario peq" id="nueva-orden">${icono('plus')} Nueva orden</button></div><div id="vista"></div>`;
  const vista = cont.querySelector('#vista');
  const vistas = { sug: sugerencias, ord: ordenes, prov: proveedores };
  cont.querySelectorAll('[data-tab]').forEach(b => b.onclick = () => {
    cont.querySelectorAll('[data-tab]').forEach(x => x.classList.toggle('activa', x === b));
    vistas[b.dataset.tab](vista);
  });
  cont.querySelector('#nueva-orden').onclick = () => nuevaOrden(o => {
    cont.querySelectorAll('[data-tab]').forEach(x => x.classList.toggle('activa', x.dataset.tab === 'ord'));
    ordenes(vista).then(() => verOrden(o, () => ordenes(vista)));
  });
  await sugerencias(vista);
}

/** Orden de compra independiente: el administrador elige el proveedor y agrega los productos y cantidades que quiera. */
async function nuevaOrden(alCrear) {
  const provs = (await get('/compras/proveedores')).filter(p => p.activo);
  let items = [];   // { producto, cantidad, costo }
  const m = abrirModal(`<h3>Nueva orden de compra</h3>
    <form id="f-orden" class="rejilla">
      <label>${t('proveedor')}<select name="proveedorId" required><option value="">Seleccione…</option>
        ${provs.map(p => `<option value="${p.id}">${esc(p.empresaMarca)}${p.preventistaNombre ? ' · ' + esc(p.preventistaNombre) : ''}</option>`).join('')}</select></label>
      <label>Agregar producto<div id="o-sel"></div></label>
      <div id="o-items"></div>
      <label>Observaciones (opcional)<textarea name="observaciones" rows="2" maxlength="250"></textarea></label>
      <div class="acciones"><span class="sub" style="margin-right:auto;align-self:center" id="o-total"></span>
        <button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button>
        <button class="btn primario">${t('crearOrden')}</button></div>
    </form>`, { ancho: true });
  const pintar = () => {
    const total = items.reduce((s, i) => s + Number(i.cantidad || 0) * Number(i.costo || 0), 0);
    m.querySelector('#o-total').textContent = items.length ? `${items.length} producto(s) · ${t('total')}: ${pesos(total)}` : '';
    m.querySelector('#o-items').innerHTML = items.length ? `<div class="tabla-env"><table><thead><tr><th>Producto</th><th>${t('cantidad')}</th>
      <th>${t('costo')}</th><th class="num">${t('subtotal')}</th><th></th></tr></thead><tbody>
      ${items.map((i, k) => `<tr data-k="${k}"><td>${esc(i.producto.nombre)}<br><small class="sub">${esc(i.producto.codigo)} · stock ${cant(i.producto.stockActual)} ${unidad(i.producto.unidadMedida)}</small></td>
        <td><input type="number" class="c" required min="${i.producto.esFraccionado ? '0.001' : '1'}" step="${i.producto.esFraccionado ? '0.001' : '1'}" value="${i.cantidad}" style="width:110px"> ${unidad(i.producto.unidadMedida)}</td>
        <td><input type="number" class="p" required min="1" step="1" value="${i.costo}" style="width:120px"></td>
        <td class="num">${pesos(Number(i.cantidad || 0) * Number(i.costo || 0))}</td>
        <td><button type="button" class="btn enlace" data-quitar="${k}" aria-label="${t('quitar')}">${icono('x')}</button></td></tr>`).join('')}
      </tbody></table></div>` : `<div class="tarjeta vacio">Busque los productos que quiere pedir y agréguelos a la orden.</div>`;
  };
  const sel = selectorProducto(m.querySelector('#o-sel'), p => {
    if (items.some(i => i.producto.id === p.id)) { aviso(`${p.nombre} ya está en la lista`); }
    else items.push({ producto: p, cantidad: p.esFraccionado ? '' : 1, costo: Math.round(Number(p.precioCompra || 0)) || '' });
    sel.limpiar(); pintar(); sel.enfocar();
  }, { mostrarPrecio: false });
  m.querySelector('#o-items').addEventListener('input', ev => {
    const tr = ev.target.closest('[data-k]'); if (!tr) return;
    const i = items[Number(tr.dataset.k)];
    if (ev.target.classList.contains('c')) i.cantidad = ev.target.value;
    if (ev.target.classList.contains('p')) i.costo = ev.target.value;
    tr.querySelector('td.num').textContent = pesos(Number(i.cantidad || 0) * Number(i.costo || 0));
    const total = items.reduce((s, x) => s + Number(x.cantidad || 0) * Number(x.costo || 0), 0);
    m.querySelector('#o-total').textContent = `${items.length} producto(s) · ${t('total')}: ${pesos(total)}`;
  });
  m.querySelector('#o-items').addEventListener('click', ev => {
    const b = ev.target.closest('[data-quitar]'); if (b) { items.splice(Number(b.dataset.quitar), 1); pintar(); }
  });
  m.querySelector('#f-orden').onsubmit = async ev => {
    ev.preventDefault();
    if (!items.length) { aviso('Agregue al menos un producto', 'error'); return; }
    const d = leerFormulario(ev.target);
    try {
      const o = await post('/compras/ordenes', { proveedorId: Number(d.proveedorId), observaciones: d.observaciones,
        items: items.map(i => ({ productoId: i.producto.id, cantidad: Number(i.cantidad), costoUnitario: Number(i.costo) })) });
      cerrarModal();
      aviso(`Orden #${o.id} creada por ${pesos(o.total)}`, 'ok');
      alCrear(o);
    } catch (e) { mostrarError(e); }
  };
  pintar();
}

async function sugerencias(v) {
  const grupos = await get('/compras/sugerencias');
  if (!grupos.length) { v.innerHTML = '<div class="tarjeta vacio">Ningún producto está en o por debajo de su stock mínimo.</div>'; return; }
  v.innerHTML = `<p class="sub">Productos en o por debajo del stock mínimo, agrupados por proveedor. La cantidad sugerida lleva el stock hasta el máximo.
    Ajuste cantidades y cree la orden.</p>` + grupos.map((g, gi) => `<div class="tarjeta" style="margin-bottom:14px" data-g="${gi}">
      <h3>${esc(g.proveedorNombre)}</h3>
      <div class="tabla-env"><table><thead><tr><th></th><th>Producto</th><th class="num">${t('stock')}</th><th class="num">Mín / Máx</th>
      <th>${t('cantidad')}</th><th>${t('costo')}</th></tr></thead><tbody>
      ${g.items.map((i, ii) => `<tr data-i="${ii}"><td><input type="checkbox" checked style="width:auto;min-height:0"></td><td>${esc(i.nombre)}</td>
        <td class="num">${cant(i.stockActual)} ${unidad(i.unidadMedida)}</td><td class="num">${cant(i.stockMinimo)} / ${cant(i.stockMaximo)}</td>
        <td><input type="number" class="c" min="0.001" step="0.001" value="${i.cantidadSugerida}" style="width:110px"></td>
        <td><input type="number" class="p" min="1" step="1" value="${i.costoUnitario}" style="width:110px"></td></tr>`).join('')}
      </tbody></table></div>
      <div class="acciones">${g.proveedorId ? `<button class="btn primario" data-crear="${gi}">${t('crearOrden')}</button>` : '<span class="sub">Asigne un proveedor a estos productos en el catálogo.</span>'}</div></div>`).join('');
  v.querySelectorAll('[data-crear]').forEach(b => b.onclick = async () => {
    const gi = Number(b.dataset.crear);
    const caja = v.querySelector(`[data-g="${gi}"]`);
    const items = [...caja.querySelectorAll('tbody tr')].filter(tr => tr.querySelector('input[type=checkbox]').checked)
      .map(tr => ({ productoId: grupos[gi].items[Number(tr.dataset.i)].productoId, cantidad: Number(tr.querySelector('.c').value), costoUnitario: Number(tr.querySelector('.p').value) }));
    if (!items.length) { aviso('Seleccione al menos un producto', 'error'); return; }
    try {
      const o = await post('/compras/ordenes', { proveedorId: grupos[gi].proveedorId, items, observaciones: 'Generada desde sugerencias de compra' });
      aviso(`Orden #${o.id} creada por ${pesos(o.total)}`, 'ok');
      verOrden(o, () => {});
    } catch (e) { mostrarError(e); }
  });
}

async function ordenes(v) {
  const lista = await get('/compras/ordenes');
  v.innerHTML = tabla([
    { t: '#', v: o => o.id }, { t: t('fecha'), v: o => fecha(o.fecha) }, { t: t('proveedor'), v: o => o.proveedorNombre },
    { t: t('estado'), html: o => `<span class="chip ${o.estado === 'RECIBIDA' ? 'VERDE' : o.estado === 'CANCELADA' ? 'gris' : 'AMARILLO'}">${esc(o.estado)}</span>` },
    { t: t('total'), num: true, v: o => pesos(o.total) }, { t: '', html: o => `<button class="btn enlace" data-ver="${o.id}">Ver</button>` }
  ], lista);
  v.querySelectorAll('[data-ver]').forEach(b => b.onclick = async () => verOrden(await get('/compras/ordenes/' + b.dataset.ver), () => ordenes(v)));
}

function verOrden(o, recargar) {
  const html = `<h2>Orden de compra #${o.id}</h2><p>Tienda El Manantial · ${fecha(o.fecha)}</p><p>Proveedor: <strong>${esc(o.proveedorNombre)}</strong></p>
    <table style="width:100%"><thead><tr><th>Producto</th><th class="num">${t('cantidad')}</th><th class="num">${t('costo')}</th><th class="num">${t('subtotal')}</th></tr></thead><tbody>
    ${o.detalles.map(d => `<tr><td>${esc(d.productoNombre)}</td><td class="num">${cant(d.cantidad)}</td><td class="num">${pesos(d.costoUnitario)}</td>
      <td class="num">${pesos(Number(d.cantidad) * Number(d.costoUnitario))}</td></tr>`).join('')}</tbody></table>
    <p style="text-align:right"><strong>${t('total')}: ${pesos(o.total)}</strong></p>${o.observaciones ? `<p>${esc(o.observaciones)}</p>` : ''}`;
  const m = abrirModal(`${html}<p>${t('estado')}: <span class="chip AMARILLO">${esc(o.estado)}</span></p>
    <div class="acciones"><button class="btn secundario" id="imp">Imprimir</button>
    ${o.estado === 'PENDIENTE' ? `<button class="btn peligro" id="can">Cancelar orden</button>` : ''}
    <button class="btn primario" data-cerrar>${t('cerrar')}</button></div>`, { ancho: true, alCerrar: recargar });
  m.querySelector('#imp').onclick = () => imprimir(`<div style="font-family:Arial;padding:20px">${html}</div>`);
  const cambiar = async estado => { try { const n = await post(`/compras/ordenes/${o.id}/estado`, { estado }); cerrarModal(); verOrden(n, recargar); } catch (e) { mostrarError(e); } };
  m.querySelector('#can')?.addEventListener('click', async () => { if (await confirmar('¿Cancelar la orden de compra?', { peligro: true, aceptar: 'Cancelar orden' })) cambiar('CANCELADA'); else verOrden(o, recargar); });
}

async function proveedores(v) {
  const lista = await get('/compras/proveedores');
  v.innerHTML = `<div class="acciones" style="margin:0 0 12px"><button class="btn primario" id="nuevo">+ ${t('nuevo')} proveedor</button></div>` + tabla([
    { t: t('empresaMarca'), v: p => p.empresaMarca }, { t: t('preventista'), v: p => p.preventistaNombre || '' }, { t: t('telefono'), v: p => p.telefono || '' },
    { t: t('estado'), html: p => p.activo ? '<span class="chip VERDE">Activo</span>' : '<span class="chip gris">Inactivo</span>' },
    { t: '', html: p => `<button class="btn enlace" data-ed="${p.id}">${t('editar')}</button>` }
  ], lista);
  const form = p => {
    const m = abrirModal(`<h3>Proveedor</h3><form class="rejilla">
      <label>${t('empresaMarca')}<input name="empresaMarca" required maxlength="120" value="${esc(p?.empresaMarca ?? '')}"></label>
      <label>${t('preventista')}<input name="preventistaNombre" maxlength="120" value="${esc(p?.preventistaNombre ?? '')}"></label>
      <label>${t('telefono')}<input name="telefono" maxlength="30" value="${esc(p?.telefono ?? '')}"></label>
      ${p ? `<label class="check"><input type="checkbox" name="activo" ${p.activo ? 'checked' : ''}> Activo</label>` : ''}
      <div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button><button class="btn primario">${t('guardar')}</button></div></form>`);
    m.querySelector('form').onsubmit = async ev => {
      ev.preventDefault();
      const d = leerFormulario(ev.target);
      if (!p) d.activo = true;
      try { if (p) await put('/compras/proveedores/' + p.id, d); else await post('/compras/proveedores', d); cerrarModal(); proveedores(v); }
      catch (e) { mostrarError(e); }
    };
  };
  v.querySelector('#nuevo').onclick = () => form(null);
  v.querySelectorAll('[data-ed]').forEach(b => b.onclick = () => form(lista.find(x => x.id === Number(b.dataset.ed))));
}
