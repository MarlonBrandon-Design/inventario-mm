import { t } from './i18n.js';

/** Escapa texto para insertarlo en HTML. */
export function esc(v) {
  return String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

const fmtPesos = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });
export const pesos = v => fmtPesos.format(Number(v || 0));
/** Cantidades con hasta 3 decimales (RD-03). */
export const cant = v => Number(v ?? 0).toLocaleString('es-CO', { maximumFractionDigits: 3 });
export const fecha = v => v ? new Date(v).toLocaleString('es-CO', { dateStyle: 'short', timeStyle: 'short' }) : '';
export const hoyISO = () => new Date().toLocaleDateString('en-CA');
export const unidad = u => ({ UNIDAD: 'und', KG: 'kg', L: 'L' }[u] || u);

export function aviso(texto, tipo = '') {
  const el = document.createElement('div');
  el.className = 'aviso ' + tipo;
  el.textContent = texto;
  document.getElementById('avisos').appendChild(el);
  setTimeout(() => el.remove(), tipo === 'error' ? 6000 : 3500);
}

export function chipEstado(estado, titulo = '') {
  const textos = { ROJO: 'Crítico', AMARILLO: 'Atención', VERDE: 'Óptimo' };
  return `<span class="chip ${esc(estado)}" title="${esc(titulo)}">${textos[estado] || esc(estado)}</span>`;
}

let alCerrarModal = null;

/** Abre un modal. Devuelve el elemento del modal. */
export function abrirModal(html, { ancho = false, alCerrar = null } = {}) {
  const fondo = document.getElementById('modal-fondo');
  const modal = document.getElementById('modal');
  modal.className = 'modal' + (ancho ? ' ancho' : '');
  modal.innerHTML = html;
  fondo.hidden = false;
  alCerrarModal = alCerrar;
  modal.querySelectorAll('[data-cerrar]').forEach(b => b.addEventListener('click', cerrarModal));
  const foco = modal.querySelector('[autofocus]') || modal.querySelector('input, select, textarea, button');
  if (foco) setTimeout(() => foco.focus(), 30);
  return modal;
}

export function cerrarModal() {
  document.getElementById('modal-fondo').hidden = true;
  document.getElementById('modal').innerHTML = '';
  if (alCerrarModal) { const f = alCerrarModal; alCerrarModal = null; f(); }
}

export function modalAbierto() { return !document.getElementById('modal-fondo').hidden; }

/** Confirmacion simple con promesa. */
export function confirmar(mensaje, { aceptar = 'Aceptar', peligro = false } = {}) {
  return new Promise(resolver => {
    let respondido = false;
    const m = abrirModal(`<h3>${esc(mensaje)}</h3>
      <div class="acciones"><button class="btn secundario" data-no>${t('cancelar')}</button>
      <button class="btn ${peligro ? 'peligro' : 'primario'}" data-si autofocus>${esc(aceptar)}</button></div>`,
      { alCerrar: () => { if (!respondido) resolver(false); } });
    m.querySelector('[data-si]').onclick = () => { respondido = true; cerrarModal(); resolver(true); };
    m.querySelector('[data-no]').onclick = () => { respondido = true; cerrarModal(); resolver(false); };
  });
}

/** Lee un formulario a objeto, convirtiendo campos numericos y casillas. */
export function leerFormulario(form) {
  const obj = {};
  for (const el of form.elements) {
    if (!el.name) continue;
    if (el.type === 'checkbox') obj[el.name] = el.checked;
    else if (el.type === 'number') obj[el.name] = el.value === '' ? null : Number(el.value);
    else obj[el.name] = el.value === '' ? null : el.value;
  }
  return obj;
}

export function tabla(columnas, filas, vacio = t('sinDatos')) {
  const cab = columnas.map(c => `<th class="${c.num ? 'num' : ''}">${esc(c.t)}</th>`).join('');
  const cuerpo = filas.length
    ? filas.map(f => '<tr>' + columnas.map(c => `<td class="${c.num ? 'num' : ''}">${c.html ? c.html(f) : esc(c.v(f))}</td>`).join('') + '</tr>').join('')
    : `<tr><td class="vacio" colspan="${columnas.length}">${esc(vacio)}</td></tr>`;
  return `<div class="tabla-env"><table><thead><tr>${cab}</tr></thead><tbody>${cuerpo}</tbody></table></div>`;
}

export function mostrarError(e) {
  aviso(e.message || String(e), 'error');
}

/** Imprime un fragmento HTML (comprobante, orden de compra) con la impresora del sistema (IH-03). */
export function imprimir(html) {
  const zona = document.getElementById('impresion');
  zona.innerHTML = html;
  window.print();
  setTimeout(() => { zona.innerHTML = ''; }, 500);
}

/** Barra de stock frente al maximo, con el color del semaforo (IU-03). */
export function medidor(stock, minimo, maximo, estado = 'VERDE', texto = '') {
  const tope = Math.max(Number(maximo) || 0, Number(minimo) * 2 || 0, Number(stock) || 0, 1);
  const pct = Math.max(2, Math.min(100, Math.round(Number(stock || 0) / tope * 100)));
  return `<span class="medidor"><span>${esc(texto)}</span><span class="pista"><i class="${esc(estado)}" style="width:${pct}%"></i></span></span>`;
}
