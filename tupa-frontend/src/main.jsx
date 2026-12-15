import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { HashRouter } from 'react-router-dom';
import App from './App.jsx';
import { Proveedores } from './auth.jsx';
import './estilos.css';

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <HashRouter>
      <Proveedores>
        <App />
      </Proveedores>
    </HashRouter>
  </StrictMode>,
);
