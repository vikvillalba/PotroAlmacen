import { get, post } from './cliente.js'

const BASE = '/api/areas'

export const listarAreas = (signal) => get(BASE, { signal })

export const materialesPermitidosArea = (idArea, signal) =>
    get(`${BASE}/${idArea}/materiales`, { signal })

/** El nombre del material no se envía: el backend lo consulta al catálogo de materiales por su código. */
export const asignarMaterialArea = (idArea, { codigoMaterial, cantidad }) =>
    post(`${BASE}/${idArea}/materiales`, { codigoMaterial, cantidad })