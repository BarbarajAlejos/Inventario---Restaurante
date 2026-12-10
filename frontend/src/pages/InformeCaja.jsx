import {moneda,resumen,ventaPdf,sumar} from '../caja';
import './InformeCaja.css';

function firmaGuardada(firma, entrega) {
  const rol=entrega?'Entrega':'Recibe';
  const metodo=firma['metodo'+rol]??firma.metodo;
  const estado=metodo==='PIN'?'Verificado con PIN':metodo==='Manual'?
    (entrega?'Se entregó sin PIN':'Se recibió sin PIN'):'Verificación por PIN no registrada';
  return <div><dt>{rol}</dt><dd>{entrega?firma.entrega:firma.recibe}</dd><p>{estado}</p>
    <small>{firma['justificacion'+rol]??firma.justificacion}</small></div>;
}

function importe(etiqueta,valor,detalle) {
  return <div className="informe-linea"><span>{etiqueta}{detalle&&<small>{detalle}</small>}</span><b>{moneda(valor)}</b></div>;
}

export default function InformeCaja({registro}) {
  const f=JSON.parse(registro.contenido),dia=JSON.parse(registro.documentosDia);
  const periodo=JSON.parse(registro.documentos),firma=JSON.parse(registro.confirmacion);
  const r=resumen(f,periodo),ids=new Set(periodo.map(d=>d.id));
  const totalDia=dia.some(d=>d.total==null && !(f.cuadreV2&&f.manual!=null&&ids.has(d.id)))||(!dia.length&&registro.ventaManualDia==null)?null:
    sumar(dia.map(d=>d.total))+Number(registro.ventaManualDia||0);
  const estado=r.diferencia==null?'Pendiente de cuadre':r.diferencia===0?'Cierre satisfactorio':r.diferencia<0?'Faltante':'Sobrante';
  const izquierda=[importe('Total de ventas del día',totalDia),
    ...dia.map(d=>importe(d.nombre,d.total,d.turno+(ids.has(d.id)?' · En este cierre':''))),
    ...(f.cuadreV2?[<div style={{color:f.manual!=null?'#b42318':undefined}}>{importe('Venta total del periodo',r.venta,f.manual!=null?'Modificada manualmente · Original: '+moneda(ventaPdf(periodo)):null)}</div>]:f.manual!=null?[importe(registro.fechaLegada?'Venta histórica':'Venta manual',f.manual,f.justificacionVenta)]:[]),
    importe('Base inicial',f.base)];
  const derecha=f.conteo.filter(v=>v!=null&&v!=='').map(v=>importe('',v));
  if(!derecha.length)derecha.push(<span>Sin importes de efectivo registrados.</span>);
  for(const [titulo,items,columna] of [['Pagos electrónicos',f.electronicos,f.cuadreV2?derecha:izquierda],['Gastos',f.gastos,izquierda],['Conceptos adicionales',f.adicionales,derecha]]) {
    items.forEach((item,i)=>columna.push(<>{i===0&&<h4>{titulo}</h4>}{importe(item.concepto,item.valor)}</>));
  }
  derecha.push(importe('Total contado',r.contado),importe('Base para mañana',f.siguiente));
  return <article className="informe-caja"><header><img src="/BA.ico" alt="BA"/><div><span>BA Gestión Empresarial</span><h1>Cierre de caja</h1></div>
    <div className="informe-fecha"><strong>{registro.fecha}</strong><span>{registro.finalizado.slice(11,19)} · Registro {registro.id}</span></div></header>
    <table className="informe-mitades"><thead><tr><th>Ventas y movimientos</th><th>Conteo de efectivo</th></tr></thead>
    <tbody>{Array.from({length:Math.max(izquierda.length,derecha.length)},(_,i)=><tr key={i}><td>{izquierda[i]}</td><td>{derecha[i]}</td></tr>)}</tbody></table>
    <dl className="informe-cuadre"><div><dt>Total esperado</dt><dd>{moneda(r.esperado)}</dd></div>
    <div><dt>Total contado</dt><dd>{moneda(r.contado)}</dd></div><div><dt>{estado}</dt><dd>{moneda(r.diferencia==null?null:Math.abs(r.diferencia))}</dd></div></dl>
    {f.observacion&&<section><h3>Observaciones</h3><p>{f.observacion}</p></section>}
    <section><h3>Responsables</h3><dl className="informe-par">{firmaGuardada(firma,true)}{firmaGuardada(firma,false)}</dl></section>
  </article>;
}
