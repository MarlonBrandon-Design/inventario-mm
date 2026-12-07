// UIRecepcionMercancia: CU Registrar entrada y RF-12 (Nota de Rechazo Parcial)
import { get, post } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, cant, unidad, fecha, tabla, aviso, abrirModal, confirmar, imprimir } from '../ui.js';
import { selectorProducto } from './selector.js';

export async function render(cont, ctx) {
  const [proveedores, ordenes, recepciones] = await Promise.all([get('/compras/proveedores'), get('/compras/ordenes'), get('/compras/recepciones')]);
  let items = [];   // { producto, cantidadFacturada, cantidadRecibida, costoUnitario, fechaVencimiento, codigoLote, motivoDiferencia }

  cont.innerHTML = `<h1>${t('recepcion')}</h1>
    <p class="sub">Registre la mercancía que entrega el proveedor. Si lo recibido (unidades o peso real) no coincide con lo facturado,
    se genera una Nota de Rechazo Parcial. La fecha de vencimiento es obligatoria.</p>
    <div class="tarjeta">
      <div class="fila">
        <label>${t('proveedor')}<select id="prov"><option value="">Seleccione…</option>
          ${proveedores.filter(p => p.activo).map(p => `<option value="${p.id}">${esc(p.empresaMarca)}</option>`).join('')}</select></label>
        <label>Orden de compra (opcional)<select id="orden"><option value="">Sin orden</option></select></label>
        <label>${t('documento')}<input id="doc" maxlength="40" placeholder="FAC-0001"></label>
      </div>
      <h2>Productos recibidos</h2>
      <div id="sel" style="max-width:520px"></div>
      <div id="items" style="margin-top:10px"></div>
      <div id="error"></div>
      <div class="acciones"><strong id="total" style="margin-right:auto;font-size:1.1rem"></strong>
        <button class="btn secundario" id="limpiar">${t('cancelar')}</button>
        <button class="btn primario" id="registrar">${t('registrar')}</button></div>
    </div>
    <h2>${t('recepciones')} recientes</h2><div id="historial"></div>`;
  const $ = s => cont.querySelector(s);

  const pintarHistorial = lista => {
    $('#historial').innerHTML = tabla([
      { t: '#', v: r => r.id }, { t: t('fecha'), v: r => fecha(r.fecha) }, { t: t('proveedor'), v: r => r.proveedorNombre },
      { t: t('documento'), v: r => r.numeroDocumento }, { t: t('usuario'), v: r => r.usuarioNombre },
      { t: 'Peso facturado', num: true, v: r => cant(r.pesoFacturado) }, { t: 'Peso recibido', num: true, v: r => cant(r.pesoRecibido) },
      { t: t('total'), num: true, v: r => pesos(r.total) },
      { t: 'Novedad', html: r => r.conNovedad ? `<button class="btn enlace" data-nota="${r.id}">Ver nota de rechazo</button>` : '<span class="chip VERDE">Conforme</span>' }
    ], lista.slice(0, 20));
  };
  pintarHistorial(recepciones);

  const pintarItems = () => {
    const total = items.reduce((s, i) => s + Number(i.cantidadRecibida || 0) * Number(i.costoUnitario || 0), 0);
    $('#total').textContent = items.length ? `${t('total')}: ${pesos(total)}` : '';
    if (!items.length) { $('#items').innerHTML = '<p class="sub">Busque y agregue cada producto recibido.</p>'; return; }
    $('#items').innerHTML = `<div class="tabla-env"><table><thead><tr><th>Producto</th><th>${t('facturada')}</th><th>${t('recibida')}</th>
      <th>${t('costo')}</th><th>${t('vencimiento')}</th><th>${t('lote')}</th><th>${t('motivo')} diferencia</th><th></th></tr></thead><tbody>
      ${items.map((i, n) => `<tr data-n="${n}"><td>${esc(i.producto.nombre)}<br><small class="sub">${unidad(i.producto.unidadMedida)}</small></td>
        <td><input type="number" step="0.001" min="0.001" data-c="cantidadFacturada" value="${i.cantidadFacturada ?? ''}" style="width:100px"></td>
        <td><input type="number" step="0.001" min="0" data-c="cantidadRecibida" value="${i.cantidadRecibida ?? ''}" style="width:100px"></td>
        <td><input type="number" step="1" min="1" data-c="costoUnitario" value="${i.costoUnitario ?? ''}" style="width:110px"></td>
        <td><input type="date" data-c="fechaVencimiento" value="${i.fechaVencimiento ?? ''}" required></td>
        <td><input data-c="codigoLote" value="${esc(i.codigoLote ?? '')}" style="width:110px" maxlength="40"></td>
        <td><input data-c="motivoDiferencia" value="${esc(i.motivoDiferencia ?? '')}" maxlength="300"
          ${Number(i.cantidadFacturada) !== Number(i.cantidadRecibida) ? '' : 'disabled placeholder="—"'}></td>
        <td><button class="btn enlace" data-quitar="${n}">✕</button></td></tr>`).join('')}</tbody></table></div>`;
  };

  const agregarProducto = (p, base = {}) => {
    if (items.some(i => i.producto.id === p.id)) { aviso(`${p.nombre} ya está en la lista`); return; }
    items.push({ producto: p, cantidadFacturada: base.cantidad ?? null, cantidadRecibida: base.cantidad ?? null,
      costoUnitario: base.costoUnitario ?? (ctx.esAdmin ? p.precioCompra : null), fechaVencimiento: null, codigoLote: '', motivoDiferencia: '' });
    pintarItems();
  };
  const selector = selectorProducto($('#sel'), p => { agregarProducto(p); selector.limpiar(); selector.enfocar(); }, { mostrarPrecio: false });

  $('#prov').onchange = () => {
    const pid = Number($('#prov').value);
    $('#orden').innerHTML = '<option value="">Sin orden</option>' + ordenes
      .filter(o => o.proveedorId === pid && o.estado === 'PENDIENTE')
      .map(o => `<option value="${o.id}">Orden #${o.id} · ${pesos(o.total)}</option>`).join('');
  };
  $('#orden').onchange = async () => {
    if (!$('#orden').value) return;
    const o = await get('/compras/ordenes/' + $('#orden').value);
    items = [];
    for (const d of o.detalles) {
      const p = await get('/catalogo/productos/' + d.productoId);
      agregarProducto(p, { cantidad: d.cantidad, costoUnitario: d.costoUnitario });
    }
  };
  $('#items').addEventListener('input', ev => {
    const campo = ev.target.dataset.c;
    if (!campo) return;
    const n = Number(ev.target.closest('tr').dataset.n);
    items[n][campo] = ev.target.type === 'number' ? (ev.target.value === '' ? null : Number(ev.target.value)) : ev.target.value;
    if (campo === 'cantidadFacturada' || campo === 'cantidadRecibida') {
      const motivo = ev.target.closest('tr').querySelector('[data-c=motivoDiferencia]');
      motivo.disabled = Number(items[n].cantidadFacturada) === Number(items[n].cantidadRecibida);
      const total = items.reduce((s, i) => s + Number(i.cantidadRecibida || 0) * Number(i.costoUnitario || 0), 0);
      $('#total').textContent = `${t('total')}: ${pesos(total)}`;
    }
  });
  cont.addEventListener('click', async ev => {
    const q = ev.target.closest('[data-quitar]');
    if (q) { items.splice(Number(q.dataset.quitar), 1); pintarItems(); }
    const nota = ev.target.closest('[data-nota]');
    if (nota) mostrarRecepcion(await get('/compras/recepciones/' + nota.dataset.nota));
  });
  $('#limpiar').onclick = () => { items = []; $('#doc').value = ''; $('#error').innerHTML = ''; pintarItems(); };
  $('#registrar').onclick = async () => {
    $('#error').innerHTML = '';
    if (!items.length) { $('#error').innerHTML = '<div class="mensaje error">Agregue al menos un producto.</div>'; return; }
    const total = items.reduce((s, i) => s + Number(i.cantidadRecibida || 0) * Number(i.costoUnitario || 0), 0);
    if (!await confirmar(`¿Registrar la entrada por ${pesos(total)}? Se sumará al stock lo realmente recibido.`, { aceptar: t('registrar') })) return;
    try {
      const r = await post('/compras/recepciones', {
        proveedorId: Number($('#prov').value) || null, ordenCompraId: Number($('#orden').value) || null,
        numeroDocumento: $('#doc').value,
        items: items.map(i => ({ productoId: i.producto.id, cantidadFacturada: i.cantidadFacturada, cantidadRecibida: i.cantidadRecibida,
          costoUnitario: i.costoUnitario, fechaVencimiento: i.fechaVencimiento || null, codigoLote: i.codigoLote || null,
          motivoDiferencia: i.motivoDiferencia || null }))
      });
      items = []; $('#doc').value = ''; pintarItems();
      aviso('Entrada registrada. El stock se actualizó.', 'ok');
      mostrarRecepcion(r);
      pintarHistorial(await get('/compras/recepciones'));
    } catch (e) { $('#error').innerHTML = `<div class="mensaje error">${esc(e.message)}</div>`; }
  };
  pintarItems();
}

function mostrarRecepcion(r) {
  const nota = r.notas && r.notas.length ? `<h3>Nota de Rechazo Parcial</h3>
    <p>Proveedor: ${esc(r.proveedorNombre)} · Documento ${esc(r.numeroDocumento)} · ${fecha(r.fecha)}</p>
    <table style="width:100%"><thead><tr><th>Producto</th><th class="num">Facturado</th><th class="num">Recibido</th>
    <th class="num">Diferencia</th><th class="num">Valor</th><th>Motivo</th></tr></thead><tbody>
    ${r.notas.map(n => `<tr><td>${esc(n.productoNombre)}</td><td class="num">${cant(n.cantidadFacturada)}</td><td class="num">${cant(n.cantidadRecibida)}</td>
      <td class="num">${cant(n.diferencia)}</td><td class="num">${pesos(n.valorDiferencia)}</td><td>${esc(n.motivo)}</td></tr>`).join('')}
    </tbody></table><p>Recibió: ${esc(r.usuarioNombre)} &nbsp;&nbsp; Firma proveedor: ____________________</p>` : '';
  const m = abrirModal(`<h3>Recepción #${r.id} registrada</h3>
    <p>${esc(r.proveedorNombre)} · ${esc(r.numeroDocumento)} · ${t('total')} ${pesos(r.total)}</p>
    ${nota ? `<div class="mensaje info">Hubo diferencias entre lo facturado y lo recibido.</div>${nota}` : '<p class="chip VERDE">Recepción conforme</p>'}
    <div class="acciones">${nota ? '<button class="btn secundario" id="imp">Imprimir nota</button>' : ''}
    <button class="btn primario" data-cerrar>${t('cerrar')}</button></div>`, { ancho: true });
  const imp = m.querySelector('#imp');
  if (imp) imp.onclick = () => imprimir(`<div style="font-family:Arial;padding:20px"><h2>Tienda El Manantial</h2>${nota}</div>`);
}
