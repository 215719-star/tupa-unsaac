import DetalleTramite from './DetalleTramite.jsx';
import Etq from './Etq.jsx';

const donde = (t) => (t.estado === 'Observado' ? 'Contigo: falta corregir' : t.oficina);
const ultimo = (t) => (t.historial.length ? t.historial[t.historial.length - 1].fecha : t.fecha).slice(0, 10);

// Lista de expedientes del usuario con su ventana de seguimiento (la usan Mis trámites y Seguimiento)
export default function TablaTramites({ tramites, abierto, setAbierto, alCambiar, onCerrar }) {
  return (
    <>
      {tramites.length > 0 && (
        <div className="tabla-caja">
          <table className="tabla">
            <thead><tr><th>Expediente</th><th>Trámite</th><th>Dónde está</th><th>Situación</th><th></th></tr></thead>
            <tbody>
              {tramites.map((t) => (
                <tr key={t.id}>
                  <td><b>{t.codigo}</b><div className="peq-txt">{t.fecha.slice(0, 10)}</div></td>
                  <td className="asunto"><b>{t.procedimiento}</b><div className="peq-txt">{t.aclaracion}</div></td>
                  <td>{donde(t)}<div className="peq-txt">Último movimiento: {ultimo(t)}</div></td>
                  <td><Etq e={t.estado} /></td>
                  <td>
                    <button className="btn peq" onClick={() => setAbierto({ tramite: t, vista: 'tiempo' })}>Ver seguimiento</button>{' '}
                    <button className="btn-sec peq" onClick={() => setAbierto({ tramite: t, vista: 'documentos' })}>Documentos</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {abierto && <DetalleTramite key={abierto.tramite.id} tramite={abierto.tramite} vistaInicial={abierto.vista} esDueno alCambiar={alCambiar} onCerrar={onCerrar} />}
    </>
  );
}
