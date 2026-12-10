// Todas las llamadas al backend. Los errores llegan como Error(mensaje) con un texto listo para mostrar.
async function request(path, options) {
  let res;
  try {
    res = await fetch('/api' + path, { credentials: 'include', ...options });
  } catch {
    throw new Error('No hay conexión con el servidor. Revisa que el backend esté corriendo en el puerto 8080.');
  }
  if (!res.ok) {
    let mensaje = `Error ${res.status}`;
    try {
      const data = await res.json();
      mensaje = data.mensaje || data.message || mensaje;
    } catch {
      /* respuesta sin cuerpo */
    }
    throw new Error(mensaje);
  }
  if (res.status === 204) return null;
  const texto = await res.text();
  return texto ? JSON.parse(texto) : null;
}

const enviar = (metodo, cuerpo) => ({
  method: metodo,
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(cuerpo),
});

const consulta = (params) => {
  const p = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') p.set(k, v);
  });
  const s = p.toString();
  return s ? `?${s}` : '';
};

export const api = {
  // sesión y roles
  login: (usuario, clave) => request('/auth/login', enviar('POST', { usuario, clave })),
  me: () => request('/auth/me'),
  logout: () => request('/auth/logout', { method: 'POST' }),
  historialProducto: (id) => request(`/inventario/productos/${id}/historial`),

  // productos (insumos)
  productos: () => request('/productos'),
  crearProducto: (p) => request('/productos', enviar('POST', p)),
  crearProductos: (lista) => request('/productos/bulk', enviar('POST', lista)),
  actualizarProducto: (id, p) => request(`/productos/${id}`, enviar('PUT', p)),
  eliminarProducto: (id) => request(`/productos/${id}`, { method: 'DELETE' }),

  identidadProducto: (id,nombre,categoria) => request(`/productos/${id}/identidad`,enviar('PUT',{nombre,categoria})),
  renombrarGrupo: (anterior,nombre) => request('/productos/grupos/nombre',enviar('PUT',{anterior,nombre})),
  grupos: () => request('/productos/grupos'),
  crearGrupo: nombre => request('/productos/grupos', enviar('POST',{nombre})),
  ordenarGrupos: nombres => request('/productos/grupos/orden', enviar('PUT',nombres)),
  eliminarGrupo: nombre => request('/productos/grupos'+consulta({nombre}),{method:'DELETE'}),
  estadoProducto: (id,activo) => request(`/productos/${id}/estado`,enviar('PUT',{activo})),
  // inventario
  limpiarDia: cuerpo => request("/inventario/limpiar", enviar("POST", cuerpo)),
  deshacerLimpieza: fecha => request("/inventario/deshacer"+consulta({fecha}), {method:"POST"}),
  estadoLimpieza: fecha => request("/inventario/limpieza"+consulta({fecha})),
  inventario: (desde, hasta) => request(`/inventario${consulta({ desde, hasta })}`),
  alertas: (fecha) => request('/inventario/alertas' + consulta({ fecha })),
  rango: () => request('/inventario/rango'),
  recalcular: (desde, hasta) => request(`/inventario/recalcular${consulta({ desde, hasta })}`, { method: 'POST' }),
  registrarManual: (cuerpo) => request('/inventario/manual', enviar('PUT', cuerpo)),

  // PDF y documentos
  previsualizarPdf: (archivo) => {
    const f = new FormData();
    f.append('archivo', archivo);
    return request('/pdf/previsualizar', { method: 'POST', body: f });
  },
  procesarPdf: (archivo, fecha, turno) => {
    const f = new FormData();
    f.append('archivo', archivo);
    f.append('turno', turno);
    if (fecha) f.append('fecha', fecha);
    return request('/pdf/procesar', { method: 'POST', body: f });
  },
  cierresDelDia: fecha => request('/caja/dia/'+fecha),
  documentos: () => request('/documentos'),
  eliminarDocumento: (id) => request(`/documentos/${id}`, { method: 'DELETE' }),

  // pendientes
  pendientes: () => request('/pendientes'),
  asignarPendiente: (descripcion, productoVendibleId) =>
    request('/pendientes/asignar', enviar('POST', { descripcion, productoVendibleId })),
  crearVendibleDePendiente: (descripcion) => request('/pendientes/crear-vendible', enviar('POST', { descripcion })),
  ignorarPendiente: (descripcion) => request('/pendientes/ignorar', enviar('POST', { descripcion })),

  // recetas y nombres alternos
  recetas: () => request('/recetas'),
  crearVendible: (nombre) => request('/recetas', enviar('POST', { nombre })),
  guardarReceta: (id, lineas) => request(`/recetas/${id}`, enviar('PUT', { lineas })),
  eliminarVendible: (id) => request(`/recetas/${id}`, { method: 'DELETE' }),
  alias: () => request('/alias'),
  crearAlias: (alias, productoVendibleId) => request('/alias', enviar('POST', { alias, productoVendibleId })),
  eliminarAlias: (id) => request(`/alias/${id}`, { method: 'DELETE' }),
};
