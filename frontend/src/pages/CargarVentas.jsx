import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { api } from '../api';
import { fmtCorta, fmtHora, fmtLarga } from '../fechas';
import { Vacio } from '../ui';

export default function CargarVentas({ notify, onProcesado, irA, esAdmin = false }) {
  const [archivo, setArchivo] = useState(null);
  const [prev, setPrev] = useState(null);
  const [fecha, setFecha] = useState('');
  const [turno, setTurno] = useState('Turno 1');
  const [leyendo, setLeyendo] = useState(false);
  const [procesando, setProcesando] = useState(false);
  const [resultado, setResultado] = useState(null);
  const [docs, setDocs] = useState([]);
  const [arrastrando, setArrastrando] = useState(false);
  const entrada = useRef(null);

  const cargarDocs = useCallback(async () => {
    try {
      setDocs(await api.documentos());
    } catch (e) {
      notify(e.message, 'error');
    }
  }, [notify]);

  useEffect(() => {
    cargarDocs();
  }, [cargarDocs]);

  const elegir = async (f) => {
    if (!f) return;
    if (!f.name.toLowerCase().endsWith('.pdf')) {
      notify('El archivo debe ser un PDF.', 'error');
      return;
    }
    setArchivo(f);
    setPrev(null);
    setResultado(null);
    setLeyendo(true);
    try {
      const p = await api.previsualizarPdf(f);
      setPrev(p);
      setFecha(p.fechaDetectada || '');
    } catch (e) {
      notify(e.message, 'error');
      setArchivo(null);
    } finally {
      setLeyendo(false);
    }
  };

  const existente = docs.find(
    (d) => d.fecha === fecha && d.turno.trim().toLowerCase() === turno.trim().toLowerCase()
  );

  const procesar = async () => {
    try {
      if(fecha && (await api.cierresDelDia(fecha)).posterior &&
        !window.confirm('Esta fecha tiene cierres finalizados. Revisa los PDF en Cierre de caja después de la carga. ¿Continuar?')) return;
    } catch(e){notify(e.message,'error');return;}
    setProcesando(true);
    try {
      const r = await api.procesarPdf(archivo, fecha, turno);
      setResultado(r);
      setArchivo(null);
      setPrev(null);
      if (entrada.current) entrada.current.value = '';
      notify(
        r.pendientes > 0
          ? `Ventas cargadas. ${r.pendientes} ${r.pendientes === 1 ? 'línea necesita' : 'líneas necesitan'} que le asignes un producto.`
          : 'Ventas cargadas y descontadas del inventario.'
      );
      onProcesado(r.fecha);
      cargarDocs();
    } catch (e) {
      notify(e.message, 'error');
    } finally {
      setProcesando(false);
    }
  };

  const eliminar = async (d) => {
    let aviso='';
    try{if((await api.cierresDelDia(d.fecha)).posterior)aviso=' Después debes revisar el cierre de caja finalizado.';}
    catch(e){notify(e.message,'error');return;}
    if (!window.confirm(`¿Eliminar el ${d.turno} del ${fmtLarga(d.fecha)}? Se devuelven al inventario las unidades que había descontado.${aviso}`)) return;
    try {
      await api.eliminarDocumento(d.id);
      notify('Documento eliminado y inventario recalculado.');
      cargarDocs();
      onProcesado(d.fecha);
    } catch (e) {
      notify(e.message, 'error');
    }
  };

  const porCategoria = useMemo(() => {
    const m = new Map();
    for (const l of prev?.lineas || []) {
      if (!m.has(l.categoria)) m.set(l.categoria, []);
      m.get(l.categoria).push(l);
    }
    return [...m.entries()];
  }, [prev]);

  return (
    <section>
      <header className="cabecera">
        <div>
          <h1>Cargar ventas</h1>
          <p className="sub">Sube el informe de artículos vendidos del POS. Antes de guardar puedes revisar qué se entendió.</p>
        </div>
      </header>

      <div
        className={'zona' + (arrastrando ? ' sobre' : '')}
        onDragOver={(e) => {
          e.preventDefault();
          setArrastrando(true);
        }}
        onDragLeave={() => setArrastrando(false)}
        onDrop={(e) => {
          e.preventDefault();
          setArrastrando(false);
          elegir(e.dataTransfer.files[0]);
        }}
      >
        <input
          ref={entrada}
          id="pdf"
          type="file"
          accept="application/pdf,.pdf"
          onChange={(e) => elegir(e.target.files[0])}
        />
        <label htmlFor="pdf" className="btn primario">
          Elegir PDF
        </label>
        <span>{archivo ? archivo.name : 'o arrástralo hasta aquí'}</span>
      </div>

      {leyendo && <p className="resumen">Leyendo el PDF…</p>}

      {prev && (
        <div className="bloque">
          <div className="formulario fila">
            <label>
              Fecha del informe
              <input type="date" value={fecha} onChange={(e) => setFecha(e.target.value)} />
            </label>
            <label>
              Turno o caja
              <input list="turnos" value={turno} onChange={(e) => setTurno(e.target.value)} />
              <datalist id="turnos">
                <option value="Turno 1" />
                <option value="Turno 2" />
                <option value="Turno 3" />
              </datalist>
            </label>
            <button
              type="button"
              className="btn primario"
              disabled={procesando || !fecha || !turno.trim() || prev.totalLineas === 0}
              onClick={procesar}
            >
              {procesando ? 'Guardando…' : 'Guardar ventas'}
            </button>
          </div>

          {!prev.fechaDetectada && (
            <p className="nota">No pude leer la fecha en el PDF. Escríbela arriba antes de guardar.</p>
          )}
          {existente && (
            <p className="nota aviso-diferencia">
              Ya hay un PDF cargado para {fmtLarga(fecha)} en «{existente.turno}». Si guardas, se reemplaza (no se duplican las ventas).
              Si es otro turno, cámbiale el nombre arriba.
            </p>
          )}

          <p className="resumen">
            {prev.totalLineas} productos y {prev.totalUnidades} unidades en el informe.{' '}
            {prev.noReconocidas === 0
              ? 'Todos los nombres se reconocieron.'
              : `${prev.noReconocidas} no se reconocen todavía: se guardarán como pendientes para que les asignes un producto.`}
          </p>

          <div className="tabla-marco">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Nombre en el POS</th>
                  <th className="num">Cantidad</th>
                  <th>Se descuenta como</th>
                </tr>
              </thead>
              <tbody>
                {porCategoria.map(([cat, lineas]) => (
                  <FilasCategoria key={cat} cat={cat} lineas={lineas} />
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {resultado && (
        <div className="resultado-carga" role="status">
          <strong>
            {resultado.turno} del {fmtLarga(resultado.fecha)} {resultado.reemplazoAnterior ? 'reemplazado' : 'guardado'}
          </strong>
          <p>
            {resultado.unidadesVendidas} unidades en {resultado.ventasCreadas} productos descontadas del inventario.
            {resultado.pendientes > 0 && ` ${resultado.pendientes} líneas quedaron pendientes.`}
          </p>
          <div className="acciones">
            <button type="button" className="btn primario" onClick={() => irA('inventario')}>
              Ver inventario
            </button>
            {esAdmin && resultado.pendientes > 0 && (
              <button type="button" className="btn" onClick={() => irA('pendientes')}>
                Resolver pendientes
              </button>
            )}
          </div>
        </div>
      )}

      <h2 className="titulo-seccion">PDFs cargados</h2>
      {docs.length === 0 ? (
        <Vacio titulo="Todavía no has cargado ningún PDF">El historial aparece aquí.</Vacio>
      ) : (
        <div className="tabla-marco">
          <table className="tabla">
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Turno</th>
                <th>Archivo</th>
                <th className="num">Productos</th>
                <th className="num">Unidades</th>
                <th className="num">Pendientes</th>
                <th>Cargado</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {docs.map((d) => (
                <tr key={d.id}>
                  <td>{fmtCorta(d.fecha)}</td>
                  <td>{d.turno}</td>
                  <td>{d.nombreArchivo}</td>
                  <td className="num">{d.lineas}</td>
                  <td className="num">{d.unidades}</td>
                  <td className="num">{d.pendientes || ''}</td>
                  <td>{fmtHora(d.fechaCarga)}</td>
                  <td className="derecha">
                    {(
                      <button type="button" className="btn peligro chico" onClick={() => eliminar(d)}>
                        Eliminar
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

function FilasCategoria({ cat, lineas }) {
  return (
    <>
      <tr className="categoria">
        <th colSpan={3}>{cat}</th>
      </tr>
      {lineas.map((l, i) => (
        <tr key={cat + i}>
          <td>{l.descripcion}</td>
          <td className="num">{l.cantidad}</td>
          <td>
            {l.reconocida ? (
              <span className="ficha ok">{l.productoVendible}</span>
            ) : (
              <span className="ficha falta">Sin reconocer</span>
            )}
          </td>
        </tr>
      ))}
    </>
  );
}
