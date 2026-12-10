export const moneda = valor => valor == null ? 'Sin información' : '$ ' + Number(valor).toLocaleString('es-CO');
export const sumar = valores => valores.reduce((total, valor) => total + Number(valor || 0), 0);
export const ventaPdf = docs => docs.length && docs.every(doc => doc.total != null) ? sumar(docs.map(doc => doc.total)) : null;

export function formulario(base = null) {
  return {cuadreV2:true,base, siguiente:null, manual:null, justificacionVenta:'', conteo:Array(9).fill(null),
    adicionales:[], gastos:[], electronicos:[], entrega:null, recibe:null, observacion:''};
}

export function resumen(f, docs) {
  const venta = f.cuadreV2 ? (f.manual ?? ventaPdf(docs)) : (docs.length ? ventaPdf(docs) : f.manual);
  const contado = sumar([...f.conteo,...f.adicionales.map(l => l.valor),...(f.cuadreV2 ? (f.electronicos||[]).map(l=>l.valor) : [])]);
  const esperado = venta == null || f.base == null ? null :
    Number(f.base) + Number(venta) - sumar([...f.gastos,...(f.cuadreV2 ? [] : f.electronicos)].map(l => l.valor));
  return {venta, contado, esperado, diferencia:esperado == null || (!f.conteo.some(v=>v!=null) && !f.adicionales.some(l=>l.valor!=null) && !(f.cuadreV2 && (f.electronicos||[]).some(l=>l.valor!=null))) ? null : contado-esperado};
}

export async function solicitar(path, method='GET', datos) {
  const r = await fetch('/api/'+path, {method, credentials:'include',
    headers:datos ? {'Content-Type':'application/json'} : {}, body:datos ? JSON.stringify(datos) : undefined});
  if (!r.ok) {
    const error = await r.json().catch(()=>({}));
    throw Error(error.mensaje || (r.status === 409 ? 'El registro cambió. Recarga para revisar la versión guardada.' : 'No se pudo completar la operación ('+r.status+').'));
  }
  return r.json();
}

// Una cola por fecha mantiene el orden al navegar entre módulos.
const guardados = new Map();
export function enCola(fecha, trabajo) {
  const previo = guardados.get(fecha) || Promise.resolve();
  const actual = previo.catch(()=>{}).then(trabajo);
  guardados.set(fecha,actual);
  actual.finally(()=>{if(guardados.get(fecha)===actual) guardados.delete(fecha);}).catch(()=>{});
  return actual;
}

// Ajuste neto: evita sumar dos veces los PDF cuando se modifica el total.
export function ajusteVenta(f, docs) {
  return f.manual == null ? 0 : Number(f.manual) - (f.cuadreV2 ? sumar(docs.map(d=>d.total)) : 0);
}
export function actualizarFormulario(f) {
  return {...f, cuadreV2:true, adicionales:[...(f.adicionales||[]),...(f.electronicos||[])], electronicos:[]};
}
