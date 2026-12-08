// Vista (capa de presentacion): enrutador y paneles segun rol (IU-02, RF-02)
import { api, post, cuandoExpire } from './api.js';
import { t, aplicarTextos, alternarIdioma, idiomaActual, observarTraduccion, traducirArbol } from './i18n.js';
import { abrirModal, cerrarModal, modalAbierto, aviso, mostrarError, esc, leerFormulario } from './ui.js';
import { iniciarLogin, mostrarLogin } from './vistas/UIlogin.js';
import { icono } from './iconos.js';

const RUTAS = {
  panel:      { m: './vistas/UIPanelAdministrador.js', i: 'layout-dashboard',      roles: ['ADMINISTRADOR'], grupo: 'menuOperacion' },
  pos:        { m: './vistas/UIPuntoVenta.js', i: 'shopping-cart',        roles: ['ADMINISTRADOR', 'TENDERO'], grupo: 'menuOperacion' },
  consulta:   { m: './vistas/UIPanelTendero.js', i: 'search',   roles: ['TENDERO'], grupo: 'menuOperacion' },
  merma:      { m: './vistas/UIRegistroMerma.js', i: 'package-minus',      roles: ['ADMINISTRADOR', 'TENDERO'], grupo: 'menuOperacion' },
  recepcion:  { m: './vistas/UIRecepcionMercancia.js', i: 'truck',  roles: ['ADMINISTRADOR', 'TENDERO'], grupo: 'menuOperacion' },
  'mis-ventas': { m: './vistas/UIHistorialVentas.js', i: 'receipt',   roles: ['TENDERO'], grupo: 'menuOperacion' },
  catalogo:   { m: './vistas/UICatalogoProductos.js', i: 'package',   roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  inventario: { m: './vistas/UIInventario.js', i: 'warehouse', roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  compras:    { m: './vistas/UIOrdenCompra.js', i: 'clipboard-list',    roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  alertas:    { m: './vistas/UIAlertas.js', i: 'bell',    roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  ventas:     { m: './vistas/UIHistorialVentas.js', i: 'receipt',     roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  reportes:   { m: './vistas/UIReportes.js', i: 'chart-column',   roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  usuarios:   { m: './vistas/UIGestionUsuarios.js', i: 'users',   roles: ['ADMINISTRADOR'], grupo: 'menuAdmin' },
  bitacora:   { m: './vistas/UIBitacora.js', i: 'scroll-text',   roles: ['ADMINISTRADOR'], grupo: 'menuAdmin' },
  parametros: { m: './vistas/UIParametros.js', i: 'sliders-horizontal', roles: ['ADMINISTRADOR'], grupo: 'menuAdmin' }
};
const ETIQUETA = { 'mis-ventas': 'misVentas' };

const estado = { usuario: null, limpieza: null, alertas: 0, ruta: null };

/** Reemplaza cada <span data-icono="nombre"> por su icono SVG. */
export function pintarIconos(raiz = document) {
  raiz.querySelectorAll('[data-icono]').forEach(el => { if (!el.firstElementChild) el.innerHTML = icono(el.dataset.icono); });
}

function abrirMenu(abrir) {
  document.getElementById('lateral').classList.toggle('abierto', abrir);
  document.getElementById('velo').classList.toggle('visible', abrir);
}

/** Convierte el h1 y la descripcion de cada vista en un encabezado con icono. */
function armarEncabezado(cont, ruta) {
  const h1 = cont.querySelector(':scope > h1');
  if (!h1 || h1.closest('.encabezado')) return;
  const sub = h1.nextElementSibling && h1.nextElementSibling.matches('p.sub') ? h1.nextElementSibling : null;
  const cab = document.createElement('div');
  cab.className = 'encabezado';
  cab.innerHTML = `<span class="insignia">${icono(ruta.i)}</span><div class="textos"></div>`;
  h1.before(cab);
  cab.querySelector('.textos').append(h1);
  if (sub) cab.querySelector('.textos').append(sub);
}

function rutaInicial() { return estado.usuario.rol === 'ADMINISTRADOR' ? 'panel' : 'pos'; }

function pintarMenu(actual) {
  const menu = document.getElementById('menu');
  let grupo = null;
  let html = '';
  for (const [clave, r] of Object.entries(RUTAS)) {
    if (!r.roles.includes(estado.usuario.rol)) continue;
    if (r.grupo !== grupo) { grupo = r.grupo; html += `<div class="grupo">${esc(t(grupo))}</div>`; }
    const cuenta = clave === 'alertas' && estado.alertas ? `<span class="cuenta">${estado.alertas}</span>` : '';
    html += `<a href="#/${clave}" class="${clave === actual ? 'activo' : ''}">${icono(r.i)}<span>${esc(t(ETIQUETA[clave] || clave))}</span>${cuenta}</a>`;
  }
  menu.innerHTML = html;
}

async function navegar() {
  if (!estado.usuario) return;
  let clave = location.hash.replace(/^#\/?/, '').split('?')[0] || rutaInicial();
  const ruta = RUTAS[clave];
  if (!ruta || !ruta.roles.includes(estado.usuario.rol)) {   // RF-02: no se muestran opciones de otro rol
    location.hash = '#/' + rutaInicial();
    return;
  }
  if (estado.limpieza) { estado.limpieza(); estado.limpieza = null; }
  if (modalAbierto()) cerrarModal();
  estado.ruta = clave;
  pintarMenu(clave);
  abrirMenu(false);
  document.getElementById('miga-grupo').textContent = t(ruta.grupo);
  document.getElementById('miga-pagina').textContent = t(ETIQUETA[clave] || clave);
  document.getElementById('fecha-hoy').textContent = new Date().toLocaleDateString(idiomaActual() === 'en' ? 'en-US' : 'es-CO', { weekday: 'long', day: 'numeric', month: 'long' });
  const cont = document.getElementById('contenido');
  cont.innerHTML = `<p class="sub">${t('cargando')}</p>`;
  try {
    const modulo = await import(ruta.m);
    const limpieza = await modulo.render(cont, { usuario: estado.usuario, esAdmin: estado.usuario.rol === 'ADMINISTRADOR' });
    if (typeof limpieza === 'function') estado.limpieza = limpieza;
    armarEncabezado(cont, ruta);
    traducirArbol(cont);
    traducirArbol(document.querySelector('.barra'));
  } catch (e) {
    if (e.estado !== 401) { cont.innerHTML = `<div class="mensaje error">${esc(e.message)}</div>`; }
  }
  actualizarCampana();
}

async function actualizarCampana() {
  const c = document.getElementById('campana');
  if (!estado.usuario || estado.usuario.rol !== 'ADMINISTRADOR') { c.hidden = true; return; }
  try {
    const alertas = await api('/alertas?pendientes=true');
    c.hidden = false;
    document.getElementById('campana-n').textContent = alertas.length || '';
    if (estado.alertas !== alertas.length) { estado.alertas = alertas.length; if (estado.ruta) pintarMenu(estado.ruta); }
  } catch { /* sin alertas */ }
}

function mostrarApp() {
  document.getElementById('pantalla-login').hidden = true;
  document.getElementById('pantalla-app').hidden = false;
  const u = estado.usuario;
  document.getElementById('usuario-actual').textContent = u.nombreCompleto;
  document.getElementById('rol-actual').dataset.t = u.rol === 'ADMINISTRADOR' ? 'administrador' : 'tendero';
  document.getElementById('avatar').textContent = u.nombreCompleto.split(/\s+/).filter(Boolean).slice(0, 2).map(p => p[0]).join('').toUpperCase();

  aplicarTextos();
  navegar();
}

function salirAlLogin(mensaje = '') {
  estado.usuario = null;
  if (estado.limpieza) { estado.limpieza(); estado.limpieza = null; }
  if (modalAbierto()) cerrarModal();
  mostrarLogin(mensaje);
}

iniciarLogin(usuario => {
  estado.usuario = usuario;
  location.hash = '#/' + rutaInicial();
  mostrarApp();
});

document.addEventListener('click', async ev => {
  const b = ev.target.closest('[data-accion]');
  if (!b) return;
  const accion = b.dataset.accion;
  if (accion === 'idioma') { alternarIdioma(); if (estado.usuario) navegar(); }
  if (accion === 'menu') abrirMenu(!document.getElementById('lateral').classList.contains('abierto'));
  if (accion === 'salir') { await post('/acceso/logout').catch(() => {}); location.hash = ''; salirAlLogin(); }
  if (accion === 'clave') cambiarClave();
});

function cambiarClave() {
  const m = abrirModal(`<h3>${t('cambiarClave')}</h3>
    <form class="rejilla">
      <label>Contraseña actual<input type="password" name="actual" required autocomplete="current-password"></label>
      <label>Nueva contraseña (mínimo 8 caracteres)<input type="password" name="nueva" minlength="8" required autocomplete="new-password"></label>
      <div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button>
      <button class="btn primario">${t('guardar')}</button></div></form>`);
  m.querySelector('form').onsubmit = async ev => {
    ev.preventDefault();
    try { await post('/acceso/cambiar-clave', leerFormulario(ev.target)); cerrarModal(); aviso(t('guardado'), 'ok'); }
    catch (e) { mostrarError(e); }
  };
}

document.getElementById('modal-fondo').addEventListener('mousedown', ev => { if (ev.target.id === 'modal-fondo') cerrarModal(); });
document.addEventListener('keydown', ev => { if (ev.key === 'Escape' && modalAbierto()) { ev.preventDefault(); cerrarModal(); } });

// AS-02: el servidor cierra la sesion tras 30 minutos sin actividad
cuandoExpire(() => salirAlLogin(t('sesionExpirada')));
window.addEventListener('hashchange', navegar);
setInterval(actualizarCampana, 120000);

pintarIconos();
observarTraduccion();

(async function iniciar() {
  try {
    estado.usuario = await api('/acceso/sesion', { silencio401: true });
    mostrarApp();
  } catch {
    salirAlLogin();
  }
})();
