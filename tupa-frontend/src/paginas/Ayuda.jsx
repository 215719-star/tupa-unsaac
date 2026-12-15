import { Link } from 'react-router-dom';

const PASOS = [['Revisa los requisitos', 'En "Consultar TUPA" verás requisitos, costo y plazo de cada trámite.'],
  ['Paga, si tiene costo', 'Guarda tu voucher: te pediremos la clave de pago. Los trámites exonerados no la necesitan.'],
  ['Registra tu trámite', 'En "Nuevo trámite" completa los 4 pasos y adjunta los documentos.'],
  ['Haz seguimiento', 'En "Seguimiento" mira en qué oficina está. La campanita te avisa de cada cambio.']];
const PREGUNTAS = [
  ['¿Qué formatos puedo adjuntar?', 'PDF, DOC, DOCX, XLS, XLSX, ZIP o RAR, con un máximo de 50 MB en total por trámite.'],
  ['Mi trámite está "Observado", ¿qué hago?', 'Abre el trámite, pulsa "Corregir ahora", lee el motivo y usa "Subir de nuevo" en el documento observado.'],
  ['¿A qué hora se atiende?', 'Puedes registrar a cualquier hora. Los documentos se derivan de lunes a viernes, de 07:15 a 18:00.'],
  ['¿Me llegará un correo?', 'No. Los avisos aparecen dentro del sistema, en la campanita de notificaciones.'],
  ['¿Cómo cambio mi contraseña?', 'Pulsa tu nombre, arriba a la derecha, y elige "Mi perfil y contraseña".'],
  ['Mis datos no son correctos', 'Comunícate con la Mesa de Partes para corregirlos.']];

export default function Ayuda() {
  return (
    <section>
      <h1>Centro de ayuda</h1>
      <p className="sub">Cómo hacer tu trámite y respuestas a las dudas más comunes.</p>
      <ol className="guia">{PASOS.map(([t, d], i) => <li key={t} className="tarjeta"><span className="num">{i + 1}</span><b>{t}</b><p>{d}</p></li>)}</ol>
      <div className="dos-col">
        <div className="tarjeta">
          <h2>Preguntas frecuentes</h2>
          {PREGUNTAS.map(([p, r]) => <details className="pregunta" key={p}><summary>{p}</summary><p>{r}</p></details>)}
        </div>
        <div className="tarjeta aviso-horario">
          <h2>¿Necesitas más ayuda?</h2>
          <p>Escribe a la Unidad de Trámite Documentario:</p>
          <p><a href="mailto:consultas.tramites@unsaac.edu.pe">consultas.tramites@unsaac.edu.pe</a></p>
          <p className="peq-txt">Indica tu código y el número de expediente.</p>
          <Link to="/nuevo" className="btn">Registrar trámite</Link>
        </div>
      </div>
    </section>
  );
}
