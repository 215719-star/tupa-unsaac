import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api, dinero, esExonerado, plazo } from '../api.js';
import { useAuth } from '../auth.jsx';
import Icono from '../componentes/Icono.jsx';

// RF-01 y RF-02: búsqueda de procedimientos por nombre y filtro por oficina, con requisitos, costo y plazo
export default function Consulta() {
  const { usuario } = useAuth();
  const nav = useNavigate();
  const [oficinas, setOficinas] = useState([]);
  const [oficina, setOficina] = useState('');
  const [texto, setTexto] = useState('');
  const [lista, setLista] = useState(null);
  const [error, setError] = useState('');
  const [abiertos, setAbiertos] = useState({});

  useEffect(() => { api('/oficinas').then(setOficinas).catch(() => {}); }, []);
  useEffect(() => {
    const t = setTimeout(() => {
      const q = new URLSearchParams();
      if (texto.trim()) q.set('q', texto.trim());
      if (oficina) q.set('oficinaId', oficina);
      api('/procedimientos?' + q.toString()).then((r) => { setLista(r); setError(''); }).catch((e) => setError(e.message));
    }, 250);
    return () => clearTimeout(t);
  }, [texto, oficina]);

  return (
    <section>
      <h1>Consulta de procedimientos del TUPA</h1>
      <div className="buscador"><Icono n="buscar" />
        <input type="search" value={texto} onChange={(e) => setTexto(e.target.value)} placeholder="Busca un procedimiento: constancia, matrícula, certificado…" aria-label="Buscar procedimiento" /></div>
      <div className="chips" aria-label="Filtrar por oficina">
        <button className={'chip' + (oficina === '' ? ' activo' : '')} onClick={() => setOficina('')}>Todas</button>
        {oficinas.map((o) => (
          <button key={o.id} className={'chip' + (String(o.id) === oficina ? ' activo' : '')} onClick={() => setOficina(String(o.id))}>{o.nombre}</button>
        ))}
      </div>
      {error && <p className="error" role="alert">{error}</p>}
      <p className="estado" role="status">
        {lista === null ? 'Cargando procedimientos…' : lista.length ? `Se encontraron ${lista.length} procedimientos` : 'No se encontraron procedimientos. Prueba con otra palabra.'}
      </p>
      <div className="grilla">
        {(lista || []).map((p) => (
          <article key={p.id} className="tarjeta proc">
            <h3>{p.nombre}</h3>
            <div className="oficina">{p.oficina}</div>
            <div className="datos-mini">
              <div>Costo<b>{esExonerado(p) ? 'Exonerado' : dinero(p.costo)}</b></div>
              <div>Plazo<b>{plazo(p.plazoDias)}</b></div>
            </div>
            {abiertos[p.id] && <ul className="requisitos">{p.requisitos.map((r) => <li key={r.id}>{r.descripcion}</li>)}</ul>}
            <div className="acciones">
              <button className="btn-sec peq" onClick={() => setAbiertos({ ...abiertos, [p.id]: !abiertos[p.id] })}>
                {abiertos[p.id] ? 'Ocultar requisitos' : 'Ver requisitos'}</button>
              {usuario.rol === 'USUARIO' && <button className="btn peq" onClick={() => nav('/nuevo?proc=' + p.id)}>Iniciar trámite</button>}
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
