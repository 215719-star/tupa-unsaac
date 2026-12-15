import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import NuevoTramite from '../paginas/NuevoTramite.jsx';
import { Proveedores } from '../auth.jsx';
import * as cliente from '../api.js';

const usuario = { id: 1, codigo: '215719', nombres: 'Brayan Isau Choque Mamani', correo: '215719@unsaac.edu.pe', telefono: '', rol: 'USUARIO' };
const datos = {
  '/facultades': [{ id: 1, nombre: 'Facultad de Ingeniería', carreras: [{ id: 1, nombre: 'Ingeniería Informática' }] }],
  '/categorias': [{ id: 1, nombre: 'Registro Académico' }, { id: 2, nombre: 'Exonerados' }],
  '/procedimientos': [
    { id: 1, categoriaId: 1, nombre: 'Certificado de notas', oficina: 'Registro', costo: 20, plazoDias: 4, requisitos: [{ id: 11, descripcion: 'Solicitud' }, { id: 12, descripcion: 'Voucher de pago' }] },
    { id: 2, categoriaId: 2, nombre: 'Constancia gratuita', oficina: 'Escuela', costo: 0, plazoDias: 2, requisitos: [{ id: 21, descripcion: 'Solicitud' }] },
  ],
};

function montar() {
  sessionStorage.setItem('tupa_usuario', JSON.stringify(usuario));
  return render(<MemoryRouter><Proveedores><NuevoTramite /></Proveedores></MemoryRouter>);
}
const pdf = (n = 'a.pdf') => new File(['x'], n, { type: 'application/pdf' });

async function hastaArchivos(user, nombre = /Certificado de notas/) {
  await user.type(await screen.findByLabelText(/Teléfono móvil/), '984123456');
  await user.click(screen.getByLabelText(/Autorizo/));
  await user.click(screen.getByText('Siguiente'));
  if (nombre !== null) {
    await user.selectOptions(screen.getByLabelText(/Categoría/), nombre.test('Constancia gratuita') ? '2' : '1');
    await user.click(await screen.findByLabelText(nombre));
  }
  await user.click(screen.getByText('Siguiente'));
}

describe('Nuevo trámite', () => {
  beforeEach(() => {
    vi.spyOn(cliente, 'api').mockImplementation(async (ruta) => datos[ruta]);
  });
  afterEach(() => { cleanup(); sessionStorage.clear(); vi.restoreAllMocks(); });

  it('muestra primero los trámites exonerados de pago, como dice el manual', async () => {
    const user = userEvent.setup();
    montar();
    await user.type(await screen.findByLabelText(/Teléfono móvil/), '984123456');
    await user.click(screen.getByLabelText(/Autorizo/));
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByLabelText(/Categoría/)).toHaveValue('2');
  });

  it('el paso 1 exige aceptar las notificaciones', async () => {
    const user = userEvent.setup();
    montar();
    await user.type(await screen.findByLabelText(/Teléfono móvil/), '984123456');
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByRole('alert')).toHaveTextContent('Debes autorizar las notificaciones');
  });

  it('el paso 1 valida el teléfono de 9 dígitos', async () => {
    const user = userEvent.setup();
    montar();
    await user.type(await screen.findByLabelText(/Teléfono móvil/), '123');
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByRole('alert')).toHaveTextContent('9 dígitos');
  });

  it('el paso 2 exige elegir un trámite', async () => {
    const user = userEvent.setup();
    montar();
    await user.type(await screen.findByLabelText(/Teléfono móvil/), '984123456');
    await user.click(screen.getByLabelText(/Autorizo/));
    await user.click(screen.getByText('Siguiente'));
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByRole('alert')).toHaveTextContent('Elige el trámite');
  });

  it('el paso 3 pide cada documento requerido (RF-03)', async () => {
    const user = userEvent.setup();
    montar();
    await hastaArchivos(user);
    expect(await screen.findByText('Archivo digital')).toBeInTheDocument();
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByRole('alert')).toHaveTextContent('Falta adjuntar: Solicitud');
  });

  it('rechaza formatos no permitidos como .exe (RF-04)', async () => {
    const user = userEvent.setup();
    montar();
    await hastaArchivos(user);
    fireEvent.change(document.getElementById('arch-11'), { target: { files: [new File(['x'], 'virus.exe')] } });
    fireEvent.change(document.getElementById('arch-12'), { target: { files: [pdf('voucher.pdf')] } });
    await user.type(screen.getByLabelText(/Aclara tu petición/), 'Para practicas pre profesionales');
    await user.type(screen.getByLabelText(/Clave de pago/), '49625');
    await user.click(screen.getByLabelText(/No soy un robot/));
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByRole('alert')).toHaveTextContent('no es un formato permitido');
  });

  it('exige una aclaración de al menos 10 caracteres', async () => {
    const user = userEvent.setup();
    montar();
    await hastaArchivos(user);
    fireEvent.change(document.getElementById('arch-11'), { target: { files: [pdf('s.pdf')] } });
    fireEvent.change(document.getElementById('arch-12'), { target: { files: [pdf('v.pdf')] } });
    await user.type(screen.getByLabelText(/Aclara tu petición/), 'corto');
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByRole('alert')).toHaveTextContent('mínimo 10 caracteres');
  });

  it('pide la clave de pago si el trámite tiene costo y la valida (RF-14)', async () => {
    const user = userEvent.setup();
    montar();
    await hastaArchivos(user);
    fireEvent.change(document.getElementById('arch-11'), { target: { files: [pdf('s.pdf')] } });
    fireEvent.change(document.getElementById('arch-12'), { target: { files: [pdf('v.pdf')] } });
    await user.type(screen.getByLabelText(/Aclara tu petición/), 'Para practicas pre profesionales');
    await user.type(screen.getByLabelText(/Clave de pago/), 'abc');
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByRole('alert')).toHaveTextContent('clave de pago');
  });

  it('no pide clave de pago en trámites exonerados', async () => {
    const user = userEvent.setup();
    montar();
    await user.type(await screen.findByLabelText(/Teléfono móvil/), '984123456');
    await user.click(screen.getByLabelText(/Autorizo/));
    await user.click(screen.getByText('Siguiente'));
    await user.selectOptions(await screen.findByLabelText(/Categoría/), '2');
    await user.click(await screen.findByLabelText(/Constancia gratuita/));
    await user.click(screen.getByText('Siguiente'));
    expect(await screen.findByText('Archivo digital')).toBeInTheDocument();
    expect(screen.queryByLabelText(/Clave de pago/)).not.toBeInTheDocument();
  });

  it('exige marcar "No soy un robot"', async () => {
    const user = userEvent.setup();
    montar();
    await hastaArchivos(user);
    fireEvent.change(document.getElementById('arch-11'), { target: { files: [pdf('s.pdf')] } });
    fireEvent.change(document.getElementById('arch-12'), { target: { files: [pdf('v.pdf')] } });
    await user.type(screen.getByLabelText(/Aclara tu petición/), 'Para practicas pre profesionales');
    await user.type(screen.getByLabelText(/Clave de pago/), '49625');
    await user.click(screen.getByText('Siguiente'));
    expect(screen.getByRole('alert')).toHaveTextContent('No soy un robot');
  });

  it('permite volver a elegir el mismo archivo después de quitarlo', async () => {
    const user = userEvent.setup();
    montar();
    await hastaArchivos(user);
    const entrada = document.getElementById('arch-11');
    const archivo = pdf('s.pdf');
    await user.upload(entrada, archivo);
    expect(entrada.value).toBe('');
    await user.click(screen.getByLabelText('Quitar archivo'));
    await user.upload(entrada, archivo);
    expect(screen.getByText(/s\.pdf/)).toBeInTheDocument();
  });
});
