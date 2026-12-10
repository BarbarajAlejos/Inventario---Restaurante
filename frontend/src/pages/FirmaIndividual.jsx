import {useRef,useState} from 'react';
import {solicitar} from '../caja';

export default function FirmaIndividual({rol,personas,id,firma,elegir,actualizar}) {
  const entrega=rol==='entrega';
  const titulo=entrega?'Entrega':'Recibe';
  const pin='pin'+titulo, motivo='manual'+titulo;
  const [manual,modo]=useState(false),[estado,mostrar]=useState('Pendiente de verificar');
  const intento=useRef(0);
  function reiniciar() {
    intento.current++;
    mostrar('Pendiente de verificar');
  }
  async function verificar() {
    const actual=++intento.current;
    mostrar('Verificando…');
    try {
      const r=await solicitar('caja/verificar-pin','POST',{responsable:id,pin:firma[pin]});
      if(intento.current===actual) mostrar(r.verificado?'Verificado con PIN':'No se verificó con PIN');
    } catch(e) { if(intento.current===actual) mostrar(e.message); }
  }
  return <section><h3>{titulo}</h3><label>Responsable que {rol}
    <select value={id??''} onChange={e=>{reiniciar();modo(false);actualizar({[pin]:'',[motivo]:''});elegir(Number(e.target.value)||null);}}>
      <option value="">Seleccionar responsable</option>{personas.filter(x=>x.activo).map(x=><option key={x.id} value={x.id}>{x.nombre}</option>)}</select></label>
    <label><input type="checkbox" checked={manual} onChange={e=>{reiniciar();modo(e.target.checked);actualizar({[pin]:'',[motivo]:''});}}/> {entrega?'Entregar sin PIN':'Recibir sin PIN'}</label>
    {manual ? <label>Justificación · {titulo}<input required value={firma[motivo]} onChange={e=>actualizar({[motivo]:e.target.value})}/></label> :
      <div className="cc-pin"><label>PIN · {titulo}<input type="password" inputMode="numeric" autoComplete="off" value={firma[pin]} onChange={e=>{reiniciar();actualizar({[pin]:e.target.value});}}/></label>
      <button type="button" className="btn" disabled={!id||!firma[pin]||estado==='Verificando…'} onClick={verificar}>Verificar PIN</button></div>}
    <small role="status">{manual?(entrega?'Entrega sin PIN':'Recepción sin PIN'):estado}</small></section>;
}
