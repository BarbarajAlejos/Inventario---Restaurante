import { Fragment, useCallback, useEffect, useMemo, useState } from 'react';
import { api } from '../api';
import { Vacio } from '../ui';

const decimalValido = (s) => s === '' || /^\d+(?:[.,]\d{0,3})?$/.test(String(s).trim());
const cantidad = (s) => Number(String(s || '0').replace(',', '.'));
const filaNueva = () => ({ nombre: '', categoria: 'Carnes y proteínas', stockActual: '0', stockMinimo: '10' });

export default function Productos({ notify, rol = 'ADMIN' }) {
  const esAdmin = rol === 'ADMIN';
  const [productos, setProductos] = useState([]);
  const [cambios, setCambios] = useState({});
  const [lote, setLote] = useState([filaNueva()]);
  const [cargando, setCargando] = useState(true);
  const [guardandoLote, setGuardandoLote] = useState(false);

  const cargar = useCallback(async () => {
    try {
      setProductos(await api.productos());
      setCambios({});
    } catch (e) {
      notify(e.message, 'error');
    } finally {
      setCargando(false);
    }
  }, [notify]);

  useEffect(() => { cargar(); }, [cargar]);

  const grupos = useMemo(() => {
    const g = new Map();
    for (const p of productos) {
      const c = p.categoria || 'Otros';
      if (!g.has(c)) g.set(c, []);
      g.get(c).push(p);
    }
    return [...g.entries()];
  }, [productos]);
  const categorias = useMemo(() => [...new Set(['Carnes y proteínas', 'Bebidas y licores', ...productos.map((p) => p.categoria).filter(Boolean)])], [productos]);
  const valor = (p, campo) => (cambios[p.id]?.[campo] ?? String(p[campo] ?? '0'));
  const editar = (p, campo, v) => setCambios((prev) => ({ ...prev, [p.id]: { ...prev[p.id], [campo]: v } }));

  const guardar = async (p) => {
    const stockActual = valor(p, 'stockActual');
    const stockMinimo = valor(p, 'stockMinimo');
    if (!decimalValido(stockActual) || (esAdmin && !decimalValido(stockMinimo))) {
      notify('Usa cantidades positivas con máximo tres decimales.', 'error'); return;
    }
    try {
      await api.actualizarProducto(p.id, esAdmin
        ? { ...p, stockActual: cantidad(stockActual), stockMinimo: cantidad(stockMinimo) }
        : { stockActual: cantidad(stockActual) });
      notify(Number(stockActual.replace(',', '.')) !== Number(p.stockActual)
        ? `${p.nombre} actualizado. Se recalculó el historial con el nuevo stock inicial.`
        : `${p.nombre} actualizado.`);
      await cargar();
    } catch (e) { notify(e.message, 'error'); }
  };

  const eliminar = async (p) => {
    if (!window.confirm(`¿Eliminar «${p.nombre}»? Solo se puede si no tiene recetas ni historial.`)) return;
    try { await api.eliminarProducto(p.id); notify(`${p.nombre} eliminado.`); cargar(); }
    catch (e) { notify(e.message, 'error'); }
  };

  const actualizarLote = (i, campo, valor) => setLote((prev) => prev.map((f, n) => n === i ? { ...f, [campo]: valor } : f));
  const guardarLote = async (e) => {
    e.preventDefault();
    const listos = lote.filter((f) => f.nombre.trim());
    if (!listos.length) { notify('Escribe al menos un nombre de producto.', 'error'); return; }
    if (listos.some((f) => !decimalValido(f.stockActual) || !decimalValido(f.stockMinimo))) {
      notify('Revisa las cantidades: se permiten hasta tres decimales.', 'error'); return;
    }
    setGuardandoLote(true);
    try {
      await api.crearProductos(listos.map((f) => ({ nombre: f.nombre.trim(), categoria: f.categoria, stockActual: cantidad(f.stockActual), stockMinimo: cantidad(f.stockMinimo) })));
      notify(`${listos.length} ${listos.length === 1 ? 'producto guardado' : 'productos guardados'} correctamente.`);
      setLote([filaNueva()]);
      await cargar();
    } catch (err) { notify(err.message, 'error'); }
    finally { setGuardandoLote(false); }
  };

  return (
    <section>
      <header className="cabecera"><div><h1>Productos</h1><p className="sub">Consulta y actualiza las cantidades de referencia de cada producto.</p></div></header>

      {esAdmin && <>
        <div className="lote-productos-cabecera"><div><h2 className="titulo-seccion">Carga múltiple</h2><p className="sub">Escribe varios productos y guárdalos todos juntos, o registra uno solo.</p></div>
          <button type="button" className="btn" onClick={() => setLote((prev) => [...prev, filaNueva()])}>＋ Añadir fila</button>
        </div>
        <form className="tabla-marco lote-productos" onSubmit={guardarLote}>
          <table className="tabla"><thead><tr><th>Producto</th><th>Grupo</th><th className="num">Stock inicial</th><th className="num">Mínimo</th><th /></tr></thead>
            <tbody>{lote.map((f, i) => <tr key={i}>
              <td><input aria-label={`Nombre del producto ${i + 1}`} value={f.nombre} onChange={(e) => actualizarLote(i, 'nombre', e.target.value)} placeholder="Nombre del producto" /></td>
              <td><input list="categorias-productos" value={f.categoria} onChange={(e) => actualizarLote(i, 'categoria', e.target.value)} /><datalist id="categorias-productos">{categorias.map((c) => <option key={c} value={c} />)}</datalist></td>
              <td><input className="celda-num" inputMode="decimal" value={f.stockActual} onChange={(e) => actualizarLote(i, 'stockActual', e.target.value)} /></td>
              <td><input className="celda-num" inputMode="decimal" value={f.stockMinimo} onChange={(e) => actualizarLote(i, 'stockMinimo', e.target.value)} /></td>
              <td><button type="button" className="btn peligro chico" disabled={lote.length === 1} onClick={() => setLote((prev) => prev.filter((_, n) => n !== i))}>Quitar</button></td>
            </tr>)}</tbody>
          </table>
          <div className="lote-acciones"><span className="nota">Puedes guardar una sola fila o completar varias antes de guardar.</span><button type="submit" className="btn primario" disabled={guardandoLote}>{guardandoLote ? 'Guardando…' : `Guardar ${lote.filter((f) => f.nombre.trim()).length || ''} producto(s)`}</button></div>
        </form>
      </>}

      <h2 className="titulo-seccion">Catálogo de productos</h2>
      {!cargando && productos.length === 0 ? <Vacio titulo="No hay productos">{esAdmin ? 'Agrega el primero arriba.' : 'Todavía no hay productos registrados.'}</Vacio> :
        <div className="tabla-marco"><table className="tabla"><thead><tr><th>Producto</th><th className="num">Stock inicial</th>{esAdmin && <th className="num">Mínimo</th>}<th /></tr></thead>
          <tbody>{grupos.map(([cat, lista]) => <Fragment key={cat}><tr className="categoria"><th colSpan={esAdmin ? 4 : 3}>{cat}</th></tr>{lista.map((p) => {
            const sucio = cambios[p.id] && (valor(p, 'stockActual') !== String(p.stockActual) || (esAdmin && valor(p, 'stockMinimo') !== String(p.stockMinimo)));
            return <tr key={p.id}><td>{p.nombre}</td><td className="num"><input className="celda-num" inputMode="decimal" aria-label={`Stock inicial de ${p.nombre}`} value={valor(p, 'stockActual')} onChange={(e) => editar(p, 'stockActual', e.target.value)} /></td>
              {esAdmin && <td className="num"><input className="celda-num" inputMode="decimal" aria-label={`Mínimo de ${p.nombre}`} value={valor(p, 'stockMinimo')} onChange={(e) => editar(p, 'stockMinimo', e.target.value)} /></td>}
              <td className="derecha"><button type="button" className="btn primario chico" disabled={!sucio} onClick={() => guardar(p)}>Guardar</button>{esAdmin && <> <button type="button" className="btn peligro chico" onClick={() => eliminar(p)}>Eliminar</button></>}</td></tr>;
          })}</Fragment>)}</tbody>
        </table></div>}
    </section>
  );
}
