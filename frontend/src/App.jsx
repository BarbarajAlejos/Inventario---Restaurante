import { useCallback, useEffect, useState } from 'react';
import { api } from './api';
import { fromISO, mondayOf, toISO } from './fechas';
import Inventario from './pages/Inventario.jsx';
import CargarVentas from './pages/CargarVentas.jsx';
import Pendientes from './pages/Pendientes.jsx';
import Productos from './pages/Productos.jsx';
import Recetas from './pages/Recetas.jsx';

const PAGINAS = [
  { id: 'inventario', nombre: 'Inventario' },
  { id: 'ventas', nombre: 'Cargar ventas' },
  { id: 'pendientes', nombre: 'Pendientes', admin: true },
  { id: 'productos', nombre: 'Productos' },
  { id: 'recetas', nombre: 'Recetas', admin: true },
];

function Login({ onLogin }) {
  const [usuario, setUsuario] = useState('CAJA');
  const [clave, setClave] = useState('');
  const [error, setError] = useState('');
  const [cargando, setCargando] = useState(false);

  const entrar = async (e) => {
    e.preventDefault();
    setError('');
    setCargando(true);
    try {
      const sesion = await api.login(usuario, clave);
      onLogin(sesion);
    } catch (err) {
      setError(err.message);
    } finally {
      setCargando(false);
    }
  };

  return (
    <div className="login-pantalla">
      <form className="login-tarjeta" onSubmit={entrar}>
        <div className="login-identidad"><span className="simbolo-marca">B</span><div><div className="login-marca">B.</div><p className="login-subtitulo">PLATAFORMA DE GESTIÓN</p></div></div>
        <h1>Iniciar sesión</h1>
        <label>
          Usuario
          <select value={usuario} onChange={(e) => setUsuario(e.target.value)}>
            <option value="CAJA">CAJA</option>
            <option value="ADMIN">ADMIN</option>
          </select>
        </label>
        <label>
          Contraseña
          <input
            type="password"
            value={clave}
            onChange={(e) => setClave(e.target.value)}
            placeholder="Escribe tu contraseña"
            autoComplete="current-password"
            autoFocus
          />
        </label>
        {error && <p className="login-error" role="alert">{error}</p>}
        <button className="btn primario login-boton" type="submit" disabled={!clave || cargando}>
          {cargando ? 'Ingresando…' : 'Ingresar'}
        </button>
      </form>
    </div>
  );
}

export default function App() {
  const [sesion, setSesion] = useState(null);
  const [comprobando, setComprobando] = useState(true);
  const [pagina, setPagina] = useState('inventario');
  const [semana, setSemana] = useState(() => toISO(mondayOf(new Date())));
  const [pendientes, setPendientes] = useState(0);
  const [aviso, setAviso] = useState(null);
  const [listo, setListo] = useState(false);

  const notify = useCallback((texto, tipo = 'ok') => setAviso({ texto, tipo, id: Date.now() }), []);

  useEffect(() => {
    if (!aviso) return undefined;
    const t = setTimeout(() => setAviso(null), 6000);
    return () => clearTimeout(t);
  }, [aviso]);

  useEffect(() => {
    api.me()
      .then(setSesion)
      .catch(() => setSesion(null))
      .finally(() => setComprobando(false));
  }, []);

  const refrescarPendientes = useCallback(async () => {
    if (sesion?.rol !== 'ADMIN') return;
    try {
      const lista = await api.pendientes();
      setPendientes(new Set(lista.map((p) => p.descripcion.trim().toUpperCase())).size);
    } catch {
      /* el aviso de conexión ya lo muestra la página activa */
    }
  }, [sesion]);

  useEffect(() => {
    if (!sesion) return;
    refrescarPendientes();
    api.rango()
      .then((r) => {
        if (r && r.ultima) setSemana(toISO(mondayOf(fromISO(r.ultima))));
      })
      .catch(() => {})
      .finally(() => setListo(true));
  }, [sesion, refrescarPendientes]);

  const irASemanaDe = (fechaISO) => setSemana(toISO(mondayOf(fromISO(fechaISO))));

  const salir = async () => {
    try {
      await api.logout();
    } finally {
      setSesion(null);
      setPagina('inventario');
      setListo(false);
    }
  };

  if (comprobando) return <div className="login-pantalla"><p>Comprobando sesión…</p></div>;
  if (!sesion) return <Login onLogin={(s) => { setSesion(s); setListo(false); }} />;

  const paginasVisibles = PAGINAS.filter((p) => !p.admin || sesion.rol === 'ADMIN');

  return (
    <div className="app">
      <aside className="lateral">
        <div className="marca">
          <div className="marca-identidad"><span className="simbolo-marca">B</span><div><span className="marca-nombre">B.</span><span className="marca-sub">PLATAFORMA DE GESTIÓN</span></div></div>
        </div>
        <div className="sesion-lateral">
          <span>Sesión iniciada</span>
          <strong>{sesion.usuario}</strong>
          <small>{sesion.rol === 'ADMIN' ? 'Administrador' : 'Caja'}</small>
          <button type="button" onClick={salir}>Cerrar sesión</button>
        </div>
        <nav aria-label="Secciones">
          {paginasVisibles.map((p) => (
            <button
              key={p.id}
              type="button"
              className={'nav' + (pagina === p.id ? ' activa' : '')}
              aria-current={pagina === p.id ? 'page' : undefined}
              onClick={() => setPagina(p.id)}
            >
              {p.nombre}
              {p.id === 'pendientes' && pendientes > 0 && <span className="insignia">{pendientes}</span>}
            </button>
          ))}
        </nav>
      </aside>

      <main>
        {pagina === 'inventario' && listo && (
          <Inventario semana={semana} setSemana={setSemana} notify={notify} irA={setPagina} />
        )}
        {pagina === 'ventas' && (
          <CargarVentas
            notify={notify}
            irA={setPagina}
            esAdmin={sesion.rol === 'ADMIN'}
            onProcesado={(fecha) => {
              irASemanaDe(fecha);
              refrescarPendientes();
            }}
          />
        )}
        {pagina === 'pendientes' && sesion.rol === 'ADMIN' && <Pendientes notify={notify} onCambio={refrescarPendientes} />}
        {pagina === 'productos' && <Productos notify={notify} rol={sesion.rol} />}
        {pagina === 'recetas' && sesion.rol === 'ADMIN' && <Recetas notify={notify} />}
      </main>

      {aviso && (
        <div className={'aviso ' + aviso.tipo} role="status" key={aviso.id}>
          <span>{aviso.texto}</span>
          <button type="button" className="icono" onClick={() => setAviso(null)} aria-label="Cerrar aviso">
            ×
          </button>
        </div>
      )}
    </div>
  );
}
