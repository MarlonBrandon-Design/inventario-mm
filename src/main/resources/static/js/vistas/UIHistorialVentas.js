// Historial de ventas: el Tendero ve las suyas del dia, el Administrador todas por rango de fechas
import { get } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, fecha, hoyISO, tabla, abrirModal, imprimir } from '../ui.js';
import { reciboHtml } from './UIPuntoVenta.js';

export async function render(cont, ctx) {
  cont.innerHTML = `<h1>${ctx.esAdmin ? t('ventas') : t('misVentas')}</h1>
    ${ctx.esAdmin ? `<div class="tarjeta fila" style="margin-bottom:14px">
      <label>${t('desde')}<input type="date" id="desde" value="${hoyISO()}"></label>
      <label>${t('hasta')}<input type="date" id="hasta" value="${hoyISO()}"></label>
      <button class="btn primario" id="ir">${t('consultar')}</button></div>` : ''}
    <div id="resumen" class="rejilla k4" style="margin-bottom:14px"></div><div id="lista"></div>`;
  const cargar = async () => {
    const params = ctx.esAdmin ? `?desde=${cont.querySelector('#desde').value}&hasta=${cont.querySelector('#hasta').value}` : '';
    const lista = await get('/ventas' + params);
    const completadas = lista.filter(v => v.estado === 'COMPLETADA');
    cont.querySelector('#resumen').innerHTML = `
      <div class="tarjeta kpi"><small>Ventas completadas</small><strong>${completadas.length}</strong></div>
      <div class="tarjeta kpi"><small>${t('total')}</small><strong>${pesos(completadas.reduce((s, v) => s + Number(v.total), 0))}</strong></div>
      <div class="tarjeta kpi"><small>Canceladas</small><strong>${lista.filter(v => v.estado === 'CANCELADA').length}</strong></div>`;
    cont.querySelector('#lista').innerHTML = tabla([
      { t: '#', v: v => v.id }, { t: t('fecha'), v: v => fecha(v.fecha) }, { t: t('usuario'), v: v => v.usuarioNombre },
      { t: t('estado'), html: v => `<span class="chip ${v.estado === 'COMPLETADA' ? 'VERDE' : v.estado === 'CANCELADA' ? 'gris' : 'AMARILLO'}">${esc(v.estado)}</span>` },
      { t: t('total'), num: true, v: v => pesos(v.total) },
      { t: '', html: v => `<button class="btn enlace" data-ver="${v.id}">Ver</button>` }
    ], lista);
  };
  cont.addEventListener('click', async ev => {
    const b = ev.target.closest('[data-ver]');
    if (!b) return;
    const v = await get('/ventas/' + b.dataset.ver);
    const html = reciboHtml(v);
    const m = abrirModal(`${html}<div class="acciones"><button class="btn secundario" id="imp">${t('imprimir')}</button>
      <button class="btn primario" data-cerrar>${t('cerrar')}</button></div>`);
    m.querySelector('#imp').onclick = () => imprimir(html);
  });
  if (ctx.esAdmin) cont.querySelector('#ir').onclick = cargar;
  await cargar();
}
