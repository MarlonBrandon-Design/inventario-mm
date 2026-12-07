// UIPanelAdministrador: vista ejecutiva (IU-02)
import { get } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, fecha } from '../ui.js';

export async function render(cont) {
  const d = await get('/panel');
  const dias = d.ventasUltimos7Dias || [];
  const max = Math.max(1, ...dias.map(x => Number(x.total)));
  cont.innerHTML = `<h1>${t('panel')}</h1><p class="sub">Resumen del día y del mes en curso.</p>
    <div class="rejilla k4">
      <div class="tarjeta kpi"><small>Ventas de hoy</small><strong>${pesos(d.total_hoy)}</strong><small>${d.ventas_hoy} venta(s)</small></div>
      <div class="tarjeta kpi"><small>Efectivo / transferencias hoy</small><strong style="font-size:1.1rem">${pesos(d.efectivo_hoy)} · ${pesos(d.transferencia_hoy)}</strong></div>
      <div class="tarjeta kpi"><small>Ventas del mes</small><strong>${pesos(d.total_mes)}</strong></div>
      <div class="tarjeta kpi"><small>Pérdida por merma del mes</small><strong style="color:var(--rojo)">${pesos(d.merma_mes)}</strong></div>
      <div class="tarjeta kpi"><small>Valor del inventario (costo)</small><strong>${pesos(d.valor_inventario)}</strong></div>
      <div class="tarjeta kpi"><small>Productos en o bajo el mínimo</small><strong>${d.productos_bajo_minimo}</strong><a href="#/compras">Ver sugerencias de compra</a></div>
      <div class="tarjeta kpi"><small>Alertas pendientes</small><strong>${d.alertas_pendientes}</strong><a href="#/alertas">Ver alertas</a></div>
    </div>
    <div class="rejilla f2" style="margin-top:14px">
      <div class="tarjeta"><h3>Ventas últimos 7 días</h3>
        ${dias.length ? `<div class="barras">${dias.map(x => `<div title="${pesos(x.total)}"><small>${pesos(x.total)}</small>
          <span class="b" style="height:${Math.round(Number(x.total) / max * 100)}%"></span>${esc(String(x.dia).slice(5))}</div>`).join('')}</div>`
          : `<p class="sub">${t('sinDatos')}</p>`}</div>
      <div class="tarjeta"><h3>Alertas recientes</h3>
        ${(d.alertas || []).map(a => `<div class="alerta-linea"><span class="chip ${a.nivel}">${esc(a.tipo.replace('_', ' '))}</span>
          <p>${esc(a.mensaje)}<br><small>${fecha(a.fecha)}</small></p></div>`).join('') || `<p class="sub">Sin alertas pendientes.</p>`}</div>
    </div>`;
}
