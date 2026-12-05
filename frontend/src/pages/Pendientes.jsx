import { useCallback, useEffect, useMemo, useState } from 'react';
import { api } from '../api';
import { fmtCorta } from '../fechas';
import { Vacio } from '../ui';

export default function Pendientes({ notify, onCambio }) {
  const [lista, setLista] = useState([]);
  const [vendibles, setVendibles] = useState([]);
  const [eleccion, setEleccion] = useState({});
  const [ocupado, setOcupado] = useState(null);

  const cargar = useCallback(async () => {
    try {
      const [p, v] = await Promise.all([api.pendientes(), api.recetas()]);
      setLista(p);
      setVendibles(v);
    } catch (e) {
      notify(e.message, 'error');
    }
  }, [notify]);

  useEffect(() => {
    cargar();
  }, [cargar]);

  const grupos = useMemo(() => {
    const m = new Map();
    for (const p of lista) {
      const k = p.descripcion.trim().toUpperCase();
      if (!m.has(k)) m.set(k, { descripcion: p.descripcion, categoria: p.categoria, total: 0, fechas: new Set() });
      const g = m.get(k);
      g.total += p.cantidadVendida;
      g.fechas.add(p.fecha);
    }
    return [...m.values()];
  }, [lista]);

  const ejecutar = async (descripcion, accion, mensaje) => {
    setOcupado(descripcion);
    try {
      await accion();
      notify(mensaje);
      await cargar();
      onCambio();
    } catch (e) {
      notify(e.message, 'error');
    } finally {
      setOcupado(null);
    }
  };

  const asignar = (g) => {
    const elegido = vendibles.find((v) => v.nombre === eleccion[g.descripcion]);
    if (!elegido) {
      notify('Elige un producto de la lista para asignarlo.', 'error');
      return;
    }
    ejecutar(
      g.descripcion,
      () => api.asignarPendiente(g.descripcion, elegido.id),
      `«${g.descripcion}» ahora cuenta como ${elegido.nombre}. La próxima vez se reconoce solo.`
    );
  };

  return (
    <section>
      <header className="cabecera">
        <div>
          <h1>Pendientes</h1>
          <p className="sub">
            Nombres del POS que el sistema no conoce. Mientras no los asignes, esas ventas no descuentan inventario.
          </p>
        </div>
      </header>

      {grupos.length === 0 ? (
        <Vacio titulo="No hay nada pendiente">Todos los nombres de los PDFs cargados se reconocieron.</Vacio>
      ) : (
        <ul className="lista-pendientes">
          {grupos.map((g) => (
            <li key={g.descripcion}>
              <div className="pend-info">
                <h3>{g.descripcion}</h3>
                <p>
                  {g.total} {g.total === 1 ? 'unidad' : 'unidades'} en {g.categoria.toLowerCase()}, vendidas el{' '}
                  {[...g.fechas].sort().map(fmtCorta).join(', ')}.
                </p>
              </div>
              <div className="pend-acciones">
                <label>
                  Es el mismo producto que
                  <input
                    list="vendibles"
                    placeholder="Busca un producto del POS"
                    value={eleccion[g.descripcion] || ''}
                    onChange={(e) => setEleccion({ ...eleccion, [g.descripcion]: e.target.value })}
                  />
                </label>
                <div className="acciones">
                  <button type="button" className="btn primario" disabled={ocupado === g.descripcion} onClick={() => asignar(g)}>
                    Asignar
                  </button>
                  <button
                    type="button"
                    className="btn"
                    disabled={ocupado === g.descripcion}
                    title="Lo registra como producto nuevo sin receta: no descuenta inventario"
                    onClick={() =>
                      ejecutar(
                        g.descripcion,
                        () => api.crearVendibleDePendiente(g.descripcion),
                        `«${g.descripcion}» se creó como producto nuevo. Define su receta en Recetas si descuenta algo.`
                      )
                    }
                  >
                    Crear como producto nuevo
                  </button>
                  <button
                    type="button"
                    className="btn peligro"
                    disabled={ocupado === g.descripcion}
                    onClick={() => {
                      if (window.confirm(`¿Ignorar «${g.descripcion}»? Esas ventas no se tendrán en cuenta.`))
                        ejecutar(g.descripcion, () => api.ignorarPendiente(g.descripcion), 'Pendiente ignorado.');
                    }}
                  >
                    Ignorar
                  </button>
                </div>
              </div>
            </li>
          ))}
        </ul>
      )}
      <datalist id="vendibles">
        {vendibles.map((v) => (
          <option key={v.id} value={v.nombre} />
        ))}
      </datalist>
    </section>
  );
}
