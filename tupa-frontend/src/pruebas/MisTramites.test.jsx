import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import MisTramites from '../paginas/MisTramites.jsx';
import Perfil from '../paginas/Perfil.jsx';
import { Proveedores } from '../auth.jsx';
import * as cliente from '../api.js';

const tramite = (id, fecha) => ({ id, codigo: 'EXP-2026-000' + id, procedimiento: 'Constancia', oficina: 'Escuela', estado: 'Registrado', fecha, documentos: [], historial: [] });
const montar = (pagina) => render(<MemoryRouter><Proveedores>{pagina}</Proveedores></MemoryRouter>);

describe('Mis trámites y perfil', () => {
  afterEach(() => { cleanup(); sessionStorage.clear(); vi.restoreAllMocks(); });

  it('filtra los trámites por rango de fechas', async () => {
    vi.spyOn(cliente, 'api').mockResolvedValue([tramite(1, '05/03/2026 10:00'), tramite(2, '20/11/2026 10:00')]);
    montar(<MisTramites />);
    expect(await screen.findByText('2 trámites')).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText('Desde'), { target: { value: '2026-06-01' } });
    expect(screen.getByText('1 trámite')).toBeInTheDocument();
    expect(screen.queryByText('EXP-2026-0001')).not.toBeInTheDocument();
  });

  it('no envía el cambio de contraseña si las nuevas no coinciden', async () => {
    const usuario = { codigo: '215719', nombres: 'Ana Quispe', rol: 'USUARIO' };
    sessionStorage.setItem('tupa_usuario', JSON.stringify(usuario));
    const api = vi.spyOn(cliente, 'api').mockResolvedValue(usuario);
    const user = userEvent.setup();
    montar(<Perfil />);
    await user.type(screen.getByLabelText('Contraseña actual'), 'Actual2026');
    await user.type(screen.getByLabelText(/^Contraseña nueva/), 'NuevaClave1');
    await user.type(screen.getByLabelText('Repite la contraseña nueva'), 'NuevaClave2');
    await user.click(screen.getByText('Guardar contraseña'));
    expect(screen.getByRole('alert')).toHaveTextContent('no coinciden');
    expect(api).not.toHaveBeenCalledWith('/auth/clave', expect.anything());
  });
});
