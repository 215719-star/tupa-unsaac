// Cliente de la API REST: agrega el token JWT y convierte los errores en mensajes para el usuario.
const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080';
let token = sessionStorage.getItem('tupa_token') || null;

export class ErrorApi extends Error {
  constructor(mensaje, estado, errores) {
    super(mensaje);
    this.estado = estado;
    this.errores = errores || [];
  }
}

export function guardarToken(t) {
  token = t;
  if (t) sessionStorage.setItem('tupa_token', t);
  else sessionStorage.removeItem('tupa_token');
}

export async function api(ruta, { metodo = 'GET', cuerpo, formData, crudo = false } = {}) {
  const cabeceras = {};
  if (token) cabeceras.Authorization = 'Bearer ' + token;
  let body;
  if (formData) body = formData;
  else if (cuerpo !== undefined) {
    cabeceras['Content-Type'] = 'application/json';
    body = JSON.stringify(cuerpo);
  }
  let res;
  try {
    res = await fetch(BASE + '/api' + ruta, { method: metodo, headers: cabeceras, body });
  } catch {
    throw new ErrorApi('No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.', 0);
  }
  if (res.status === 401 && token && ruta !== '/auth/login') {
    window.dispatchEvent(new Event('tupa-sesion-vencida'));
    throw new ErrorApi('Tu sesión venció. Inicia sesión de nuevo.', 401);
  }
  if (crudo && res.ok) return res;
  const texto = await res.text();
  let datos = null;
  try { datos = texto ? JSON.parse(texto) : null; } catch { datos = null; }
  if (!res.ok) {
    const lista = datos && Array.isArray(datos.errores) ? datos.errores : [];
    const mensaje = lista.length ? lista.join('\n') : (datos && datos.error) ||
      (res.status === 403 ? 'No tienes permiso para esta acción.' : 'Ocurrió un error inesperado.');
    throw new ErrorApi(mensaje, res.status, lista);
  }
  return datos;
}

export const dinero = (n) => 'S/ ' + Number(n).toFixed(2);
export const plazo = (d) => d + (d === 1 ? ' día hábil' : ' días hábiles');
export const esExonerado = (p) => Number(p.costo) === 0;
export const mb = (b) => (b / 1048576).toFixed(1);
// Tamaño legible de un archivo: en KB si no llega a 1 MB
export const peso = (b) => (b < 1048576 ? `${Math.max(1, Math.round(b / 1024))} KB` : `${mb(b)} MB`);
