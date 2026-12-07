import { useCallback, useEffect, useMemo, useState } from 'react';
import { api } from '../api';
import { Vacio } from '../ui';

export default function Recetas({ notify }) {
  const [recetas, setRecetas] = useState([]);
  const [productos, setProductos] = useState([]);
  const [alias, setAlias] = useState([]);
  const [seleccion, setSeleccion] = useState(null);
  const [borrador, setBorrador] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [filtro, setFiltro] = useState('todos');
  const [nombreNuevo, setNombreNuevo] = useState('');
  const [aliasNuevo, setAliasNuevo] = useState({ alias: '', vendible: '' });
  const [guardando, setGuardando] = useState(false);

  const cargar = useCallback(async () => {
    try {
      const [r, p, a] = await Promise.all([api.recetas(), api.productos(), api.alias()]);
      setRecetas(r);
      setProductos(p);
      setAlias(a);
    } catch (e) {
      notify(e.message, 'error');
    }
  }, [notify]);

  useEffect(() => {
    cargar();
  }, [cargar]);

  const actual = recetas.find((r) => r.id === seleccion) || null;

  const elegir = (r) => {
    setSeleccion(r.id);
    setBorrador(r.lineas.map((l) => ({ productoId: String(l.productoId), cantidad: String(l.cantidad) })));
  };

  const visibles = useMemo(
    () =>
      recetas.filter((r) => {
        if (busqueda && !r.nombre.toLowerCase().includes(busqueda.toLowerCase())) return false;
        if (filtro === 'con') return r.lineas.length > 0;
        if (filtro === 'sin') return r.lineas.length === 0;
        return true;
      }),
    [recetas, busqueda, filtro]
  );

  const guardar = async () => {
    const lineas = borrador.filter((l) => l.productoId);
    if (lineas.some((l) => !/^\d+(\.\d{1,3})?$/.test(l.cantidad.replace(',', '.')) || Number(l.cantidad.replace(',', '.')) <= 0)) {
      notify('Cada ingrediente necesita una cantidad mayor a cero. Puedes usar decimales, por ejemplo 0.5.', 'error');
      return;
    }
    setGuardando(true);
    try {
      await api.guardarReceta(
        actual.id,
        lineas.map((l) => ({ productoId: Number(l.productoId), cantidad: Number(l.cantidad.replace(',', '.')) }))
      );
      notify(`Receta de ${actual.nombre} guardada. Se recalculó el inventario.`);
      await cargar();
    } catch (e) {
      notify(e.message, 'error');
    } finally {
      setGuardando(false);
    }
  };

  const crear = async (e) => {
    e.preventDefault();
    try {
      const r = await api.crearVendible(nombreNuevo);
      setNombreNuevo('');
      await cargar();
      elegir(r);
      notify(`${r.nombre} creado. Agrégale los ingredientes que descuenta.`);
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const eliminar = async () => {
    if (!window.confirm(`¿Eliminar «${actual.nombre}»? Solo se puede si nunca se vendió.`)) return;
    try {
      await api.eliminarVendible(actual.id);
      setSeleccion(null);
      notify('Producto eliminado.');
      cargar();
    } catch (e) {
      notify(e.message, 'error');
    }
  };

  const crearAlias = async (e) => {
    e.preventDefault();
    const destino = recetas.find((r) => r.nombre === aliasNuevo.vendible);
    if (!destino) {
      notify('Elige el producto al que apunta el nombre alterno.', 'error');
      return;
    }
    try {
      await api.crearAlias(aliasNuevo.alias, destino.id);
      setAliasNuevo({ alias: '', vendible: '' });
      notify('Nombre alterno guardado.');
      cargar();
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  return (
    <section>
      <header className="cabecera">
        <div>
          <h1>Recetas</h1>
          <p className="sub">
            Qué descuenta cada producto del POS. Las cantidades pueden ser decimales (por ejemplo, 0.5). 300 g es 1 y 600 g es 2. Si un producto no tiene
            ingredientes, vender no descuenta nada.
          </p>
        </div>
      </header>

      <div className="recetas">
        <div className="recetas-lista">
          <div className="formulario">
            <label>
              Buscar
              <input value={busqueda} onChange={(e) => setBusqueda(e.target.value)} placeholder="Bandeja, churrasco…" />
            </label>
            <div className="segmentos" role="group" aria-label="Filtrar recetas">
              {[
                ['todos', 'Todos'],
                ['con', 'Con receta'],
                ['sin', 'Sin receta'],
              ].map(([id, texto]) => (
                <button key={id} type="button" className={filtro === id ? 'activo' : ''} onClick={() => setFiltro(id)}>
                  {texto}
                </button>
              ))}
            </div>
          </div>
          <ul className="selector">
            {visibles.map((r) => (
              <li key={r.id}>
                <button type="button" className={seleccion === r.id ? 'activo' : ''} onClick={() => elegir(r)}>
                  <span>{r.nombre}</span>
                  <small>{r.lineas.length === 0 ? 'no descuenta' : r.lineas.map((l) => `${l.cantidad} ${l.productoNombre}`).join(', ')}</small>
                </button>
              </li>
            ))}
            {visibles.length === 0 && <li className="sin-resultados">Nada coincide con ese filtro.</li>}
          </ul>
          <form className="formulario" onSubmit={crear}>
            <label>
              Producto nuevo del POS
              <input value={nombreNuevo} onChange={(e) => setNombreNuevo(e.target.value)} placeholder="Nombre exacto como sale en el PDF" required />
            </label>
            <button type="submit" className="btn">
              Crear producto
            </button>
          </form>
        </div>

        <div className="recetas-editor">
          {!actual ? (
            <Vacio titulo="Elige un producto de la lista">Aquí defines qué ingredientes descuenta cuando se vende.</Vacio>
          ) : (
            <>
              <h2>{actual.nombre}</h2>
              <div className="formulario">
                {borrador.length === 0 && <p className="nota">Sin ingredientes: este producto no descuenta nada del inventario.</p>}
                {borrador.map((l, i) => (
                  <div className="linea-receta" key={i}>
                    <label>
                      Ingrediente
                      <select
                        value={l.productoId}
                        onChange={(e) => setBorrador(borrador.map((x, j) => (j === i ? { ...x, productoId: e.target.value } : x)))}
                      >
                        <option value="">Elige uno…</option>
                        {productos.map((p) => (
                          <option key={p.id} value={p.id}>
                            {p.nombre}
                          </option>
                        ))}
                      </select>
                    </label>
                    <label className="corta">
                      Cantidad
                      <input
                        inputMode="decimal"
                        value={l.cantidad}
                        onChange={(e) => setBorrador(borrador.map((x, j) => (j === i ? { ...x, cantidad: e.target.value } : x)))}
                      />
                    </label>
                    <button type="button" className="btn peligro chico" onClick={() => setBorrador(borrador.filter((_, j) => j !== i))}>
                      Quitar
                    </button>
                  </div>
                ))}
                <div className="acciones">
                  <button type="button" className="btn" onClick={() => setBorrador([...borrador, { productoId: '', cantidad: '1' }])}>
                    Agregar ingrediente
                  </button>
                  <button type="button" className="btn primario" disabled={guardando} onClick={guardar}>
                    {guardando ? 'Guardando…' : 'Guardar receta'}
                  </button>
                  <button type="button" className="btn peligro" onClick={eliminar}>
                    Eliminar producto
                  </button>
                </div>
              </div>
            </>
          )}

          <h2 className="titulo-seccion">Nombres alternos del POS</h2>
          <p className="sub">
            Cuando el POS escribe mal un nombre (por ejemplo «CHURRAASCO 300G»), el nombre alterno lo lleva al producto correcto.
          </p>
          <form className="formulario fila alta" onSubmit={crearAlias}>
            <label className="ancha">
              Como sale en el PDF
              <input value={aliasNuevo.alias} onChange={(e) => setAliasNuevo({ ...aliasNuevo, alias: e.target.value })} required />
            </label>
            <label className="ancha">
              Es el producto
              <input list="todos-vendibles" value={aliasNuevo.vendible} onChange={(e) => setAliasNuevo({ ...aliasNuevo, vendible: e.target.value })} required />
            </label>
            <button type="submit" className="btn">
              Guardar nombre alterno
            </button>
          </form>
          <datalist id="todos-vendibles">
            {recetas.map((r) => (
              <option key={r.id} value={r.nombre} />
            ))}
          </datalist>
          {alias.length > 0 && (
            <div className="tabla-marco">
              <table className="tabla">
                <thead>
                  <tr>
                    <th>Sale en el PDF como</th>
                    <th>Cuenta como</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {alias.map((a) => (
                    <tr key={a.id}>
                      <td>{a.alias}</td>
                      <td>{a.productoVendibleNombre}</td>
                      <td className="derecha">
                        <button
                          type="button"
                          className="btn peligro chico"
                          onClick={async () => {
                            try {
                              await api.eliminarAlias(a.id);
                              cargar();
                            } catch (e) {
                              notify(e.message, 'error');
                            }
                          }}
                        >
                          Quitar
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
