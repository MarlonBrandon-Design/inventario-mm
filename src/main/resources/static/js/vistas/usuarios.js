// Administracion de perfiles y roles (RF-02)
import { get, post, put } from '../api.js';
import { t } from '../i18n.js';
import { esc, fecha, tabla, abrirModal, cerrarModal, aviso, leerFormulario } from '../ui.js';

export async function render(cont) {
  const lista = await get('/admin/usuarios');
  cont.innerHTML = `<h1>${t('usuarios')}</h1><p class="sub">El Tendero opera el punto de venta, las mermas y la recepción; no ve precios de compra, reportes ni configuración.</p>
    <div class="acciones" style="margin:0 0 12px"><button class="btn primario" id="nuevo">+ ${t('nuevo')} usuario</button></div>` + tabla([
    { t: t('usuario'), v: u => u.nombreUsuario }, { t: t('nombre'), v: u => u.nombreCompleto },
    { t: t('rol'), v: u => u.rol }, { t: t('estado'), html: u => u.activo ? '<span class="chip VERDE">Activo</span>' : '<span class="chip gris">Inactivo</span>' },
    { t: 'Creado', v: u => fecha(u.creadoEn) },
    { t: '', html: u => `<button class="btn enlace" data-ed="${u.id}">${t('editar')}</button><button class="btn enlace" data-cl="${u.id}">Restablecer contraseña</button>` }
  ], lista);
  const recargar = () => render(cont);
  const error = (m, e) => { m.querySelector('#e').innerHTML = `<div class="mensaje error">${esc(e.message)}</div>`; };
  cont.querySelector('#nuevo').onclick = () => {
    const m = abrirModal(`<h3>${t('nuevo')} usuario</h3><form class="rejilla">
      <label>${t('usuario')}<input name="nombreUsuario" required pattern="[A-Za-z0-9._-]{3,50}" autocomplete="off"></label>
      <label>${t('nombre')} completo<input name="nombreCompleto" required maxlength="120"></label>
      <label>${t('rol')}<select name="rol"><option value="TENDERO">TENDERO</option><option value="ADMINISTRADOR">ADMINISTRADOR</option></select></label>
      <label>Contraseña inicial (mínimo 8)<input type="password" name="clave" minlength="8" required autocomplete="new-password"></label>
      <div id="e"></div><div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button><button class="btn primario">${t('guardar')}</button></div></form>`);
    m.querySelector('form').onsubmit = async ev => { ev.preventDefault(); try { await post('/admin/usuarios', leerFormulario(ev.target)); cerrarModal(); recargar(); } catch (e) { error(m, e); } };
  };
  cont.querySelectorAll('[data-ed]').forEach(b => b.onclick = () => {
    const u = lista.find(x => x.id === Number(b.dataset.ed));
    const m = abrirModal(`<h3>${esc(u.nombreUsuario)}</h3><form class="rejilla">
      <label>${t('nombre')} completo<input name="nombreCompleto" required value="${esc(u.nombreCompleto)}"></label>
      <label>${t('rol')}<select name="rol">${['TENDERO', 'ADMINISTRADOR'].map(r => `<option ${r === u.rol ? 'selected' : ''}>${r}</option>`).join('')}</select></label>
      <label class="check"><input type="checkbox" name="activo" ${u.activo ? 'checked' : ''}> ${t('activo')}</label>
      <div id="e"></div><div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button><button class="btn primario">${t('guardar')}</button></div></form>`);
    m.querySelector('form').onsubmit = async ev => { ev.preventDefault(); try { await put('/admin/usuarios/' + u.id, leerFormulario(ev.target)); cerrarModal(); recargar(); } catch (e) { error(m, e); } };
  });
  cont.querySelectorAll('[data-cl]').forEach(b => b.onclick = () => {
    const m = abrirModal(`<h3>Restablecer contraseña</h3><form class="rejilla">
      <label>Nueva contraseña (mínimo 8)<input type="password" name="clave" minlength="8" required autocomplete="new-password"></label>
      <div id="e"></div><div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button><button class="btn primario">${t('guardar')}</button></div></form>`);
    m.querySelector('form').onsubmit = async ev => { ev.preventDefault(); try { await post(`/admin/usuarios/${b.dataset.cl}/clave`, leerFormulario(ev.target)); cerrarModal(); aviso(t('guardado'), 'ok'); } catch (e) { error(m, e); } };
  });
}
