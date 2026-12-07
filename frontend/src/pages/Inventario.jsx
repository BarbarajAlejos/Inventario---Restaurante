import { Fragment, useCallback, useEffect, useMemo, useState } from 'react';
import { api } from '../api';
import { DIAS, addDays, fmtCorta, fmtLarga, fromISO, mondayOf, toISO } from '../fechas';
import { Modal, Vacio } from '../ui';

const num = (s) => (s === '' || s === null || s === undefined ? 0 : Number(String(s).replace(',', '.')));
const esDecimal = (s) => s === '' || /^\d+(?:[.,]\d{0,3})?$/.test(String(s).trim());
const signado = (n, signo) => (n === 0 ? '0' : `${signo}${n}`);
const escaparHtml = (valor) => String(valor ?? '').replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;').replaceAll('\"', '&quot;').replaceAll("'", '&#39;');

export default function Inventario({ semana, setSemana, notify, irA }) {
  const [productos, setProductos] = useState([]);
  const [filas, setFilas] = useState([]);
  const [docs, setDocs] = useState([]);
  const [alertas, setAlertas] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [calculando, setCalculando] = useState(false);
  const [edicion, setEdicion] = useState(null);
  const [verTodas, setVerTodas] = useState(false);
  const [fechaElegida, setFechaElegida] = useState(semana);
  const [productoHistorial, setProductoHistorial] = useState(null);

  const dias = useMemo(
    () => Array.from({ length: 7 }, (_, i) => toISO(addDays(fromISO(semana), i))),
    [semana]
  );

  const cargar = useCallback(async () => {
    setCargando(true);
    try {
      const [p, f, d, a] = await Promise.all([
        api.productos(),
        api.inventario(dias[0], dias[6]),
        api.documentos(),
        api.alertas(dias[6]),
      ]);
      setProductos(p);
      setFilas(f);
      setDocs(d);
      setAlertas(a);
    } catch (e) {
      notify(e.message, 'error');
    } finally {
      setCargando(false);
    }
  }, [dias, notify]);

  useEffect(() => {
    cargar();
  }, [cargar]);

  const mapa = useMemo(() => {
    const m = {};
    for (const r of filas) {
      (m[r.producto.id] ??= {})[r.fecha] = r;
    }
    return m;
  }, [filas]);

  const docsPorDia = useMemo(() => {
    const m = {};
    for (const d of docs) (m[d.fecha] ??= []).push(d);
    return m;
  }, [docs]);

  const grupos = useMemo(() => {
    const g = new Map();
    for (const p of productos) {
      const c = p.categoria || 'Otros';
      if (!g.has(c)) g.set(c, []);
      g.get(c).push(p);
    }
    return [...g.entries()];
  }, [productos]);

  const unidadesVendidas = filas.reduce((s, r) => s + r.salidas, 0);
  const turnosSemana = dias.reduce((s, f) => s + (docsPorDia[f]?.length || 0), 0);

  const calcular = async () => {
    const hoy = toISO(new Date());
    const hasta = dias[6] > hoy ? (hoy >= dias[0] ? hoy : dias[0]) : dias[6];
    setCalculando(true);
    try {
      await api.recalcular(dias[0], hasta);
      await cargar();
      notify('Semana calculada. El "viene" de cada día sale del total del día anterior.');
    } catch (e) {
      notify(e.message, 'error');
    } finally {
      setCalculando(false);
    }
  };

  const moverSemana = (n) => {
    const nueva = toISO(addDays(fromISO(semana), n * 7));
    setFechaElegida(nueva);
    setSemana(nueva);
  };

  // Permite elegir cualquier día del calendario y abre la semana lunes-domingo
  // a la que pertenece, sin cambiar ni mover los registros históricos.
  const seleccionarFecha = (valor) => {
    if (!valor) return;
    setFechaElegida(valor);
    setSemana(toISO(mondayOf(fromISO(valor))));
  };

  const irAEstaSemana = () => {
    const hoy = toISO(new Date());
    setFechaElegida(hoy);
    setSemana(toISO(mondayOf(new Date())));
  };

  // Exporta la semana completa en dos páginas: bebidas y almuerzos.
  const guardarPdf = () => {
    if (!filas.length) {
      notify('Primero calcula la semana para generar la hoja de inventario.', 'error');
      return;
    }
    const ventana = window.open('', '_blank');
    if (!ventana) {
      notify('El navegador bloqueó la ventana del PDF. Permite las ventanas emergentes e inténtalo de nuevo.', 'error');
      return;
    }

    const fechaGeneracion = new Intl.DateTimeFormat('es-CO', {
      dateStyle: 'long', timeStyle: 'short',
    }).format(new Date());

    const gruposPdf = [
      { titulo: 'BEBIDAS Y LICORES', productos: grupos.filter(([categoria]) => /bebida|licor|vaso/i.test(categoria)) },
      { titulo: 'ALMUERZOS', productos: grupos.filter(([categoria]) => !/bebida|licor|vaso/i.test(categoria)) },
    ];

    const bloques = gruposPdf.flatMap(({titulo, productos}) => {
      const paginas = []; let actual = [], usados = 0;
      for (const [categoria, lista] of productos) {
        let resto = lista.slice();
        while (resto.length) {
          if (usados >= 25) { paginas.push(actual); actual = []; usados = 0; }
          const parte = resto.splice(0, 26 - usados - 1);
          actual.push([categoria, parte]); usados += parte.length + 1;
        }
      }
      if (actual.length || !paginas.length) paginas.push(actual);
      return paginas.map((productos, i) => ({titulo: titulo + (i ? ` · continuación ${i+1}` : ""), productos}));
    });
    const paginas = bloques.map(({ titulo, productos: gruposPagina }, indicePagina) => {
      const productosHtml = gruposPagina.map(([categoria, lista]) => {
        const filasProductos = lista.map((producto) => {
          const filaInicial = mapa[producto.id]?.[dias[0]];
          const viene = filaInicial ? filaInicial.stockInicial : '0';
          const celdasDias = dias.map((fecha) => {
            const fila = mapa[producto.id]?.[fecha];
            const entra = fila ? fila.entradas : 0;
            const sale = fila ? num(fila.salidas) + num(fila.salidasManuales) : 0;
            const total = fila ? fila.stockFinal : 0;
            const ajuste = fila && num(fila.ajuste) !== 0
              ? `<small class="ajuste">${fila.ajuste > 0 ? '+' : ''}${escaparHtml(fila.ajuste)}</small>`
              : '';
            const claseTotal = fila && num(fila.ajuste) !== 0 ? ' total modificado' : ' total';
            return `<td class="num">${escaparHtml(entra)}</td><td class="num">${escaparHtml(sale)}</td><td class="num${claseTotal}">${escaparHtml(total)}${ajuste}</td>`;
          }).join('');
          const vieneClase = filaInicial?.vieneEditado ? ' viene editado' : ' viene';
          const titleViene = filaInicial?.vieneEditado
            ? ` title="Viene modificado. ${escaparHtml(filaInicial.comentarioViene || 'Sin comentario registrado')}"`
            : '';
          return `<tr><th class="producto">${escaparHtml(producto.nombre)}</th><td class="num${vieneClase}"${titleViene}>${escaparHtml(viene)}</td>${celdasDias}</tr>`;
        }).join('');
        return `<tr class="categoria"><th colspan="23">${escaparHtml(categoria)}</th></tr>${filasProductos}`;
      }).join('');

      const cabeceraDias = dias.map((fecha, indice) =>
        `<th colspan="3" class="dia">${DIAS[indice]}<small>${fmtCorta(fecha)}</small></th>`
      ).join('');
      const subCabecera = dias.map(() => '<th>Entra</th><th>Sale</th><th>Total</th>').join('');
      const contenido = productosHtml || '<tr><td class="vacio" colspan="23">No hay productos en esta categoría.</td></tr>';

      return `<section class="pagina" style="--alto-fila:${Math.min(17, 238 / Math.max(1, gruposPagina.reduce((n, [,lista]) => n + lista.length + 1, 0)))}mm"><header><div class="marca">BA GESTIÓN EMPRESARIAL · CONTROL DE INVENTARIO</div><h1>${escaparHtml(titulo)}</h1><p class="meta">Semana del ${fmtCorta(dias[0])} al ${fmtLarga(dias[6])} · Lunes a domingo</p></header><table><colgroup><col class="col-producto"><col class="col-viene">${dias.map(() => '<col class="col-dia"><col class="col-dia"><col class="col-dia">').join('')}</colgroup><thead><tr><th rowspan="2" class="producto">Producto</th><th rowspan="2">Viene</th>${cabeceraDias}</tr><tr>${subCabecera}</tr></thead><tbody>${contenido}</tbody></table><footer><span>Sale = ventas del POS + salidas manuales. Los ajustes se resaltan en rojo.</span><span>Página ${indicePagina + 1} de ${bloques.length} · Generado: ${escaparHtml(fechaGeneracion)}</span></footer></section>`;
    }).join('');

    ventana.document.open();
    ventana.document.write(`<!doctype html><html lang="es"><head><meta charset="utf-8"><title>Inventario semanal ${dias[0]} a ${dias[6]}</title><style>
      @page { size: A3 landscape; margin: 4mm; }
      * { box-sizing: border-box; }
      body { margin: 0; color: #45413F; font: 16pt "Times New Roman", serif; }
      .pagina { page-break-after: always; break-after: page; }
      .pagina:last-child { page-break-after: auto; break-after: auto; }
      header { margin-bottom: 7px; border-bottom: 2px solid #50121D; padding-bottom: 5px; }
      .marca { color: #788879; font-size: 10pt; font-weight: bold; letter-spacing: 1.4px; }
      h1 { margin: 3px 0; color: #45413F; font-size: 19pt; letter-spacing: .5px; }
      .meta { margin: 2px 0 0; color: #66605c; font-size: 10pt; }
      table { width: 100%; border-collapse: collapse; table-layout: fixed; }
      col.col-producto { width: 10%; } col.col-viene { width: 4%; } col.col-dia { width: 4.095238%; }
      th, td { border: 1px solid #d8d2cd; padding: 2px 1px; vertical-align: middle; }
      thead th { background: #f4e8e5; color: #45413F; text-align: center; font-weight: 700; }
      thead th.dia { background: #50121D; color: #ffffff; font-size: 13pt; }
      thead th.dia small { display: block; font-size: 9pt; font-weight: 500; margin-top: 2px; }
      thead tr:nth-child(2) th { background: #f7f3ef; font-size: 11pt; }
      th.producto { text-align: left; }
      tbody tr { height: var(--alto-fila); break-inside: avoid; }
      tbody th.producto { text-align: left; font-weight: 600; overflow-wrap: anywhere; }
      td.num { text-align: center; font-variant-numeric: tabular-nums; white-space: normal; overflow-wrap: anywhere; }
      tbody tr:nth-child(odd) { background: #fcfaf8; }
      tr.categoria th { background: #E8DECE; color: #343b33; text-align: left; padding: 4px 6px; font-size: 10pt; }
      td.total { font-weight: 700; }
      td.modificado { background: #f9dddd; color: #a32626; }
      td.viene.editado { background: #f9dddd; color: #a32626; font-weight: 700; }
      .ajuste { color: #a32626; font-size: 10pt; display: block; line-height: 1; }
      .vacio { text-align: center; padding: 16px; color: #777; }
      footer { display: flex; justify-content: space-between; gap: 12px; margin-top: 7px; padding-top: 5px; border-top: 1px solid #d8d2cd; color: #6b6560; font-size: 9pt; }
      @media screen { body { background: #eee; padding: 16px; } .pagina { background: white; width: 100%; max-width: 412mm; min-height: 289mm; margin: 0 auto 16px; padding: 0; box-shadow: 0 2px 10px #bbb; } }
    </style></head><body>${paginas}<script>window.onload = () => { window.focus(); window.print(); }; window.onafterprint = () => window.close();</script></body></html>`);
    ventana.document.close();
  };

  return (
    <section>
      <header className="cabecera">
        <div>
          <h1>Inventario semanal</h1>
          <p className="sub">
            {fmtCorta(dias[0])} al {fmtLarga(dias[6])}. Cada día: lo que entra, lo que sale y lo que queda.
          </p>
        </div>
        <div className="acciones">
          <button type="button" className="btn" onClick={() => moverSemana(-1)}>
            Semana anterior
          </button>
          <button type="button" className="btn" onClick={irAEstaSemana}>
            Esta semana
          </button>
          <button type="button" className="btn" onClick={() => moverSemana(1)}>
            Semana siguiente
          </button>
          <label className="selector-fecha">
            Ir a fecha
            <input
              type="date"
              value={fechaElegida}
              onChange={(e) => seleccionarFecha(e.target.value)}
              aria-label="Elegir una fecha para consultar su semana"
            />
          </label>
          <button type="button" className="btn primario" onClick={calcular} disabled={calculando}>
            {calculando ? 'Calculando…' : 'Calcular semana'}
          </button>
          <button type="button" className="btn" onClick={guardarPdf} disabled={cargando || filas.length === 0}>
            <span aria-hidden="true">↓ </span>Guardar PDF
          </button>
        </div>
      </header>

      {alertas.length > 0 && (
        <div className="alerta" role="alert">
          <strong>
            {alertas.length === 1 ? '1 producto quedó' : `${alertas.length} productos quedaron`} bajo el mínimo el{' '}
            {fmtCorta(alertas[0].fecha)}
          </strong>
          <ul>
            {(verTodas ? alertas : alertas.slice(0, 6)).map((a) => (
              <li key={a.id}>
                {a.producto.nombre}: <b>{a.stockFinal}</b> de {a.producto.stockMinimo}
              </li>
            ))}
            {alertas.length > 6 && (
              <li className="mas">
                <button type="button" className="enlace" onClick={() => setVerTodas(!verTodas)}>
                  {verTodas ? 'Ver menos' : `y ${alertas.length - 6} más`}
                </button>
              </li>
            )}
          </ul>
        </div>
      )}

      {!cargando && filas.length === 0 ? (
        <Vacio titulo="Esta semana todavía no tiene datos">
          No hay filas guardadas para esta semana. Puedes consultar otra fecha con «Ir a fecha» o pulsar
          «Calcular semana» para generar la hoja con el saldo que venía de los días anteriores.{' '}
          <button type="button" className="enlace" onClick={() => irA('ventas')}>
            Cargar ventas
          </button>
        </Vacio>
      ) : (
        <>
          <p className="resumen">
            {turnosSemana === 0
              ? 'No hay PDFs de ventas cargados en esta semana.'
              : `${turnosSemana} ${turnosSemana === 1 ? 'turno cargado' : 'turnos cargados'} esta semana. Las ventas descontaron ${unidadesVendidas} unidades.`}{' '}
            Toca cualquier día de un producto para registrar entradas, botellas abiertas o un conteo.
          </p>

          <div className="hoja-marco" aria-busy={cargando}>
            <table className="hoja">
              <thead>
                <tr>
                  <th rowSpan={2} className="col-producto">
                    Producto
                  </th>
                  <th rowSpan={2} className="col-viene">
                    Viene
                  </th>
                  {dias.map((f, i) => (
                    <th key={f} colSpan={3} className={'dia' + (docsPorDia[f] ? ' con-ventas' : '')}>
                      {DIAS[i]} {fmtCorta(f)}
                      <small>
                        {docsPorDia[f]
                          ? `${docsPorDia[f].length} ${docsPorDia[f].length === 1 ? 'turno' : 'turnos'}`
                          : 'sin ventas'}
                      </small>
                    </th>
                  ))}
                </tr>
                <tr>
                  {dias.map((f) => (
                    <Fragment key={f}>
                      <th className="sub-col primera">Entra</th>
                      <th className="sub-col">Sale</th>
                      <th className="sub-col">Total</th>
                    </Fragment>
                  ))}
                </tr>
              </thead>
              <tbody>
                {grupos.map(([categoria, lista]) => (
                  <Fragment key={categoria}>
                    <tr className="categoria">
                      <th colSpan={2 + dias.length * 3}>{categoria}</th>
                    </tr>
                    {lista.map((p) => (
                      <tr key={p.id}>
                        <th className="col-producto">
                          <span>{p.nombre}</span>
                          <button type="button" className="enlace historial-enlace" onClick={() => setProductoHistorial(p)}>
                            Ver novedades
                          </button>
                        </th>
                        <td className={'viene editable' + (mapa[p.id]?.[dias[0]]?.vieneEditado ? ' modificado' : '')} onClick={() => setEdicion({ producto: p, fecha: dias[0], fila: mapa[p.id]?.[dias[0]] })} title={mapa[p.id]?.[dias[0]]?.vieneEditado ? `Viene modificado. ${mapa[p.id]?.[dias[0]]?.comentarioViene || 'Sin comentario registrado'}` : 'Editar Viene'}>{mapa[p.id]?.[dias[0]]?.stockInicial ?? ''}</td>
                        {dias.map((f) => (
                          <Celdas
                            key={f}
                            producto={p}
                            fila={mapa[p.id]?.[f]}
                            onEditar={() => setEdicion({ producto: p, fecha: f, fila: mapa[p.id]?.[f] })}
                          />
                        ))}
                      </tr>
                    ))}
                  </Fragment>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}

      {productoHistorial && (
        <HistorialProducto
          producto={productoHistorial}
          onClose={() => setProductoHistorial(null)}
        />
      )}

      {edicion && (
        <EditarMovimiento
          {...edicion}
          notify={notify}
          onClose={() => setEdicion(null)}
          onGuardado={() => {
            setEdicion(null);
            cargar();
          }}
        />
      )}
    </section>
  );
}

function Celdas({ producto, fila, onEditar }) {
  if (!fila) {
    return (
      <>
        <td className="vacia primera" onClick={onEditar} />
        <td className="vacia" onClick={onEditar} />
        <td className="vacia" onClick={onEditar} />
      </>
    );
  }
  const sale = num(fila.salidas) + num(fila.salidasManuales);
  const bajo = fila.stockFinal < producto.stockMinimo;
  const clase = fila.stockFinal < 0 ? ' negativo' : bajo ? ' bajo' : '';
  const comentario = fila.comentarioAjuste || 'Sin comentario registrado';
  return (
    <>
      <td className="primera" onClick={onEditar}>{fila.entradas}</td>
      <td onClick={onEditar} title={`Ventas ${fila.salidas} + manual ${fila.salidasManuales}`}>{sale}</td>
      <td
        className={'total' + clase + (fila.ajuste !== 0 ? ' modificado' : '')}
        onClick={onEditar}
        tabIndex={0}
        onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && onEditar()}
        title={fila.ajuste !== 0 ? `Cantidad modificada (${fila.ajuste > 0 ? '+' : ''}${fila.ajuste}). ${comentario}` : (bajo ? `Mínimo: ${producto.stockMinimo}` : undefined)}
      >
        {fila.stockFinal}
        {fila.ajuste !== 0 && <sup className="ajuste">{fila.ajuste > 0 ? '+' : ''}{fila.ajuste}</sup>}
      </td>
    </>
  );
}

function EditarMovimiento({ producto, fecha, fila, onClose, onGuardado, notify }) {
  const [vieneInput, setVieneInput] = useState(fila?.stockInicial === undefined ? '' : String(fila.stockInicial));
  const [entradas, setEntradas] = useState(fila?.entradas !== undefined ? String(fila.entradas) : '0');
  const [manuales, setManuales] = useState(fila?.salidasManuales !== undefined ? String(fila.salidasManuales) : '0');
  const [conteo, setConteo] = useState('');
  const [motivo, setMotivo] = useState('');
  const [guardando, setGuardando] = useState(false);

  const vieneOriginal = fila?.stockInicial ?? null;
  const viene = vieneInput.trim() === '' ? vieneOriginal : num(vieneInput);
  const porVentas = fila ? fila.salidas : 0;
  const base = viene === null ? null : viene + num(entradas) - porVentas - num(manuales);
  const conteoNum = conteo.trim() === '' ? null : num(conteo);
  const diferencia = base !== null && conteoNum !== null ? conteoNum - base : null;
  const vieneCambio = vieneInput.trim() !== '' && (vieneOriginal === null || num(vieneInput) !== Number(vieneOriginal));
  const valido = esDecimal(vieneInput) && esDecimal(entradas) && esDecimal(manuales) && esDecimal(conteo);

  const guardar = async (e) => {
    e.preventDefault();
    setGuardando(true);
    try {
      await api.registrarManual({
        fecha,
        productoId: producto.id,
        viene: vieneCambio ? num(vieneInput) : null,
        entradas: num(entradas),
        salidasManuales: num(manuales),
        conteoReal: conteoNum,
        motivo: motivo.trim() || null,
      });
      notify(`${producto.nombre}: guardado para el ${fmtCorta(fecha)}.`);
      onGuardado();
    } catch (err) { notify(err.message, 'error'); setGuardando(false); }
  };

  return (
    <Modal titulo={`${producto.nombre}, ${fmtLarga(fecha)}`} onClose={onClose} ancho="540px">
      <form onSubmit={guardar} className="formulario">
        {!fila && <p className="nota">Este día todavía no existe en la hoja. Calcula la semana para consultar el saldo anterior o registra las cantidades que correspondan.</p>}
        <label>
          Viene (editable)
          <input inputMode="decimal" value={vieneInput} onChange={(e) => setVieneInput(e.target.value)} placeholder={viene === null ? 'Se calcula al generar el día' : String(viene)} />
        </label>
        <div className="campos">
          <label>Entra (compras)<input inputMode="decimal" value={entradas} onChange={(e) => setEntradas(e.target.value)} autoFocus /></label>
          <label>Sale manual<input inputMode="decimal" value={manuales} onChange={(e) => setManuales(e.target.value)} /></label>
        </div>
        <div className="acciones"><button type="button" className="btn chico" onClick={() => setManuales('0')}>Quitar Sale manual</button></div>
        <dl className="cuenta">
          <div><dt>Viene</dt><dd>{viene ?? 'se calcula'}</dd></div>
          <div><dt>Entra</dt><dd>{signado(num(entradas), '+')}</dd></div>
          <div><dt>Sale por ventas</dt><dd>{signado(porVentas, '−')}</dd></div>
          <div><dt>Sale manual</dt><dd>{signado(num(manuales), '−')}</dd></div>
          <div className="resultado"><dt>Calculado</dt><dd>{base ?? '—'}</dd></div>
        </dl>
        <label>Conteo real al cierre (opcional)
          <input inputMode="decimal" value={conteo} onChange={(e) => setConteo(e.target.value)} placeholder={fila && num(fila.ajuste) !== 0 ? `Hoy queda ${fila.stockFinal} con ajuste de ${fila.ajuste}` : 'Déjalo vacío si no contaste'} />
        </label>
        {diferencia !== null && diferencia !== 0 && <p className="nota aviso-diferencia">Diferencia contra lo calculado: <b>{diferencia > 0 ? '+' : ''}{diferencia}</b>. Se marcará en rojo y podrás consultar el comentario al pasar el cursor.</p>}
        <label>Comentario del ajuste (opcional)<input value={motivo} onChange={(e) => setMotivo(e.target.value)} placeholder="Ej. merma, producto dañado o corrección de conteo" /></label>
        {fila && num(fila.ajuste) !== 0 && conteo === '' && <p className="nota">Este día tiene un ajuste de {fila.ajuste > 0 ? '+' : ''}{fila.ajuste}. Se conserva si no escribes un conteo nuevo. <button type="button" className="enlace" onClick={() => { setConteo(String(base)); setMotivo(''); }}>Quitar el ajuste</button></p>}
        <footer><button type="button" className="btn" onClick={onClose}>Cancelar</button><button type="submit" className="btn primario" disabled={!valido || guardando}>{guardando ? 'Guardando…' : 'Guardar'}</button></footer>
      </form>
    </Modal>
  );
}

function HistorialProducto({ producto, onClose }) {
  const [registros, setRegistros] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api.historialProducto(producto.id)
      .then(setRegistros)
      .catch((e) => setError(e.message))
      .finally(() => setCargando(false));
  }, [producto.id]);

  const formatoFecha = (valor) => {
    if (!valor) return 'Fecha no disponible';
    const fecha = new Date(valor);
    return Number.isNaN(fecha.getTime())
      ? valor
      : new Intl.DateTimeFormat('es-CO', { dateStyle: 'medium', timeStyle: 'short' }).format(fecha);
  };

  return (
    <Modal titulo={`Novedades de ${producto.nombre}`} onClose={onClose} ancho="650px">
      {cargando ? <p>Cargando historial…</p> : error ? <p className="login-error">{error}</p> :
        registros.length === 0 ? <p className="nota">Este producto todavía no tiene ajustes manuales registrados.</p> :
          <div className="historial-lista">
            {registros.map((r) => (
              <article className="historial-registro" key={r.id}>
                <div className="historial-cabecera">
                  <strong>{r.tipo === 'SALIDA_MANUAL' ? 'Cambio de Sale manual' : r.tipo === 'VIENE_MANUAL' ? 'Cambio de Viene' : 'Ajuste de Queda (conteo real)'}</strong>
                  <span>{formatoFecha(r.fechaAjuste)}</span>
                </div>
                <p className="historial-cantidades">
                  {r.tipo === 'SALIDA_MANUAL' ? 'Sale manual' : r.tipo === 'VIENE_MANUAL' ? 'Viene anterior' : 'Calculado'}: <b>{r.cantidadAnterior}</b>
                  {' → '}
                  {r.tipo === 'SALIDA_MANUAL' ? 'Sale manual' : r.tipo === 'VIENE_MANUAL' ? 'Viene nuevo' : 'Queda real'}: <b>{r.cantidadNueva}</b>
                  <span className={Number(r.diferencia) > 0 ? 'historial-positivo' : Number(r.diferencia) < 0 ? 'historial-negativo' : ''}>
                    {' '}({Number(r.diferencia) > 0 ? '+' : ''}{r.diferencia})
                  </span>
                </p>
                {r.motivo && <p className="historial-motivo">{r.motivo}</p>}
                <small>Registrado por {r.usuario} · Día de inventario: {r.fechaInventario}</small>
              </article>
            ))}
          </div>
      }
      <footer className="modal-acciones">
        <button type="button" className="btn" onClick={onClose}>Cerrar</button>
      </footer>
    </Modal>
  );
}
