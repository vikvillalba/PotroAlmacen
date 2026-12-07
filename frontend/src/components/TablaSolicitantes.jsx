import { useEffect, useState } from 'react'
import CampoBusqueda from './CampoBusqueda.jsx'
import CampoSelect from './CampoSelect.jsx'
import { normalizar } from '../utils/texto.js'
import { listarEmpleados } from '../api/empleados.js'

const BADGE = { Activo: 'ok', 'En préstamo': 'warn', Inactivo: 'err' }
const SIEMPRE = () => true

/**
 * Tarjeta para elegir al solicitante: búsqueda, filtro por área y tabla con selección única.
 * La comparten la entrega de material y el préstamo de equipo.
 *
 * - seleccionado / onSeleccionar: el empleado elegido (objeto del API) y su callback.
 * - elegible: (empleado) => boolean. Las filas no elegibles se ven atenuadas y no se pueden seleccionar.
 * - acciones: contenido opcional a la derecha del encabezado (p. ej. el botón "Entrega especial").
 */
export default function TablaSolicitantes({ seleccionado, onSeleccionar, elegible = SIEMPRE, acciones }) {
    const [solicitantes, setSolicitantes] = useState([])
    const [cargando, setCargando] = useState(true)
    const [error, setError] = useState(null)
    const [busqueda, setBusqueda] = useState('')
    const [area, setArea] = useState('')

    useEffect(() => {
        listarEmpleados()
            .then((data) => setSolicitantes(data))
            .catch((err) => setError(err.message))
            .finally(() => setCargando(false))
    }, [])

    const areas = [...new Set(solicitantes.map((s) => s.area))].map((a) => ({ id: a, nombre: a }))
    const texto = normalizar(busqueda.trim())
    const visibles = solicitantes.filter(
        (s) =>
            (!area || s.area === area) &&
            (!texto || normalizar(`${s.nombre} ${s.area}`).includes(texto)),
    )

    return (
        <section className="card">
            <div className="card-head split">
                <div>
                    <h2>¿Quién solicita?</h2>
                    <small>Busca por apellido, nombre o área</small>
                </div>
                {acciones}
            </div>

            <form className="filters" role="search" onSubmit={(e) => e.preventDefault()}>
                <CampoBusqueda
                    etiqueta="Buscar solicitante"
                    placeholder="Apellido, nombre o área"
                    valor={busqueda}
                    onCambio={setBusqueda}
                />
                <CampoSelect
                    etiqueta="Área"
                    name="area"
                    valor={area}
                    onCambio={setArea}
                    todas="Todas las áreas"
                    opciones={areas}
                />
            </form>

            {error && <p className="alert error" role="alert">{error}</p>}

            <div className="table-wrap">
                <table className="table">
                    <thead>
                    <tr>
                        <th scope="col"><span className="sr-only">Seleccionar</span></th>
                        <th scope="col">Nombre</th>
                        <th scope="col">Área</th>
                        <th scope="col">Tipo de empleado</th>
                        <th scope="col">Estado</th>
                    </tr>
                    </thead>
                    <tbody>
                    {cargando && (
                        <tr>
                            <td colSpan={5} className="muted center">Cargando personal...</td>
                        </tr>
                    )}
                    {!cargando && visibles.map((s) => {
                        const puede = elegible(s)
                        return (
                            <tr
                                key={s.id}
                                className={`pick ${seleccionado?.id === s.id ? 'selected' : ''} ${puede ? '' : 'no-elegible'}`}
                                onClick={() => puede && onSeleccionar(s)}
                            >
                                <td className="pick-cell">
                                    <input
                                        type="radio"
                                        name="solicitante"
                                        checked={seleccionado?.id === s.id}
                                        disabled={!puede}
                                        onChange={() => onSeleccionar(s)}
                                        aria-label={`Seleccionar a ${s.nombre}`}
                                    />
                                </td>
                                <td><strong>{s.nombre}</strong><small>{s.puesto}</small></td>
                                <td>{s.area}</td>
                                <td>{s.tipo}</td>
                                <td><span className={`badge ${BADGE[s.estado] || ''}`}>{s.estado}</span></td>
                            </tr>
                        )
                    })}
                    {!cargando && visibles.length === 0 && (
                        <tr>
                            <td colSpan={5} className="muted center">
                                No hay solicitantes que coincidan con la búsqueda.
                            </td>
                        </tr>
                    )}
                    </tbody>
                </table>
            </div>
        </section>
    )
}