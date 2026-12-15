export default function Etq({ e }) {
  return <span className={'etq ' + (e === 'En revisión' ? 'Revisión' : e)}>{e}</span>;
}
