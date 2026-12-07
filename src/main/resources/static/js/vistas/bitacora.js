// Bitacora de auditoria inalterable (AS-07)
import { get } from '../api.js';
import { t } from '../i18n.js';
import { fecha, hoyISO, tabla } from '../ui.js';

export async function render(cont) {
  const hace30 = new Date(Date.now() - 29 * 864e5).toLocaleDateString('en-CA');
  cont.innerHTML = `<h1>${t('bitacora')}</h1><p class="sub">Registro inalterable de ajustes de inventario, cambios de precio, inactivaciones y demás acciones sensibles. La base de datos impide modificarlo o borrarlo.</p>
    <div class="tarjeta fila" style="margin-bottom:14px"><label>${t('desde')}<input type="date" id="d" value="${hace30}"></label>
    <label>${t('hasta')}<input type="date" id="h" value="${hoyISO()}"></label><button class="btn primario" id="ir">${t('consultar')}</button></div><div id="lista"></div>`;
  const cargar = async () => {
    const lista = await get(`/admin/bitacora?desde=${cont.querySelector('#d').value}&hasta=${cont.querySelector('#h').value}`);
    cont.querySelector('#lista').innerHTML = tabla([
      { t: t('fecha'), v: b => fecha(b.fecha) }, { t: t('usuario'), v: b => `${b.nombreUsuario} (ID ${b.usuarioId})` },
      { t: 'Acción', v: b => b.accion }, { t: 'Entidad', v: b => b.entidad + (b.entidadId ? ' #' + b.entidadId : '') }, { t: 'Detalle', v: b => b.detalle }
    ], lista);
  };
  cont.querySelector('#ir').onclick = cargar;
  await cargar();
}
