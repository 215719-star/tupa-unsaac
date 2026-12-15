import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import Seguimiento from '../paginas/Seguimiento.jsx';
import { Proveedores } from '../auth.jsx';
import * as cliente from '../api.js';

const tramite = (id, procedimiento, estado, extra = {}) => ({
  id, codigo: 'EXP-2026-000' + id, procedimiento, oficina: 'Dirección de Escuela', costo: 10, solicitante: 'Ana Quispe',
  codigoSolicitante: '215000', aclaracion: 'Para prácticas', estado, fecha: '10/12/2026 09:00',
  documentos: [{ id: id * 10, nombre: 'Copia de DNI', archivo: 'dni.pdf', estado: estado === 'Observado' ? 'Observado' : 'Pendiente', observacion: null, tamanoBytes: 10 }],
  historial: [{ estado: 'Registrado', detalle: 'Trámite registrado', fecha: '10/12/2026 09:00' }], ...extra,
});
const lista = [tramite(1, 'Constancia de estudios', 'Registrado'), tramite(2, 'Licencia de estudios', 'Observado')];

describe('Seguimiento', () => {
  beforeEach(() => {
    vi.spyOn(cliente, 'api').mockImplementation(async () => lista);
    render(<MemoryRouter><Proveedores><Seguimiento /></Proveedores></MemoryRouter>);
  });
  afterEach(() => { cleanup(); vi.restoreAllMocks(); });

  it('lista los trámites propios y dice dónde está cada uno (RF-06)', async () => {
    expect(await screen.findByText('2 trámites')).toBeInTheDocument();
    expect(screen.getByText('Contigo: falta corregir')).toBeInTheDocument();
  });

  it('filtra por texto y por situación', async () => {
    const user = userEvent.setup();
    await screen.findByText('2 trámites');
    await user.type(screen.getByLabelText('Buscar en tus trámites'), 'licencia');
    expect(screen.getByText('1 trámite')).toBeInTheDocument();
    await user.selectOptions(screen.getByLabelText('Situación'), 'Aprobado');
    expect(screen.getByText('Ningún trámite coincide con esos filtros.')).toBeInTheDocument();
  });

  it('abre la ventana con sus vistas y señala dónde está el expediente', async () => {
    const user = userEvent.setup();
    await screen.findByText('2 trámites');
    await user.click(screen.getAllByText('Ver seguimiento')[0]);
    expect(screen.getByRole('dialog')).toHaveTextContent('Trámite registrado');
    await user.click(screen.getByRole('tab', { name: 'Gráfico' }));
    expect(screen.getByText('Está aquí').closest('button')).toHaveTextContent('Oficina responsable');
    await user.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
});
