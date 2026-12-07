// Parametros del sistema: tolerancia de merma (RF-14), dias de alerta (RF-15), limite RN-01
import { get, put, post } from '../api.js';
import { t } from '../i18n.js';
import { esc, aviso, mostrarError } from '../ui.js';

export async function render(cont) {
  const lista = await get('/admin/parametros');
  cont.innerHTML = `<h1>${t('parametros')}</h1><div class="rejilla f2">${lista.map(p => `<form class="tarjeta" data-clave="${esc(p.clave)}">
    <h3>${esc(p.clave)}</h3><p class="sub">${esc(p.descripcion)}</p>
    <div class="fila"><label>Valor<input type="number" name="valor" step="0.1" value="${esc(p.valor)}" required></label>
    <button class="btn primario">${t('guardar')}</button></div></form>`).join('')}</div>
    <div class="tarjeta" style="margin-top:14px"><h3>Copia de seguridad (AS-04)</h3>
      <p class="sub">El sistema hace un respaldo automático cada noche a las 11:00 p. m. y guarda los últimos 30. También puede hacerlo ahora.</p>
      <button class="btn secundario" id="respaldo">Hacer respaldo ahora</button></div>`;
  cont.querySelector('#respaldo').onclick = async () => {
    try { const r = await post('/admin/respaldo'); aviso(`Respaldo creado: ${r.archivo}`, 'ok'); } catch (e) { mostrarError(e); }
  };
  cont.querySelectorAll('form').forEach(f => f.onsubmit = async ev => {
    ev.preventDefault();
    try { await put('/admin/parametros/' + f.dataset.clave, { valor: f.valor.value }); aviso(t('guardado'), 'ok'); }
    catch (e) { mostrarError(e); }
  });
}
