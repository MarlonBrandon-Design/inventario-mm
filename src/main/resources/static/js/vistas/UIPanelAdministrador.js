// UIPanelAdministrador: vista ejecutiva (IU-02)
import { get } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, fecha } from '../ui.js';
import { icono } from '../iconos.js';

const NOMBRES = { STOCK_BAJO: 'Stock bajo', STOCK_EXCESO: 'Exceso de stock', PROXIMO_VENCER: 'Próximo a vencer', LOTE_VENCIDO: 'Lote vencido',
  MERMA_TOLERANCIA: 'Merma fuera de tolerancia', MERMA_CRITICA: 'Pérdida crítica por merma' };

function saludo() {
  const h = new Date().getHours();
  return t(h < 12 ? 'buenosDias' : h < 19 ? 'buenasTardes' : 'buenasNoches');
}

export async function render(cont, ctx) {
  const d = await get('/panel');
  const dias = d.ventasUltimos7Dias || [];
  const max = Math.max(1, ...dias.map(x => Number(x.total)));
  const nombre = (ctx.usuario.nombreCompleto || '').split(' ')[0];
  const kpi = (clase, ico, etiqueta, valor, extra = '') =>
    `<div class="tarjeta kpi ${clase}"><span class="kpi-ico">${icono(ico)}</span><small>${etiqueta}</small><strong>${valor}</strong>${extra}</div>`;
  cont.innerHTML = `
    <div class="saludo">
      <div><h1>${saludo()}, ${esc(nombre)}</h1><p class="sub">Así va la tienda hoy y en lo que lleva el mes.</p></div>
      <div class="atajos-rapidos" style="margin:0">
        <a class="btn acento" href="#/pos">${icono('shopping-cart')} Nueva venta</a>
        <a class="btn secundario" href="#/recepcion">${icono('truck')} Registrar entrada</a>
        <a class="btn secundario" href="#/compras">${icono('clipboard-list')} Pedir a proveedores</a>
      </div>
    </div>
    <div class="rejilla k4">
      ${kpi('destacado', 'banknote', 'Ventas de hoy', pesos(d.total_hoy), `<small>${d.ventas_hoy} venta(s) · efectivo ${pesos(d.efectivo_hoy)} · transf. ${pesos(d.transferencia_hoy)}</small>`)}
      ${kpi('', 'trending-up', 'Ventas del mes', pesos(d.total_mes))}
      ${kpi('', 'warehouse', 'Valor del inventario (costo)', pesos(d.valor_inventario))}
      ${kpi('rojo', 'package-minus', 'Pérdida por merma del mes', pesos(d.merma_mes))}
    </div>
    <div class="rejilla f2" style="margin-top:14px">
      ${kpi('mango', 'shopping-basket', 'Productos en o bajo el mínimo', d.productos_bajo_minimo,
        `<a href="#/compras">Ver sugerencias de compra ${icono('arrow-right')}</a>`)}
      ${kpi('mango', 'triangle-alert', 'Alertas pendientes', d.alertas_pendientes, `<a href="#/alertas">Revisar alertas ${icono('arrow-right')}</a>`)}
    </div>
    <div class="rejilla" style="margin-top:14px;grid-template-columns:repeat(auto-fit,minmax(min(100%,420px),1fr))">
      <div class="tarjeta"><h3>${icono('chart-column')} Ventas de los últimos 7 días</h3>
        ${dias.length ? `<div class="barras">${dias.map(x => `<div title="${pesos(x.total)}"><small>${pesos(x.total)}</small>
          <span class="b" style="height:${Math.max(2, Math.round(Number(x.total) / max * 82))}%"></span>${esc(String(x.dia).slice(5))}</div>`).join('')}</div>`
          : `<div class="vacio-grande">${icono('chart-column')}<span>${t('sinDatos')}</span></div>`}</div>
      <div class="tarjeta"><h3>${icono('bell')} Alertas recientes</h3>
        ${(d.alertas || []).map(a => `<div class="alerta-linea ${a.nivel}"><span class="chip ${a.nivel}">${esc(NOMBRES[a.tipo] || a.tipo)}</span>
          <p>${esc(a.mensaje)}<br><small>${fecha(a.fecha)}</small></p></div>`).join('')
          || `<div class="vacio-grande">${icono('circle-check')}<span>Sin alertas pendientes.</span></div>`}</div>
    </div>`;
}
