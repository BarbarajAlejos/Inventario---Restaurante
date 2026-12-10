import {resumen,sumar} from './caja.js';
export function consolidar(registros){
  const dias=new Map();
  for(const reg of [...registros].filter(r=>r.finalizado).sort((a,b)=>a.fecha.localeCompare(b.fecha)||a.finalizado.localeCompare(b.finalizado)||a.id-b.id)){
    const f=JSON.parse(reg.contenido), docs=JSON.parse(reg.documentos||'[]');
    const r=resumen(f,docs), gastos=sumar((f.gastos||[]).map(x=>x.valor));
    const d=dias.get(reg.fecha)||{fecha:reg.fecha,ventas:0,gastos:0,diferencia:0,desconocidos:0,registros:[],docs:[],ids:new Set(),manuales:[]};
    for(const doc of docs){if(d.ids.has(doc.id))throw Error('Documento repetido en cierres de '+reg.fecha+'. Revisa los registros.');d.ids.add(doc.id);d.docs.push(doc);}
    if(r.venta==null)d.desconocidos++;else d.ventas+=Number(r.venta);
    d.gastos+=gastos;d.diferencia+=Number(r.diferencia||0);
    if(f.manual!=null)d.manuales.push({id:reg.id,valor:r.venta,original:docs.length&&docs.every(x=>x.total!=null)?sumar(docs.map(x=>x.total)):null});
    d.registros.push(reg);dias.set(reg.fecha,d);
  }
  let acumulado=0,incompleto=false;
  return [...dias.values()].map(d=>{d.neto=d.desconocidos?null:d.ventas-d.gastos;incompleto ||= !!d.desconocidos;acumulado+=d.ventas-d.gastos;return {...d,acumulado:incompleto?null:acumulado};});
}
