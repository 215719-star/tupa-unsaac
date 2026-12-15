// Mensaje de error (varias líneas) con rol de alerta para lectores de pantalla.
export default function Mensaje({ texto, ok = false }) {
  if (!texto) return null;
  return (
    <p className={'error' + (ok ? ' ok' : '')} role="alert" style={{ whiteSpace: 'pre-line' }}>{texto}</p>
  );
}
