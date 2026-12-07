// UIAlertas: RF-15, RF-14 (merma fuera de tolerancia) y RN-01 (merma critica)
import { get, post } from '../api.js';
import { t } from '../i18n.js';
import { esc, fecha, aviso, mostrarError } from '../ui.js';

const NOMBRES = { STOCK_BAJO: 'Stock bajo', STOCK_EXCESO: 'Exceso de stock', PROXIMO_VENCER: 'Próximo a vencer', LOTE_VENCIDO: 'Lote vencido',
  MERMA_TOLERANCIA: 'Merma fuera de tolerancia', MERMA_CRITICA: 'Pérdida crítica por merma' };

export async function render(cont) {
  let pendientes = true;
  cont.innerHTML = `<h1>${t('alertas')}</h1>
    <p class="sub">El sistema evalúa las alertas después de cada movimiento y cada hora. Las de stock y vencimiento se cierran solas cuando la condición desaparece.</p>
    <div class="pestanas"><button class="activa" data-p="1">Pendientes</button><button data-p="0">Todas</button>
      <button id="evaluar" style="margin-left:auto" class="btn secundario peq">Evaluar ahora</button></div>
    <div class="tarjeta" id="lista"></div>`;
  const cargar = async () => {
    const lista = await get('/alertas?pendientes=' + pendientes);
    cont.querySelector('#lista').innerHTML = lista.map(a => `<div class="alerta-linea">
      <span class="chip ${a.nivel}">${esc(NOMBRES[a.tipo] || a.tipo)}</span>
      <p>${esc(a.mensaje)}<br><small>${fecha(a.fecha)}${a.atendida ? ' · atendida' : ''}</small></p>
      ${a.atendida ? '' : `<button class="btn secundario peq" data-at="${a.id}">${t('atendida')}</button>`}</div>`).join('')
      || `<p class="vacio">Sin alertas ${pendientes ? 'pendientes' : ''}.</p>`;
  };
  cont.addEventListener('click', async ev => {
    const p = ev.target.closest('[data-p]');
    if (p) { pendientes = p.dataset.p === '1'; cont.querySelectorAll('[data-p]').forEach(b => b.classList.toggle('activa', b === p)); cargar(); }
    const at = ev.target.closest('[data-at]');
    if (at) { try { await post(`/alertas/${at.dataset.at}/atendida`); cargar(); } catch (e) { mostrarError(e); } }
  });
  cont.querySelector('#evaluar').onclick = async () => { const r = await post('/alertas/evaluar'); aviso(`${r.pendientes} alerta(s) pendientes`); cargar(); };
  await cargar();
}
