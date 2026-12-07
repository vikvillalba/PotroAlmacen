import { get, post } from './cliente.js'

const BASE = '/api/salidas/prestamos'

/**
 * Genera una solicitud de préstamo (queda en estado SOLICITADO; el folio lo asigna el backend).
 * empleadoId y autorizoId son ids de EMPLEADO. areaId es el área del solicitante: el backend valida que pertenezca a ella.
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
                                  }) =>
    post(BASE, { empleadoId, autorizoId, areaId, fechaPrestamo, fechaDevolucionProyectada, observaciones, equipos })

export const listarPrestamos = (signal) => get(BASE, { signal })

export const obtenerPrestamo = (folio, signal) => get(`${BASE}/${encodeURIComponent(folio)}`, { signal })