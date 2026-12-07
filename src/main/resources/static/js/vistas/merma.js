// UIRegistroMerma: CU Registro de Merma (RF-14)
import { post } from '../api.js';
import { t } from '../i18n.js';
import { esc, cant, unidad, pesos, abrirModal, cerrarModal, aviso } from '../ui.js';
import { selectorProducto } from './selector.js';

const CAUSAS = { DERRAME: 'Derrame', DANO: 'Daño', MANIPULACION: 'Manipulación', VENCIMIENTO: 'Vencimiento', OTRA: 'Otra' };

export async function render(cont) {
  cont.innerHTML = `<h1>${t('merma')}</h1>
    <p class="sub">Registre la baja de mercancía por derrame, daño, manipulación o vencimiento. Si supera la tolerancia (1 % a 3 % del stock),
    el sistema pide una justificación y avisa al Administrador.</p>
    <div class="tarjeta" style="max-width:640px"><button class="btn primario" id="abrir">${t('merma')}</button></div>`;
  cont.querySelector('#abrir').onclick = () => abrirMerma();
  abrirMerma();
}

/** Abre el formulario de merma. Se usa desde esta vista y desde el punto de venta (flujo alterno del CU de venta). */
export function abrirMerma(productoInicial = null) {
  let producto = productoInicial;
  const m = abrirModal(`<h3>${t('merma')}</h3>
    <div id="m-sel"></div>
    <form id="m-form" class="rejilla" style="margin-top:10px">
      <p id="m-prod" class="sub"></p>
      <div class="fila">
        <label>${t('cantidad')} / peso<input type="number" name="cantidad" min="0.001" step="0.001" required inputmode="decimal"></label>
        <label>${t('causa')}<select name="causa">${Object.entries(CAUSAS).map(([k, v]) => `<option value="${k}">${v}</option>`).join('')}</select></label>
      </div>
      <label id="m-just" hidden>${t('justificacion')} (obligatoria)<textarea name="justificacion" rows="2" maxlength="300"></textarea></label>
      <div id="m-error"></div>
      <div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button>
        <button class="btn primario">${t('registrar')}</button></div>
    </form>`);
  const pintarProducto = () => {
    m.querySelector('#m-prod').innerHTML = producto
      ? `<strong>${esc(producto.nombre)}</strong> · stock actual ${cant(producto.stockActual)} ${unidad(producto.unidadMedida)}`
      : 'Seleccione el producto.';
  };
  const sel = selectorProducto(m.querySelector('#m-sel'), p => { producto = p; pintarProducto(); m.querySelector('[name=cantidad]').focus(); },
    { mostrarPrecio: false });
  pintarProducto();
  if (producto) m.querySelector('[name=cantidad]').focus(); else sel.enfocar();
  m.querySelector('#m-form').onsubmit = async ev => {
    ev.preventDefault();
    if (!producto) { m.querySelector('#m-error').innerHTML = `<div class="mensaje error">Seleccione el producto.</div>`; return; }
    const f = ev.target;
    try {
      const r = await post('/inventario/mermas', {
        productoId: producto.id, cantidad: Number(f.cantidad.value), causa: f.causa.value,
        justificacion: f.justificacion.value || null
      });
      cerrarModal();
      aviso(`Merma registrada: ${cant(r.cantidad)} de ${r.productoNombre} (${pesos(r.costoPerdida)})`
        + (r.superaTolerancia ? '. Se notificó al Administrador.' : ''), 'ok');
    } catch (e) {
      if (e.codigo === 'REQUIERE_JUSTIFICACION') {
        m.querySelector('#m-just').hidden = false;
        m.querySelector('[name=justificacion]').focus();
        m.querySelector('#m-error').innerHTML = `<div class="mensaje info">${esc(e.message)}</div>`;
      } else {
        m.querySelector('#m-error').innerHTML = `<div class="mensaje error">${esc(e.message)}</div>`;
      }
    }
  };
}
