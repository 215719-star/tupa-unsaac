import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import Login from '../paginas/Login.jsx';
import { Proveedores } from '../auth.jsx';
import * as cliente from '../api.js';

const montar = () => render(<MemoryRouter><Proveedores><Login /></Proveedores></MemoryRouter>);

describe('Inicio de sesión', () => {
  beforeEach(() => { vi.spyOn(cliente, 'guardarToken'); });
  afterEach(() => { cleanup(); sessionStorage.clear(); vi.restoreAllMocks(); });

  it('muestra el mensaje del servidor si las credenciales son incorrectas', async () => {
    vi.spyOn(cliente, 'api').mockRejectedValue(new cliente.ErrorApi('Código o contraseña incorrectos', 401));
    const user = userEvent.setup();
    montar();
    await user.type(screen.getAllByRole('textbox')[0], '215719');
    await user.type(document.querySelector('input[type=password]'), 'mala');
    await user.click(screen.getAllByRole('button', { name: /ingresar/i })[0]);
    expect(await screen.findByText('Código o contraseña incorrectos')).toBeInTheDocument();
  });

  it('guarda la sesión cuando el login es correcto (RF-11)', async () => {
    const usuario = { id: 1, codigo: '215719', nombres: 'Brayan', rol: 'USUARIO' };
    vi.spyOn(cliente, 'api').mockResolvedValue({ token: 'jwt', usuario });
    const user = userEvent.setup();
    montar();
    await user.type(screen.getAllByRole('textbox')[0], '215719');
    await user.type(document.querySelector('input[type=password]'), 'Tupa2026!');
    await user.click(screen.getAllByRole('button', { name: /ingresar/i })[0]);
    await waitFor(() => expect(sessionStorage.getItem('tupa_usuario')).toContain('215719'));
    expect(cliente.api).toHaveBeenCalledWith('/auth/login', { metodo: 'POST', cuerpo: { codigo: '215719', clave: 'Tupa2026!' } });
  });
});
