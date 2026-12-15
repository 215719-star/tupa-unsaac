import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { peso } from '../api.js';

// Muestra un documento adjunto: los PDF se ven dentro de la página; los demás formatos se descargan.
export default function Visor({ doc, tramite, onCerrar }) {
  const [url, setUrl] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let creada = null;
    let activo = true;
    api('/documentos/' + doc.id + '/archivo', { crudo: true })
      .then((r) => r.blob())
      .then((b) => { if (activo) { creada = URL.createObjectURL(b); setUrl(creada); } })
      .catch((e) => { if (activo) setError(e.message); });
    return () => { activo = false; if (creada) URL.revokeObjectURL(creada); };
  }, [doc.id]);

  useEffect(() => {
    const tecla = (e) => { if (e.key === 'Escape') onCerrar(); };
    document.addEventListener('keydown', tecla);
    return () => document.removeEventListener('keydown', tecla);
  }, [onCerrar]);

  const esPdf = doc.archivo.toLowerCase().endsWith('.pdf');
  return (
    <div className="visor" role="dialog" aria-modal="true" aria-labelledby="visor-titulo" onClick={(e) => { if (e.target === e.currentTarget) onCerrar(); }}>
      <div className="visor-caja">
        <div className="visor-cab">
          <h2 id="visor-titulo">{doc.nombre}</h2>
          <button className="icono-cerrar" aria-label="Cerrar visor" onClick={onCerrar}>×</button>
        </div>
        <p className="visor-meta">{tramite.codigo} · {doc.archivo} · {peso(doc.tamanoBytes)} · enviado por {tramite.solicitante}</p>
        {error && <p className="error" role="alert">{error}</p>}
        {!error && !url && <p className="ayuda">Cargando documento…</p>}
        {url && esPdf && <iframe src={url + '#navpanes=0&view=FitH'} title={doc.nombre} />}
        {url && !esPdf && (
          <p className="ayuda">Este formato no se puede mostrar en la página. <a href={url} download={doc.archivo}>Descargar {doc.archivo}</a></p>
        )}
      </div>
    </div>
  );
}
