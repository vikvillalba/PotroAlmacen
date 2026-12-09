import { get, post } from './cliente.js'

const BASE = '/api/salidas/prestamos'
const ruta = (folio, accion) => `${BASE}/${encodeURIComponent(folio)}${accion ? `/${accion}` : ''}`

/**
 * Genera una solicitud de préstamo (queda en estado SOLICITADO; el folio lo asigna el backend).
 * Fechas en formato ISO "yyyy-MM-dd". equipos: [{ idEquipo }].
 */
export const solicitarPrestamo = ({
    empleadoId,
    autorizoId,
    areaId,
    fechaPrestamo,
    fechaDevolucionProyectada,
    observaciones,
    equipos,
}) => post(BASE, { empleadoId, autorizoId, areaId, fechaPrestamo, fechaDevolucionProyectada, observaciones, equipos })

export const listarPrestamos = (signal) => get(BASE, { signal })

export const obtenerPrestamo = (folio, signal) => get(ruta(folio), { signal })

export const validarPrestamo = (folio) => post(ruta(folio, 'validacion'))

export const entregarPrestamo = (folio, firmaBase64) => post(ruta(folio, 'entrega'), { firma: firmaBase64 })

export const devolverPrestamo = (folio, condicionDevolucion) => post(ruta(folio, 'devolucion'), { condicionDevolucion })