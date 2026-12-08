// Panel del Tendero: consulta agil de precios y stock (RF-02, RP-01, IU-03) y CUS-06 Consultar stock (umbrales y sugerencias de compra)
import { get } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, cant, unidad, chipEstado, tabla, medidor } from '../ui.js';
import { icono } from '../iconos.js';

export async function render(cont) {
  cont.innerHTML = `<h1>${t('consulta')}</h1>
    <p class="sub">Rojo: sin existencias o con lote caducado. Amarillo: en el mínimo o próximo a vencer. Verde: óptimo.</p>
    <div class="tarjeta" style="margin-bottom:14px"><div class="campo-icono">${icono('search')}<input id="q" type="search" placeholder="${t('buscarProducto')}" autofocus style="min-height:50px;font-size:1.05rem"></div></div>
    <div id="lista"></div>
    <h2 style="margin-top:28px">${icono('shopping-basket')} Sugerencias de compra <small class="sub">(productos en o bajo el mínimo)</small></h2>
    <div id="sugerencias"></div>`;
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
      { t: t('stock'), num: true, html: r => medidor(r.producto.stockActual, r.producto.stockMinimo, r.producto.stockMaximo, r.estado,
          cant(r.producto.stockActual) + ' ' + unidad(r.producto.unidadMedida)) },
      { t: t('stockMin') + ' / ' + t('stockMax'), num: true, v: r => cant(r.producto.stockMinimo) + ' / ' + cant(r.producto.stockMaximo) },
      { t: t('vence'), v: r => r.proximoVencimiento || '' },
      { t: 'Empaque padre', v: r => r.producto.productoPadreNombre ? `${r.producto.productoPadreNombre} (x${cant(r.producto.factorConversion)})` : '' }
    ], lista);
  };
  q.addEventListener('input', () => { clearTimeout(temporizador); temporizador = setTimeout(cargar, 250); });
  await cargar();
  const grupos = await get('/compras/sugerencias');
  const filas = grupos.flatMap(g => g.items.map(i => ({ ...i, proveedor: g.proveedorNombre })));
  cont.querySelector('#sugerencias').innerHTML = tabla([
    { t: t('nombre'), v: i => i.nombre }, { t: t('proveedor'), v: i => i.proveedor },
    { t: t('stock'), num: true, v: i => cant(i.stockActual) + ' ' + unidad(i.unidadMedida) },
    { t: t('stockMin'), num: true, v: i => cant(i.stockMinimo) },
    { t: 'Sugerido', num: true, v: i => cant(i.cantidadSugerida) + ' ' + unidad(i.unidadMedida) }
  ], filas);
  q.focus();
}
