// UILogin: inicio de sesion (RF-01). El formulario esta en index.html (#pantalla-login).
import { api } from '../api.js';
import { aplicarTextos } from '../i18n.js';
import { leerFormulario } from '../ui.js';

/** Conecta el formulario de ingreso. alIngresar(usuario) se llama cuando las credenciales son validas. */
export function iniciarLogin(alIngresar) {
  document.getElementById('form-login').addEventListener('submit', async ev => {
    ev.preventDefault();
    try {
      const usuario = await api('/acceso/login', { metodo: 'POST', cuerpo: leerFormulario(ev.target), silencio401: true });
      ev.target.reset();
      alIngresar(usuario);
    } catch (e) {
      document.getElementById('login-error').textContent = e.message;
    }
  });
}

/** Muestra la pantalla de ingreso con un mensaje opcional (por ejemplo, sesion expirada, AS-02). */
export function mostrarLogin(mensaje = '') {
  document.getElementById('pantalla-app').hidden = true;
  document.getElementById('pantalla-login').hidden = false;
  document.getElementById('login-error').textContent = mensaje;
  aplicarTextos();
  setTimeout(() => document.querySelector('#form-login [name=usuario]').focus(), 30);
}
