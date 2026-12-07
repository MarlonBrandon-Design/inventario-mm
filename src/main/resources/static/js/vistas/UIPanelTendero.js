// Consulta agil de precios y stock para el Tendero (RF-02, RP-01, IU-03)
import { get } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, cant, unidad, chipEstado, tabla } from '../ui.js';

export async function render(cont) {
  cont.innerHTML = `<h1>${t('consulta')}</h1>
    <p class="sub">Rojo: sin existencias o con lote caducado. Amarillo: en el mínimo o próximo a vencer. Verde: óptimo.</p>
    <div class="tarjeta" style="margin-bottom:14px"><input id="q" type="search" placeholder="${t('buscarProducto')}" autofocus></div>
    <div id="lista"></div>`;
  const q = cont.querySelector('#q');
  let temporizador;
  const cargar = async () => {
    const lista = await get('/catalogo/productos?q=' + encodeURIComponent(q.value.trim()));
    cont.querySelector('#lista').innerHTML = tabla([
      { t: t('estado'), html: r => chipEstado(r.estado, r.motivoEstado) },
      { t: t('codigo'), v: r => r.producto.codigo },
      { t: t('nombre'), v: r => r.producto.nombre },
      { t: t('categoria'), v: r => r.producto.categoriaNombre },
      { t: t('precioVenta'), num: true, v: r => pesos(r.producto.precioVenta) + ' / ' + unidad(r.producto.unidadMedida) },
      { t: t('stock'), num: true, v: r => cant(r.producto.stockActual) + ' ' + unidad(r.producto.unidadMedida) },
      { t: t('vence'), v: r => r.proximoVencimiento || '' },
      { t: 'Empaque padre', v: r => r.producto.productoPadreNombre ? `${r.producto.productoPadreNombre} (x${cant(r.producto.factorConversion)})` : '' }
    ], lista);
  };
  q.addEventListener('input', () => { clearTimeout(temporizador); temporizador = setTimeout(cargar, 250); });
  await cargar();
  q.focus();
}
