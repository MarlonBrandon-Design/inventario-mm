// Vista (capa de presentacion): enrutador y paneles segun rol (IU-02, RF-02)
import { api, post, cuandoExpire } from './api.js';
import { t, aplicarTextos, alternarIdioma } from './i18n.js';
import { abrirModal, cerrarModal, modalAbierto, aviso, mostrarError, esc, leerFormulario } from './ui.js';

const RUTAS = {
  panel:      { m: './vistas/panel.js',      roles: ['ADMINISTRADOR'], grupo: 'menuOperacion' },
  pos:        { m: './vistas/pos.js',        roles: ['ADMINISTRADOR', 'TENDERO'], grupo: 'menuOperacion' },
  consulta:   { m: './vistas/consulta.js',   roles: ['TENDERO'], grupo: 'menuOperacion' },
  merma:      { m: './vistas/merma.js',      roles: ['ADMINISTRADOR', 'TENDERO'], grupo: 'menuOperacion' },
  recepcion:  { m: './vistas/recepcion.js',  roles: ['ADMINISTRADOR', 'TENDERO'], grupo: 'menuOperacion' },
  'mis-ventas': { m: './vistas/ventas.js',   roles: ['TENDERO'], grupo: 'menuOperacion' },
  catalogo:   { m: './vistas/catalogo.js',   roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  inventario: { m: './vistas/inventario.js', roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  compras:    { m: './vistas/compras.js',    roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  alertas:    { m: './vistas/alertas.js',    roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  ventas:     { m: './vistas/ventas.js',     roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  reportes:   { m: './vistas/reportes.js',   roles: ['ADMINISTRADOR'], grupo: 'menuGestion' },
  usuarios:   { m: './vistas/usuarios.js',   roles: ['ADMINISTRADOR'], grupo: 'menuAdmin' },
  bitacora:   { m: './vistas/bitacora.js',   roles: ['ADMINISTRADOR'], grupo: 'menuAdmin' },
  parametros: { m: './vistas/parametros.js', roles: ['ADMINISTRADOR'], grupo: 'menuAdmin' }
};
const ETIQUETA = { 'mis-ventas': 'misVentas' };

const estado = { usuario: null, limpieza: null };

function rutaInicial() { return estado.usuario.rol === 'ADMINISTRADOR' ? 'panel' : 'pos'; }

function pintarMenu(actual) {
  const menu = document.getElementById('menu');
  let grupo = null;
  let html = '';
  for (const [clave, r] of Object.entries(RUTAS)) {
    if (!r.roles.includes(estado.usuario.rol)) continue;
    if (r.grupo !== grupo) { grupo = r.grupo; html += `<div class="grupo">${esc(t(grupo))}</div>`; }
    html += `<a href="#/${clave}" class="${clave === actual ? 'activo' : ''}">${esc(t(ETIQUETA[clave] || clave))}</a>`;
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
  pintarMenu(clave);
  document.getElementById('menu').classList.remove('abierto');
  const cont = document.getElementById('contenido');
  cont.innerHTML = `<p class="sub">${t('cargando')}</p>`;
  try {
    const modulo = await import(ruta.m);
    const limpieza = await modulo.render(cont, { usuario: estado.usuario, esAdmin: estado.usuario.rol === 'ADMINISTRADOR' });
    if (typeof limpieza === 'function') estado.limpieza = limpieza;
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
  } catch { /* sin alertas */ }
}

function mostrarApp() {
  document.getElementById('pantalla-login').hidden = true;
  document.getElementById('pantalla-app').hidden = false;
  const u = estado.usuario;
  document.getElementById('usuario-actual').textContent = `${u.nombreCompleto} · ${u.rol === 'ADMINISTRADOR' ? 'Administrador' : 'Tendero'}`;
  aplicarTextos();
  navegar();
}

function mostrarLogin(mensaje = '') {
  estado.usuario = null;
  if (estado.limpieza) { estado.limpieza(); estado.limpieza = null; }
  if (modalAbierto()) cerrarModal();
  document.getElementById('pantalla-app').hidden = true;
  document.getElementById('pantalla-login').hidden = false;
  document.getElementById('login-error').textContent = mensaje;
  aplicarTextos();
  const campo = document.querySelector('#form-login [name=usuario]');
  setTimeout(() => campo.focus(), 30);
}

document.getElementById('form-login').addEventListener('submit', async ev => {
  ev.preventDefault();
  const datos = leerFormulario(ev.target);
  try {
    estado.usuario = await api('/acceso/login', { metodo: 'POST', cuerpo: datos, silencio401: true });
    ev.target.reset();
    location.hash = '#/' + rutaInicial();
    mostrarApp();
  } catch (e) {
    document.getElementById('login-error').textContent = e.message;
  }
});

document.addEventListener('click', async ev => {
  const b = ev.target.closest('[data-accion]');
  if (!b) return;
  const accion = b.dataset.accion;
  if (accion === 'idioma') { alternarIdioma(); if (estado.usuario) navegar(); }
  if (accion === 'menu') document.getElementById('menu').classList.toggle('abierto');
  if (accion === 'salir') { await post('/acceso/logout').catch(() => {}); location.hash = ''; mostrarLogin(); }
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
cuandoExpire(() => mostrarLogin(t('sesionExpirada')));
window.addEventListener('hashchange', navegar);
setInterval(actualizarCampana, 120000);

(async function iniciar() {
  try {
    estado.usuario = await api('/acceso/sesion', { silencio401: true });
    mostrarApp();
  } catch {
    mostrarLogin();
  }
})();
