// Peticiones asincronas JSON al servidor (IC-02). Toda la comunicacion viaja por HTTPS (IC-01).
export class ErrorApi extends Error {
  constructor(estado, cuerpo) {
    super((cuerpo && cuerpo.mensaje) || 'Error de comunicación con el servidor');
    this.estado = estado;
    this.codigo = cuerpo && cuerpo.codigo;
    this.datos = cuerpo && cuerpo.datos;
  }
}

let alExpirar = () => {};
export function cuandoExpire(fn) { alExpirar = fn; }

export async function api(ruta, { metodo = 'GET', cuerpo, silencio401 = false } = {}) {
  const opciones = { method: metodo, headers: { 'Accept': 'application/json' }, credentials: 'same-origin' };
  if (cuerpo !== undefined) {
    opciones.headers['Content-Type'] = 'application/json';
    opciones.body = JSON.stringify(cuerpo);
  }
  let res;
  try {
    res = await fetch('/api' + ruta, opciones);
  } catch (e) {
    throw new ErrorApi(0, { mensaje: 'No hay conexión con el servidor. Revise la red e intente de nuevo.' });
  }
  const texto = await res.text();
  const datos = texto ? JSON.parse(texto) : null;
  if (!res.ok) {
    if (res.status === 401 && !silencio401) alExpirar();
    throw new ErrorApi(res.status, datos);
  }
  return datos;
}

export const get = (ruta) => api(ruta);
export const post = (ruta, cuerpo = {}) => api(ruta, { metodo: 'POST', cuerpo });
export const put = (ruta, cuerpo = {}) => api(ruta, { metodo: 'PUT', cuerpo });
