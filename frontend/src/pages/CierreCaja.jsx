import {useEffect,useRef,useState} from 'react';
import {createPortal} from 'react-dom';
import {toISO} from '../fechas';
import {actualizarFormulario,ajusteVenta,sumar,enCola,formulario,moneda,resumen,solicitar,ventaPdf} from '../caja';
import {Documento,Importe,Lineas,Personas} from './ControlesCaja';
import FirmaIndividual from './FirmaIndividual';
import InformeCaja from './InformeCaja';

const firmaVacia=()=>({pinEntrega:'',pinRecibe:'',manualEntrega:'',manualRecibe:'',motivo:''});
const ids=docs=>docs.map(d=>d.id);
const hora=r=>r.finalizado.slice(11,19);

export default function CierreCaja({rol,usuario,notify,registroInicial}){
  const claveFecha='ba.caja.fecha.'+usuario;
  const [fecha,fechaA]=useState(()=>{
    if(registroInicial)return registroInicial.fecha;
    try{return localStorage.getItem(claveFecha)||toISO(new Date());}catch{return toISO(new Date());}
  });
  const primera=useRef(!registroInicial);
  useEffect(()=>{if(!registroInicial)try{localStorage.setItem(claveFecha,fecha);}catch{}},[fecha,claveFecha,registroInicial]);
  const [datos,datosA]=useState(null),[f,formA]=useState(formulario);
  const [hist,histA]=useState([]),[personas,personasA]=useState([]);
  const [vista,vistaA]=useState(null),[edicion,edicionA]=useState(false),[revisiones,revisionesA]=useState([]);
  const [firma,firmaA]=useState(firmaVacia);
  const [estado,estadoA]=useState(''),[error,errorA]=useState(''),[ocupado,ocupar]=useState(false);
  const control=useRef(null), generacion=useRef(0), abrir=useRef(registroInicial?.id??null);
  const [incorporar,elegirPdf]=useState([]);
  const [editarVenta,setEditarVenta]=useState(false);
  const ruta='caja/dia/'+fecha;
  async function cargar(){
    const turno=++generacion.current;
    datosA(null);errorA('');vistaA(null);edicionA(false);firmaA(firmaVacia());revisionesA([]);
    try{
      const [dia,h,p]=await Promise.all([enCola(fecha,()=>solicitar(ruta)),solicitar('caja'),solicitar('responsables')]);
      if(turno!==generacion.current)return;
      const previo=dia.borrador;
      if(primera.current){primera.current=false;if(!previo){const destino=dia.fechasBorrador[0]||toISO(new Date());if(destino!==fecha){fechaA(destino);return;}}}

      control.current={version:previo?.version??null,ultimo:null,fallo:null};
      setEditarVenta(false);formA(previo?actualizarFormulario(JSON.parse(previo.contenido)):formulario(dia.base));datosA(dia);histA(h);personasA(p);
      estadoA(previo?'Guardado automáticamente':'');
      if(abrir.current){const reg=h.find(x=>x.id===abrir.current);abrir.current=null;if(reg)detalle(reg);}
    }catch(e){if(turno===generacion.current)errorA(e.message);}
  }
  useEffect(()=>{cargar();return ()=>{generacion.current++;};},[fecha]);
  function cambiar(campo,valor){
    const nuevo={...f,[campo]:valor};formA(nuevo);
    if(edicion)return;
    const c=control.current,turno=generacion.current;
    c.ultimo=nuevo;estadoA('Guardando…');
    enCola(fecha,async()=>{
      if(c.ultimo!==nuevo)return;
      const r=await solicitar(ruta,'PUT',{formulario:nuevo,version:c.version});
      c.version=r.version;c.fallo=null;
      if(turno===generacion.current && c.ultimo===nuevo)estadoA('Borrador guardado');
    }).catch(e=>{c.fallo=e;if(turno===generacion.current){errorA(e.message);estadoA('Guardado pendiente');}});
  }
  const actuales=datos?.documentos||[];
  const periodo=edicion?actuales.filter(d=>ids(JSON.parse(vista.documentos)).includes(d.id)||incorporar.includes(d.id)):(datos?.periodo||[]);
  const r=resumen(f,periodo);
  const registrosDia=hist.filter(x=>x.fecha===fecha && !x.fechaLegada && (!edicion||x.id!==vista.id))
    ;
  const ajustes=registrosDia.map(x=>ajusteVenta(JSON.parse(x.contenido),JSON.parse(x.documentos)));
  const cubiertos=new Set(registrosDia.flatMap(x=>JSON.parse(x.contenido).manual!=null?ids(JSON.parse(x.documentos)):[]));
  if(f.manual!=null)ids(periodo).forEach(id=>cubiertos.add(id));
  const totalDia=actuales.some(d=>d.total==null&&!cubiertos.has(d.id))||(!actuales.length&&!registrosDia.length&&f.manual==null)?null:
    sumar(actuales.map(d=>d.total))+sumar(ajustes)+ajusteVenta(f,periodo);
  function detalle(reg){
    elegirPdf([]);vistaA(reg);edicionA(false);revisionesA([]);errorA('');firmaA(firmaVacia());
    solicitar('caja/'+reg.id+'/revisiones').then(revisionesA).catch(e=>errorA(e.message));
  }
  async function finalizar(){
    ocupar(true);errorA('');
    try{
      const reg=await enCola(fecha,async()=>{
        const c=control.current;
        if(!edicion && c.fallo){const b=await solicitar(ruta,'PUT',{version:c.version,formulario:f});c.version=b.version;c.fallo=null;}
        return solicitar(edicion?'caja/'+vista.id+'/revision':ruta+'/finalizar',edicion?'PUT':'POST',{
          ...firma,
          formulario:f,version:edicion?vista.version:c.version,documentos:ids(periodo)});
      });
      await cargar();detalle(reg);notify(edicion?'Revisión guardada':'Cierre finalizado');
    }catch(e){errorA(e.message);}finally{ocupar(false);}
  }
  async function descartar(){
    if(!window.confirm('¿Descartar este borrador de caja?'))return;
    ocupar(true);try{await enCola(fecha,async()=>{const v=control.current.version;if(v!=null)await solicitar(ruta+'?version='+v,'DELETE');});await cargar();}
    catch(e){errorA(e.message);}finally{ocupar(false);}
  }
  const importe=(k,t)=><label>{t}<Importe label={t} valor={f[k]} cambiar={v=>cambiar(k,v)}/></label>;
  const lista=(k,t,agregar)=><Lineas titulo={t} items={f[k]} cambiar={v=>cambiar(k,v)} agregar={agregar}/>;
  const mostrarFormulario=!vista||edicion;
  return <section className="cc"><header className="cabecera"><h1>Cierre de caja</h1>
    <input type="date" aria-label="Fecha" disabled={ocupado} value={fecha} onChange={e=>e.target.value&&fechaA(e.target.value)}/></header>
    {error&&<p role="alert" className="login-error">{error} <button className="btn" onClick={cargar}>Recargar</button></p>}
    {datos&&<>{datos.fechasBorrador.filter(d=>d!==fecha).map(d=><button key={d} className="btn" onClick={()=>fechaA(d)}>Recuperar borrador del {d}</button>)}{vista&&!edicion&&<><InformeCaja registro={vista}/>{createPortal(<div className="impresion-ba"><InformeCaja registro={vista}/></div>,document.body)}
      {JSON.stringify(JSON.parse(vista.documentosDia).map(d=>[d.id,d.total]))!==JSON.stringify(actuales.map(d=>[d.id,d.total]))&&vista.fecha===fecha&&<p role="alert">Los PDF de esta fecha cambiaron. Revisa el cierre y confirma cualquier modificación.</p>}
      <div className="acciones"><button className="btn" onClick={cargar}>Volver al formulario</button>
      <button className="btn" onClick={()=>{formA(actualizarFormulario(JSON.parse(vista.contenido)));setEditarVenta(false);edicionA(true);}}>Revisar cierre</button>
      <button className="btn primario" onClick={async()=>{await document.fonts.ready;window.print();}}>Guardar PDF</button></div>
      {revisiones.map(x=><details key={x.id}><summary>{x.momento.replace('T',' ').slice(0,19)} · {x.usuario} · {x.motivo}</summary>
      <InformeCaja registro={JSON.parse(x.anterior)}/></details>)}</>}
    {mostrarFormulario&&<fieldset className="cc-form" disabled={ocupado}>
      <div className="cc-cols cc-operacion"><div><h2>VENTA Y MOVIMIENTOS</h2>
      {actuales.map((d,i)=><div key={d.id}><strong>Venta {i+1}</strong><Documento doc={d} periodo={ids(periodo).includes(d.id)}/></div>)}
      {edicion && datos.periodo.map(d=><label key={d.id}><input type="checkbox" checked={incorporar.includes(d.id)} onChange={e=>elegirPdf(e.target.checked?[...incorporar,d.id]:incorporar.filter(id=>id!==d.id))}/> Incluir {d.nombre} en esta revisión</label>)}
      <div className="cc-subtotal">Venta total <strong style={{color:f.manual!=null&&f.manual!==ventaPdf(periodo)?'#b42318':undefined}}>{moneda(r.venta)}</strong> <button type="button" className="btn" aria-label="Editar venta total" title="Editar venta total" onClick={()=>setEditarVenta(!editarVenta)}>✎</button></div>
      {editarVenta&&<><label>Venta total manual<Importe label="Venta total manual" valor={f.manual??ventaPdf(periodo)} cambiar={v=>cambiar('manual',v)}/></label><button className="btn" onClick={()=>setEditarVenta(false)}>Aceptar</button></>}
      {f.manual!=null&&f.manual!==ventaPdf(periodo)&&<><small style={{color:'#b42318'}}>Modificada manualmente · Original: {moneda(ventaPdf(periodo))}</small> <button className="btn" onClick={()=>{cambiar('manual',null);setEditarVenta(false);}}>Restaurar</button></>}
      {r.venta==null&&<p>Sin total disponible. Usa el lápiz para registrar la venta manualmente.</p>}
      {importe('base',datos.posterior?'Saldo inicial del periodo':'Base inicial')}
      <p className="cc-subtotal">Venta + base <strong>{moneda(r.venta==null||f.base==null?null:Number(r.venta)+Number(f.base))}</strong></p>{lista('gastos','Gastos','+ Agregar gasto')}</div>
      <div><h2>CONTEO EN CAJA</h2>{f.conteo.map((v,i)=><div className="cc-cash" key={i}><span>$</span><Importe label={'Importe de efectivo '+(i+1)} valor={v} cambiar={n=>cambiar('conteo',f.conteo.map((x,j)=>i===j?n:x))}/></div>)}
      {lista('adicionales',f.adicionales.length?'Conceptos adicionales':'','+ Agregar concepto')}
      <p className="cc-subtotal">TOTAL CONTADO <strong>{moneda(r.contado)}</strong></p>
      {importe('siguiente','Base para mañana')}</div></div>
      <div className="cc-tot"><div>TOTAL ESPERADO<strong>{moneda(r.esperado)}</strong></div><div>TOTAL CONTADO<strong>{moneda(r.contado)}</strong></div>
      <div>{r.diferencia==null?'PENDIENTE DE CUADRE':r.diferencia<0?'Faltante':r.diferencia>0?'Sobrante':'Cierre satisfactorio'}<strong>{moneda(r.diferencia==null?null:Math.abs(r.diferencia))}</strong></div></div>
      <label>Observaciones (opcional)<input value={f.observacion} onChange={e=>cambiar('observacion',e.target.value)}/></label>
      <div className="cc-cols cc-responsables">{['entrega','recibe'].map(rolFirma=>
        <FirmaIndividual key={rolFirma} rol={rolFirma} personas={personas} id={f[rolFirma]} firma={firma}
          elegir={id=>cambiar(rolFirma,id)} actualizar={parche=>firmaA(anterior=>({...anterior,...parche}))}/>)}</div>
      {edicion&&<label>Motivo de revisión<input value={firma.motivo} onChange={e=>firmaA({...firma,motivo:e.target.value})}/></label>}
      <div className="acciones"><button className="btn primario" onClick={finalizar}>{edicion?'Confirmar revisión':'Finalizar cierre'}</button>
      <button className="btn" onClick={edicion?cargar:descartar}>{edicion?'Cancelar revisión':'Descartar borrador'}</button>
      {!edicion&&<small role="status">{estado}</small>}</div></fieldset>}
    {rol==='ADMIN'&&<Personas personas={personas} recargar={()=>solicitar('responsables').then(personasA)} error={errorA}/>}

    </>}</section>;
}
