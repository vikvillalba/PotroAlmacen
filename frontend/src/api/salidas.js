import { get, post } from './cliente.js'

const BASE = '/api/salidas'

/**
 * Registra una entrega y genera la boleta.
 * idEntregador es el id de un EMPLEADO (el backend lo busca en Personal), no el id de usuario.
 * idArea es el área para la que se piden los materiales: el solicitante debe pertenecer a ella y cada material
 * debe estar catalogado en ella.
 */
export const registrarEntrega = ({ idSolicitante, idEntregador, idArea, materiales }) =>
    post(`${BASE}/boletas`, { idSolicitante, idEntregador, idArea, materiales })

export const registrarEntregaArea = ({ idArea, idSolicitante, idEntregador, materiales }) =>
    post(`${BASE}/areas/${idArea}/entregas`, { idSolicitante, idEntregador, materiales })

export const listarBoletas = (signal) => get(`${BASE}/boletas`, { signal })

export const obtenerBoleta = (id, signal) => get(`${BASE}/boletas/${id}`, { signal })

/** Convierte los items del carrito de la pantalla de entrega al formato del API. */
export const lineasDeEntrega = (items) =>
    items.map((i) => ({ codigoMaterial: i.material.codigo, cantidadAEntregar: i.cantidad }))