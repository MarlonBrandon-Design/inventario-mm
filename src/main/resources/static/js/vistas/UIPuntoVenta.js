// UIPuntoVenta: CU Registro de Venta (RF-05, RF-07, RF-08, RF-09, RF-10, RF-16, IH-01, IH-02, AS-05)
import { get, post } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, cant, unidad, aviso, mostrarError, abrirModal, cerrarModal, modalAbierto, confirmar, imprimir } from '../ui.js';
import { abrirMerma } from './UIRegistroMerma.js';
import { icono } from '../iconos.js';

export async function render(cont, ctx) {
  let carrito = [];          // { productoId, nombre, codigo, unidadMedida, esFraccionado, cantidad, precioUnitario, subtotal }
  let seleccionado = null;   // producto elegido para agregar
  let resultados = [];
  let ventaPendiente = null; // venta creada en estado PENDIENTE esperando pago
  let mosaico = [];          // productos mostrados como botones

  cont.innerHTML = `
    <h1>${t('pos')}</h1>
    <p class="sub">Escanee o digite el código y presione Enter, busque por nombre o toque un producto. A granel: digite el peso de la báscula (3 decimales).</p>
    <div class="pos">
      <div>
        <div class="tarjeta pos-buscar">
          <label><span>${t('buscarProducto')} <kbd>F2</kbd></span>
            <div class="campo-icono">${icono('scan-barcode')}<input id="pos-buscar" autocomplete="off" inputmode="search" placeholder="7701001000028 · arroz"></div></label>
          <div id="pos-resultados" class="resultados"></div>
          <div id="pos-seleccion"></div>
          <div id="pos-mensaje"></div>
        </div>
        <div class="pos-seccion"><h2>${t('productosFrecuentes')}</h2><small class="sub" id="pos-n"></small></div>
        <div id="pos-mosaico" class="mosaico"></div>
        <div class="atajos"><span>${icono('keyboard')}</span><span><kbd>F2</kbd> buscar</span><span><kbd>Enter</kbd> agregar</span><span><kbd>F4</kbd> cobrar</span>
          <span><kbd>F8</kbd> cancelar</span><span><kbd>F9</kbd> merma</span><span><kbd>Esc</kbd> cerrar</span></div>
      </div>
      <aside class="tiquete">
        <div class="tiquete-cab"><h3>${icono('receipt')} ${t('ventaActual')}</h3><small class="sub" id="pos-items">0 productos</small></div>
        <div class="tiquete-lineas" id="pos-carrito"></div>
        <div class="total-caja"><small>${t('total')}</small><strong id="pos-total">${pesos(0)}</strong></div>
        <div class="tiquete-acciones">
          <button class="btn primario grande" id="pos-cobrar" disabled>${icono('banknote')} ${t('cobrar')} <kbd>F4</kbd></button>
          <button class="btn secundario" id="pos-vaciar">${t('cancelarVenta')} <kbd>F8</kbd></button>
          <button class="btn secundario" id="pos-merma">${t('merma')} <kbd>F9</kbd></button>
        </div>
      </aside>
    </div>`;

  const $ = s => cont.querySelector(s);
  const buscador = $('#pos-buscar');
  const mensaje = (html, tipo = 'error') => { $('#pos-mensaje').innerHTML = html ? `<div class="mensaje ${tipo}">${html}</div>` : ''; };

  function pintarCarrito() {
    const total = carrito.reduce((s, l) => s + Number(l.subtotal), 0);
    $('#pos-total').textContent = pesos(total);
    $('#pos-items').textContent = `${carrito.length} producto(s)`;
    $('#pos-cobrar').disabled = carrito.length === 0;
    if (!carrito.length) {
      $('#pos-carrito').innerHTML = `<div class="tiquete-vacio">${icono('shopping-basket')}<span>${t('carritoVacio')}</span></div>`;
      return;
    }
    $('#pos-carrito').innerHTML = carrito.map((l, i) => `<div class="linea">
        <strong>${esc(l.nombre)}</strong>
        <span class="importe">${pesos(l.subtotal)}</span>
        <button class="btn enlace" data-quitar="${i}" aria-label="${t('quitar')}" title="${t('quitar')}">${icono('x')}</button>
        <small>${cant(l.cantidad)} ${unidad(l.unidadMedida)} × ${pesos(l.precioUnitario)}</small></div>`).join('');
    const ult = $('#pos-carrito').lastElementChild;
    if (ult) ult.scrollIntoView({ block: 'nearest' });
  }

  /** Mosaico de productos para elegir con un toque (tableta, IU-01). */
  async function pintarMosaico() {
    try {
      const lista = await get('/catalogo/productos?q=');
      mosaico = lista.filter(r => r.producto.activo !== false);
      $('#pos-n').textContent = `${mosaico.length} disponibles`;
      $('#pos-mosaico').innerHTML = mosaico.map((r, i) => {
        const p = r.producto;
        return `<button class="producto-tile" data-tile="${i}" title="${esc(r.motivoEstado || '')}">
          <span class="estado-punto ${esc(r.estado)}"></span>
          <small class="cat">${esc(p.categoriaNombre || '')}</small>
          <strong>${esc(p.nombre)}</strong>
          <span class="precio">${pesos(p.precioVenta)} <small>/ ${unidad(p.unidadMedida)}</small></span>
          <small class="stock">${cant(p.stockActual)} ${unidad(p.unidadMedida)} en stock</small></button>`;
      }).join('');
    } catch { /* el mosaico es una ayuda; si falla, la busqueda sigue funcionando */ }
  }

  function pintarResultados() {
    $('#pos-resultados').innerHTML = resultados.map((r, i) => {
      const p = r.producto;
      return `<button class="resultado" data-elegir="${i}"><span><strong>${esc(p.nombre)}</strong><br>
        <small class="sub">${esc(p.codigo)} · stock ${cant(p.stockActual)} ${unidad(p.unidadMedida)}</small></span>
        <span>${pesos(p.precioVenta)}/${unidad(p.unidadMedida)}</span></button>`;
    }).join('');
  }

  function elegir(p) {
    seleccionado = p;
    resultados = [];
    pintarResultados();
    mensaje('');
    const granel = p.esFraccionado;
    $('#pos-seleccion').innerHTML = `<div class="seleccion">
      <h3>${esc(p.nombre)} <small class="sub">${pesos(p.precioVenta)} / ${unidad(p.unidadMedida)}</small></h3>
      <div class="fila">
        <label>${granel ? `${t('peso')} (${unidad(p.unidadMedida)})` : t('cantidad')}
          <input class="cantidad" id="pos-cantidad" type="number" inputmode="decimal" min="${granel ? '0.001' : '1'}"
            step="${granel ? '0.001' : '1'}" value="${granel ? '' : '1'}" placeholder="${granel ? '0.000' : '1'}"></label>
        <div><small class="sub">${t('subtotal')}</small><div id="pos-sub" style="font-size:1.3rem;font-weight:700">${pesos(granel ? 0 : p.precioVenta)}</div></div>
        <button class="btn primario grande" id="pos-agregar">${icono('plus')} ${t('agregar')} ⏎</button>
      </div></div>`;
    const campo = $('#pos-cantidad');
    campo.addEventListener('input', () => {
      const c = Number(campo.value || 0);
      $('#pos-sub').textContent = pesos(Math.round(c * Number(p.precioVenta)));   // Subtotal = peso x precio (RF-05)
    });
    campo.addEventListener('keydown', ev => { if (ev.key === 'Enter') { ev.preventDefault(); agregar(); } });
    $('#pos-agregar').onclick = agregar;
    campo.focus();
    campo.select();
  }

  async function buscar() {
    const q = buscador.value.trim();
    if (!q) return;
    try {
      const lista = await get('/catalogo/productos?q=' + encodeURIComponent(q));
      const exacto = lista.find(r => r.producto.codigo === q);
      if (exacto) { buscador.value = ''; elegir(exacto.producto); return; }
      if (lista.length === 1) { buscador.value = ''; elegir(lista[0].producto); return; }
      resultados = lista.slice(0, 12);
      pintarResultados();
      if (!lista.length) mensaje('Producto no encontrado. Verifique el código o el nombre.');
      else cont.querySelector('[data-elegir="0"]').focus();
    } catch (e) { mostrarError(e); }
  }

  /** Pasos 5 y 6 del CU: valida caducidad y stock en el servidor antes de agregar la linea. */
  async function agregar() {
    if (!seleccionado) return;
    const valor = $('#pos-cantidad').value;
    if (!valor) { mensaje('Digite la cantidad o el peso.'); return; }
    const p = seleccionado;
    const enCarrito = carrito.filter(l => l.productoId === p.id).reduce((s, l) => s + Number(l.cantidad), 0);
    const nueva = Number(valor);
    const totalCant = Math.round((enCarrito + nueva) * 1000) / 1000;
    try {
      await post('/ventas/validar-linea', { productoId: p.id, cantidad: totalCant });
      const linea = await post('/ventas/validar-linea', { productoId: p.id, cantidad: nueva });
      carrito.push({ ...linea });
      seleccionado = null;
      $('#pos-seleccion').innerHTML = '';
      mensaje('');
      pintarCarrito();
      buscador.focus();
    } catch (e) {
      if (e.codigo === 'REQUIERE_APERTURA') {   // RF-08: conversion automatica Padre-Hijo
        const ok = await confirmar(e.message, { aceptar: t('abrirEmpaque') });
        if (ok) {
          try {
            const r = await post('/inventario/apertura', { productoId: p.id });
            aviso(`Se abrió 1 ${r.padre}: +${cant(r.cantidadGenerada)} de ${r.hijo}`, 'ok');
            await agregar();
          } catch (e2) { mensaje(esc(e2.message)); }
        } else { $('#pos-cantidad').focus(); }
        return;
      }
      mensaje(esc(e.message));   // LOTE_CADUCADO (RF-16), STOCK_INSUFICIENTE, decimales...
      $('#pos-cantidad')?.focus();
    }
  }

  async function vaciar() {
    if (!carrito.length) return;
    if (await confirmar('¿Cancelar la venta y vaciar el carrito? El stock no se modifica.', { aceptar: t('cancelarVenta'), peligro: true })) {
      carrito = []; seleccionado = null; $('#pos-seleccion').innerHTML = ''; pintarCarrito(); buscador.focus();
    }
  }

  /** CUS-04 Confirmar venta -> pago (RF-09) o cancelacion (RF-10). */
  async function cobrar() {
    if (!carrito.length || modalAbierto()) return;
    try {
      ventaPendiente = await post('/ventas', { items: carrito.map(l => ({ productoId: l.productoId, cantidad: l.cantidad })) });
    } catch (e) { mensaje(esc(e.message)); return; }
    let medio = 'EFECTIVO';
    let pagada = false;
    const total = Number(ventaPendiente.total);
    const m = abrirModal(`<div id="pago-caja"><h3>${t('cobrar')} · venta #${ventaPendiente.id}</h3>
      <div class="total-caja" style="margin-bottom:12px"><small>${t('total')}</small><strong>${pesos(total)}</strong></div>
      <div class="medios"><button class="btn secundario activo" data-medio="EFECTIVO">${icono('banknote')} ${t('efectivo')} <kbd>E</kbd></button>
        <button class="btn secundario" data-medio="TRANSFERENCIA">${icono('landmark')} ${t('transferencia')} <kbd>T</kbd></button></div>
      <form id="form-pago" class="rejilla" style="margin-top:12px">
        <div id="campo-efectivo"><label>${t('recibido')}<input type="number" name="valorRecibido" min="0" step="50" inputmode="numeric" autofocus></label>
          <p>${t('cambio')}: <span class="cambio" id="cambio">${pesos(0)}</span></p>
          <div class="fila" id="billetes"></div></div>
        <div id="campo-transf" hidden><label>${t('referencia')}<input name="referencia" maxlength="60" autocomplete="off"></label></div>
        <div id="pago-error"></div>
        <div class="acciones"><button type="button" class="btn secundario" id="anular">${t('cancelarVenta')}</button>
          <button class="btn primario grande">${t('confirmarPago')} ⏎</button></div>
      </form></div>`, { alCerrar: () => { if (!pagada) anularPendiente(); } });
    const recibido = m.querySelector('[name=valorRecibido]');
    const billetes = [total, Math.ceil(total / 1000) * 1000, Math.ceil(total / 10000) * 10000, 50000, 100000]
      .filter((v, i, a) => v >= total && a.indexOf(v) === i).slice(0, 4);
    m.querySelector('#billetes').innerHTML = billetes.map(b => `<button type="button" class="btn secundario peq" data-billete="${b}">${pesos(b)}</button>`).join('');
    const calcCambio = () => { const c = Number(recibido.value || 0) - total; m.querySelector('#cambio').textContent = pesos(Math.max(0, c)); };
    recibido.addEventListener('input', calcCambio);
    m.querySelectorAll('[data-billete]').forEach(b => b.onclick = () => { recibido.value = b.dataset.billete; calcCambio(); recibido.focus(); });
    const fijarMedio = nuevo => {
      medio = nuevo;
      m.querySelectorAll('[data-medio]').forEach(b => b.classList.toggle('activo', b.dataset.medio === medio));
      m.querySelector('#campo-efectivo').hidden = medio !== 'EFECTIVO';
      m.querySelector('#campo-transf').hidden = medio !== 'TRANSFERENCIA';
      (medio === 'EFECTIVO' ? recibido : m.querySelector('[name=referencia]')).focus();
    };
    m.querySelectorAll('[data-medio]').forEach(b => b.onclick = () => fijarMedio(b.dataset.medio));
    m.querySelector('#pago-caja').addEventListener('keydown', ev => {
      if (ev.target.tagName === 'INPUT' && ev.target.name === 'referencia') return;
      if (ev.key === 'e' || ev.key === 'E') { ev.preventDefault(); fijarMedio('EFECTIVO'); }
      if (ev.key === 't' || ev.key === 'T') { ev.preventDefault(); fijarMedio('TRANSFERENCIA'); }
    });
    m.querySelector('#anular').onclick = () => cerrarModal();
    m.querySelector('#form-pago').onsubmit = async ev => {
      ev.preventDefault();
      try {
        const venta = await post(`/ventas/${ventaPendiente.id}/pago`, {
          medio, valorRecibido: medio === 'EFECTIVO' ? Number(recibido.value || 0) : null,
          referencia: medio === 'TRANSFERENCIA' ? m.querySelector('[name=referencia]').value : null
        });
        pagada = true;
        ventaPendiente = null;
        carrito = [];
        pintarCarrito();
        mostrarComprobante(venta, ctx);
      } catch (e) {
        m.querySelector('#pago-error').innerHTML = `<div class="mensaje error">${esc(e.message)}</div>`;
      }
    };
  }

  async function anularPendiente() {
    if (!ventaPendiente) return;
    const id = ventaPendiente.id;
    ventaPendiente = null;
    try { await post(`/ventas/${id}/cancelar`); aviso(`Venta #${id} cancelada. El stock no se modificó.`); }
    catch (e) { mostrarError(e); }
    buscador.focus();
  }

  // Eventos
  buscador.addEventListener('keydown', ev => { if (ev.key === 'Enter') { ev.preventDefault(); buscar(); } });
  cont.addEventListener('click', ev => {
    const q = ev.target.closest('[data-quitar]');
    if (q) { carrito.splice(Number(q.dataset.quitar), 1); pintarCarrito(); buscador.focus(); }
    const e = ev.target.closest('[data-elegir]');
    if (e) elegir(resultados[Number(e.dataset.elegir)].producto);
    const tile = ev.target.closest('[data-tile]');
    if (tile) { elegir(mosaico[Number(tile.dataset.tile)].producto); $('.pos-buscar').scrollIntoView({ block: 'nearest', behavior: 'smooth' }); }
  });
  $('#pos-cobrar').onclick = cobrar;
  $('#pos-vaciar').onclick = vaciar;
  $('#pos-merma').onclick = () => abrirMerma(seleccionado);

  const teclas = ev => {   // AS-05: operacion por teclado
    if (ev.key === 'F2') { ev.preventDefault(); if (!modalAbierto()) buscador.focus(); }
    if (ev.key === 'F4') { ev.preventDefault(); cobrar(); }
    if (ev.key === 'F8') { ev.preventDefault(); if (!modalAbierto()) vaciar(); }
    if (ev.key === 'F9') { ev.preventDefault(); if (!modalAbierto()) abrirMerma(seleccionado); }
  };
  document.addEventListener('keydown', teclas);
  pintarCarrito();
  pintarMosaico();
  buscador.focus();
  return () => document.removeEventListener('keydown', teclas);
}

/** Comprobante digital / fisico no fiscal (RF-09, IH-03). */
export function mostrarComprobante(v, ctx) {
  const recibo = reciboHtml(v);
  const m = abrirModal(`<h3 style="display:flex;gap:8px;align-items:center;color:var(--ok)">${icono('circle-check')} ${t('ventaCompletada')}</h3>${recibo}
    <div class="acciones"><button class="btn secundario" id="imp">${t('imprimir')}</button>
    <button class="btn primario" data-cerrar autofocus>${t('nuevaVenta')} ⏎</button></div>`);
  m.querySelector('#imp').onclick = () => imprimir(recibo);
}

export function reciboHtml(v) {
  const p = v.pago || {};
  return `<div class="recibo"><h3>TIENDA EL MANANTIAL</h3><p class="c">Comprobante de venta no fiscal</p>
    <p class="c">Venta #${v.id} · ${new Date(v.fecha).toLocaleString('es-CO')}</p><p class="c">Atendió: ${esc(v.usuarioNombre)}</p><hr>
    <table style="width:100%">${(v.detalles || []).map(d => `<tr><td colspan="2">${esc(d.productoNombre)}</td></tr>
      <tr><td>${cant(d.cantidad)} ${unidad(d.unidadMedida)} x ${pesos(d.precioUnitario)}</td><td style="text-align:right">${pesos(d.subtotal)}</td></tr>`).join('')}
    </table><hr><p><strong>TOTAL: ${pesos(v.total)}</strong></p>
    <p>Medio de pago: ${esc(p.medio || '')}</p>
    ${p.medio === 'EFECTIVO' ? `<p>Recibido: ${pesos(p.valorRecibido)}</p><p>Cambio: ${pesos(p.cambio)}</p>` : ''}
    ${p.referencia ? `<p>Referencia: ${esc(p.referencia)}</p>` : ''}
    <p>Estado: ${esc(v.estado)}</p><hr><p class="c">¡Gracias por su compra!</p></div>`;
}
