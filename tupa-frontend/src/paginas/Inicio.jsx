import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Etq from '../componentes/Etq.jsx';
import Icono from '../componentes/Icono.jsx';

const ACCESOS = [['/consulta', 'buscar', 'Consultar el TUPA', 'Requisitos, costos y plazos'], ['/nuevo', 'nuevo', 'Iniciar un trámite', 'Regístralo en 4 pasos'], ['/seguimiento', 'ruta', 'Ver mi trámite', 'Estado y recorrido']];

export default function Inicio() {
  const { usuario } = useAuth();
  const [tramites, setTramites] = useState(null);
  useEffect(() => { api('/tramites/mis').then(setTramites).catch(() => setTramites([])); }, []);
  const recientes = (tramites || []).slice(0, 4);
  return (
    <section>
      <div className="saludo">
        <h1>Hola, {usuario.nombres.split(' ')[0]}</h1>
        <p>¿Qué quieres hacer hoy?</p>
      </div>
      <div className="accesos">
        {ACCESOS.map(([ruta, icono, titulo, sub]) => (
          <Link key={ruta} to={ruta} className="acceso"><div className="ico"><Icono n={icono} s={24} /></div><b>{titulo}</b><span>{sub}</span></Link>
        ))}
      </div>
      <div className="dos-col">
        <div className="tarjeta">
          <h2>Mis trámites recientes</h2>
          {tramites === null && <p className="vacio">Cargando…</p>}
          {tramites && recientes.length === 0 && <p className="vacio">Aún no tienes trámites. Inicia uno desde "Iniciar un trámite".</p>}
          {recientes.map((t) => (
            <Link key={t.id} to={'/seguimiento?cod=' + t.codigo} className="fila-lista" style={{ color: 'inherit', textDecoration: 'none' }}>
              <div className="t"><b>{t.codigo}</b><small>{t.procedimiento}</small></div><Etq e={t.estado} />
            </Link>
          ))}
        </div>
        <div className="tarjeta aviso-horario">
          <h2>Horario de atención</h2>
          <p>Puedes registrar trámites todos los días, las 24 horas.</p>
          <p>Los documentos presentados se derivan en horario laborable, de lunes a viernes, de 07:15 a 18:00. Fuera de ese horario se registran el siguiente día hábil.</p>
          <p className="peq-txt">Consultas: consultas.tramites@unsaac.edu.pe</p>
        </div>
      </div>
    </section>
  );
}
