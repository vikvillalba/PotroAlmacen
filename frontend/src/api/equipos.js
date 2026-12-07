import { get } from './cliente.js'

const BASE = '/api/materiales/equipos'

export const listarEquiposDisponibles = (campus, signal) => get(BASE, { params: { campus }, signal })