// UIReportes: RF-17 (inventario, movimientos, mermas y ventas por rango de fechas, exportables)
import { get } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, cant, unidad, hoyISO, tabla } from '../ui.js';

const REPORTES = {
  inventario: { n: 'Estado del inventario', rango: false, cols: [
    { t: 'Código', v: f => f.codigo }, { t: 'Producto', v: f => f.nombre }, { t: 'Categoría', v: f => f.categoria },
    { t: 'Stock', num: true, v: f => `${cant(f.stock_actual)} ${unidad(f.unidad_medida)}` }, { t: 'Mín', num: true, v: f => cant(f.stock_minimo) },
    { t: 'Máx', num: true, v: f => cant(f.stock_maximo) }, { t: 'Próx. venc.', v: f => f.proximo_vencimiento || '' },
    { t: 'Valor costo', num: true, v: f => pesos(f.valor_costo) }], total: f => Number(f.valor_costo) },
  movimientos: { n: 'Movimientos de entrada y salida', rango: true, cols: [
    { t: 'Código', v: f => f.codigo }, { t: 'Producto', v: f => f.nombre }, { t: 'Tipo', v: f => f.tipo },
    { t: 'Cantidad', num: true, v: f => cant(f.cantidad) }, { t: 'Registros', num: true, v: f => f.registros }] },
  mermas: { n: 'Pérdidas acumuladas por merma', rango: true, cols: [
    { t: 'Código', v: f => f.codigo }, { t: 'Producto', v: f => f.nombre }, { t: 'Causa', v: f => f.causa },
    { t: 'Cantidad', num: true, v: f => cant(f.cantidad) }, { t: 'Registros', num: true, v: f => f.registros },
    { t: 'Pérdida', num: true, v: f => pesos(f.perdida) }], total: f => Number(f.perdida) },
  ventas: { n: 'Ventas por producto', rango: true, cols: [
    { t: 'Código', v: f => f.codigo }, { t: 'Producto', v: f => f.nombre }, { t: 'Cantidad', num: true, v: f => `${cant(f.cantidad)} ${unidad(f.unidad_medida)}` },
    { t: 'Total vendido', num: true, v: f => pesos(f.total_vendido) }, { t: 'Ganancia estimada', num: true, v: f => pesos(f.ganancia_estimada) }],
    total: f => Number(f.total_vendido) }
};

export async function render(cont) {
  const primero = hoyISO().slice(0, 8) + '01';
  cont.innerHTML = `<h1>${t('reportes')}</h1>
    <div class="tarjeta fila" style="margin-bottom:14px">
      <label>Reporte<select id="tipo">${Object.entries(REPORTES).map(([k, r]) => `<option value="${k}">${r.n}</option>`).join('')}</select></label>
      <label>${t('desde')}<input type="date" id="d" value="${primero}"></label>
      <label>${t('hasta')}<input type="date" id="h" value="${hoyISO()}"></label>
      <button class="btn primario" id="ir">${t('consultar')}</button>
      <button class="btn secundario" id="csv">${t('exportar')}</button>
      <button class="btn secundario" id="imp">Imprimir / PDF</button></div>
    <div id="res"></div>`;
  const $ = s => cont.querySelector(s);
  const params = () => `desde=${$('#d').value}&hasta=${$('#h').value}`;
  const cargar = async () => {
    const tipo = $('#tipo').value;
    const def = REPORTES[tipo];
    $('#d').disabled = $('#h').disabled = !def.rango;
    const r = await get(`/reportes/${tipo}?${params()}`);
    const total = def.total ? r.filas.reduce((s, f) => s + def.total(f), 0) : null;
    $('#res').innerHTML = `<h2>${esc(def.n)} ${def.rango ? `<small class="sub">${esc(r.desde)} a ${esc(r.hasta)}</small>` : ''}</h2>
      ${total !== null ? `<p><strong>Total: ${pesos(total)}</strong></p>` : ''}${tabla(def.cols, r.filas)}`;
  };
  $('#ir').onclick = cargar;
  $('#tipo').onchange = cargar;
  $('#csv').onclick = () => { location.href = `/api/reportes/${$('#tipo').value}?${params()}&formato=csv`; };
  $('#imp').onclick = () => window.print();
  await cargar();
}
