import {useState} from 'react';
import {moneda, solicitar} from '../caja';

export function Importe({valor,cambiar,label}) {
  const formato = valor == null ? '' : Number(valor).toLocaleString('es-CO');
  return <input aria-label={label} inputMode="numeric" autoComplete="off" value={formato}
    onChange={e=>{
      const campo=e.target, texto=campo.value;
      if(!/^[\d.]*$/.test(texto)) return;
      const digitos=texto.replace(/\D/g,'');
      if(digitos.length>14) return;
      const desdeFinal=texto.slice(campo.selectionStart).replace(/\D/g,'').length;
      cambiar(digitos ? Number(digitos) : null);
      requestAnimationFrame(()=>{if(document.activeElement!==campo)return;
        let pos=campo.value.length, restantes=desdeFinal;
        while(pos>0 && restantes>0){if(/\d/.test(campo.value[--pos]))restantes--;}
        campo.setSelectionRange(pos,pos);
      });
    }}/>;
}

export function Lineas({titulo,items,cambiar,agregar}) {
  const actualizar=(i,parche)=>cambiar(items.map((l,j)=>j===i?{...l,...parche}:l));
  return <section>{titulo && <h3>{titulo}</h3>}{items.map((l,i)=><div className="cc-line" key={i}>
    <input aria-label={'Concepto '+(i+1)} placeholder="Concepto" value={l.concepto} onChange={e=>actualizar(i,{concepto:e.target.value})}/>
    <Importe label={'Valor de '+(l.concepto || 'concepto '+(i+1))} valor={l.valor} cambiar={valor=>actualizar(i,{valor})}/>
    <button className="btn" aria-label={'Eliminar '+(l.concepto || 'concepto')} onClick={()=>cambiar(items.filter((_,j)=>i!==j))}>×</button>
  </div>)}<button className="btn" onClick={()=>cambiar([...items,{concepto:'',valor:null}])}>{agregar}</button></section>;
}

export function Documento({doc,periodo}) {
  const [detalle,D]=useState(null),[error,E]=useState('');
  return <details onToggle={e=>{if(e.currentTarget.open && detalle===null) solicitar('caja/documentos/'+doc.id).then(D).catch(e=>E(e.message));}}>
    <summary>{doc.nombre} · {doc.turno} · {moneda(doc.total)} {periodo && ' · En este cierre'}</summary>
    {error || (detalle ? detalle.length ? detalle.map((x,i)=><p key={i}>{x.producto} · {x.cantidad}</p>) : 'Sin líneas de venta vinculadas.' : 'Cargando…')}
  </details>;
}

export function Personas({personas,recargar,error}){
  const inicial={nombre:'',activo:true,pin:''};
  const [p,P]=useState(inicial);
  async function guardar(){
    try{await solicitar('responsables'+(p.id?'/'+p.id:''),p.id?'PUT':'POST',p);P(inicial);await recargar();}
    catch(e){error(e.message);}
  }
  return <details><summary>Administrar responsables</summary><label>Responsable<select value={p.id||''} onChange={e=>P(e.target.value?{...personas.find(x=>x.id===Number(e.target.value)),pin:''}:inicial)}>
    <option value="">Crear responsable</option>{personas.map(x=><option key={x.id} value={x.id}>{x.nombre}</option>)}</select></label>
    <label>Nombre<input value={p.nombre} onChange={e=>P({...p,nombre:e.target.value})}/></label>
    <label>{p.id?'Nuevo PIN (opcional)':'PIN'}<input type="password" inputMode="numeric" autoComplete="new-password" value={p.pin} onChange={e=>P({...p,pin:e.target.value})}/></label>
    <label><input type="checkbox" checked={p.activo} onChange={e=>P({...p,activo:e.target.checked})}/> Activo</label>
    <button className="btn" onClick={guardar}>Guardar responsable</button></details>;
}
