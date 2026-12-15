import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { api, dinero, ErrorApi, esExonerado, guardarToken, mb, plazo } from '../api.js';

const respuesta = (estado, cuerpo) => ({ ok: estado >= 200 && estado < 300, status: estado, text: async () => (cuerpo === undefined ? '' : JSON.stringify(cuerpo)), blob: async () => new Blob() });

describe('formato de datos', () => {
  it('muestra el costo en soles con dos decimales', () => expect(dinero(20)).toBe('S/ 20.00'));
  it('usa singular y plural en el plazo', () => { expect(plazo(1)).toBe('1 día hábil'); expect(plazo(4)).toBe('4 días hábiles'); });
  it('detecta trámites exonerados de pago (RF-14)', () => { expect(esExonerado({ costo: 0 })).toBe(true); expect(esExonerado({ costo: '0.00' })).toBe(true); expect(esExonerado({ costo: 12 })).toBe(false); });
  it('convierte bytes a MB', () => expect(mb(5 * 1048576)).toBe('5.0'));
});

describe('cliente de la API', () => {
  beforeEach(() => { vi.stubGlobal('fetch', vi.fn()); guardarToken(null); });
  afterEach(() => vi.unstubAllGlobals());

  it('envía el token JWT en la cabecera Authorization', async () => {
    guardarToken('abc');
    fetch.mockResolvedValue(respuesta(200, { ok: 1 }));
    await api('/tramites/mis');
    expect(fetch.mock.calls[0][1].headers.Authorization).toBe('Bearer abc');
  });
  it('no envía Authorization si no hay sesión', async () => {
    fetch.mockResolvedValue(respuesta(200, []));
    await api('/procedimientos');
    expect(fetch.mock.calls[0][1].headers.Authorization).toBeUndefined();
  });
  it('serializa el cuerpo como JSON', async () => {
    fetch.mockResolvedValue(respuesta(200, {}));
    await api('/auth/login', { metodo: 'POST', cuerpo: { codigo: '1' } });
    expect(fetch.mock.calls[0][1].body).toBe('{"codigo":"1"}');
    expect(fetch.mock.calls[0][1].headers['Content-Type']).toBe('application/json');
  });
  it('junta la lista de errores de validación (RF-04)', async () => {
    fetch.mockResolvedValue(respuesta(400, { error: 'Datos inválidos', errores: ['Formato no permitido', 'Falta la clave de pago'] }));
    await expect(api('/tramites', { metodo: 'POST', cuerpo: {} })).rejects.toMatchObject({ estado: 400, message: 'Formato no permitido\nFalta la clave de pago' });
  });
  it('traduce un 403 a un mensaje claro (RF-11)', async () => {
    fetch.mockResolvedValue(respuesta(403));
    await expect(api('/bandeja')).rejects.toThrow('No tienes permiso');
  });
  it('avisa cuando no hay conexión con el servidor', async () => {
    fetch.mockRejectedValue(new TypeError('fail'));
    await expect(api('/salud')).rejects.toBeInstanceOf(ErrorApi);
  });
  it('un 401 con sesión cierra la sesión', async () => {
    guardarToken('vencido');
    const oyente = vi.fn();
    window.addEventListener('tupa-sesion-vencida', oyente);
    fetch.mockResolvedValue(respuesta(401));
    await expect(api('/tramites/mis')).rejects.toMatchObject({ estado: 401 });
    expect(oyente).toHaveBeenCalled();
    window.removeEventListener('tupa-sesion-vencida', oyente);
  });
  it('un 401 en el login muestra el mensaje del servidor y no cierra sesión', async () => {
    guardarToken('x');
    const oyente = vi.fn();
    window.addEventListener('tupa-sesion-vencida', oyente);
    fetch.mockResolvedValue(respuesta(401, { error: 'Código o contraseña incorrectos' }));
    await expect(api('/auth/login', { metodo: 'POST', cuerpo: {} })).rejects.toThrow('Código o contraseña incorrectos');
    expect(oyente).not.toHaveBeenCalled();
    window.removeEventListener('tupa-sesion-vencida', oyente);
  });
});
