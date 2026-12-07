import { useState } from 'react'
import { Plus, Search, Trash2 } from 'lucide-react'
import { useEquiposDisponibles } from '../hooks/useEquiposDisponibles.js'
import { normalizar } from '../utils/texto.js'

const MAX_SUGERENCIAS = 6

const mismoActivo = (a, b) => a.trim().toUpperCase() === b.trim().toUpperCase()

export default function SelectorEquipos({ campus, seleccionados, onCambio }) {
    const { equipos, cargando, error } = useEquiposDisponibles(campus)
    const [busqueda, setBusqueda] = useState('')
    const [activo, setActivo] = useState('')
    const [elegido, setElegido] = useState(null)
    const [aviso, setAviso] = useState(null)

    const idsSeleccionados = new Set(seleccionados.map((e) => e.id))
    const libres = equipos.filter((e) => !idsSeleccionados.has(e.id))
    const texto = normalizar(busqueda.trim())
    const sugerencias =
        elegido || !texto
            ? []
            : libres
                .filter((e) => normalizar(`${e.nombre} ${e.numeroActivo}`).includes(texto))
                .slice(0, MAX_SUGERENCIAS)

    const limpiar = () => {
        setBusqueda('')
        setActivo('')
        setElegido(null)
        setAviso(null)
    }

    const cambiarBusqueda = (valor) => {
        setBusqueda(valor)
        setElegido(null)
        setAviso(null)
    }

    const cambiarActivo = (valor) => {
        setActivo(valor)
        setElegido(null)
        setAviso(null)
    }

    const elegir = (equipo) => {
        setElegido(equipo)
        setBusqueda(equipo.nombre)
        setActivo(equipo.numeroActivo)
        setAviso(null)
    }

    const anadir = () => {
        const equipo = elegido ?? libres.find((e) => mismoActivo(e.numeroActivo, activo))
        if (equipo) {
            onCambio([...seleccionados, equipo])
            limpiar()
            return
        }
        if (!activo.trim()) {
            setAviso('Busca un equipo o escribe su número de activo.')
        } else if (seleccionados.some((e) => mismoActivo(e.numeroActivo, activo))) {
            setAviso('Ese equipo ya está en el préstamo.')
        } else {
            setAviso('No hay un equipo disponible con ese número de activo.')
        }
    }

    const quitar = (id) => onCambio(seleccionados.filter((e) => e.id !== id))

    return (
        <section className="card" aria-labelledby="titulo-selector-equipos">
            <div className="card-head">
                <div>
                    <h2 id="titulo-selector-equipos">Equipo a prestar</h2>
                    <small>Agrega uno o más equipos al préstamo</small>
                </div>
            </div>

            <div className="selector-agregar">
                <div className="selector-busqueda">
                    <label className="field">
                        <span>Equipo</span>
                        <span className="input">
                            <Search size={16} color="#9ca3af" aria-hidden="true" />
                            <input
                                type="search"
                                name="equipo"
                                placeholder="Busca por nombre o número de activo"
                                autoComplete="off"
                                value={busqueda}
                                onChange={(e) => cambiarBusqueda(e.target.value)}
                                disabled={cargando}
                            />
                        </span>
                    </label>
                    {sugerencias.length > 0 && (
                        <ul className="sugerencias" aria-label="Equipos disponibles">
                            {sugerencias.map((e) => (
                                <li key={e.id}>
                                    <button type="button" onClick={() => elegir(e)}>
                                        <strong>{e.nombre}</strong>
                                        <small>{e.numeroActivo}</small>
                                    </button>
                                </li>
                            ))}
                        </ul>
                    )}
                </div>

                <label className="field selector-activo">
                    <span>No. activo</span>
                    <span className="input">
                        <input
                            type="text"
                            name="numeroActivo"
                            placeholder="ACT-0000"
                            autoComplete="off"
                            value={activo}
                            onChange={(e) => cambiarActivo(e.target.value)}
                            onKeyDown={(e) => {
                                if (e.key === 'Enter') {
                                    e.preventDefault()
                                    anadir()
                                }
                            }}
                            disabled={cargando}
                        />
                    </span>
                </label>

                <button type="button" className="btn soft" onClick={anadir} disabled={cargando}>
                    <Plus size={16} /> Añadir
                </button>
            </div>

            {error && (
                <p className="alert error" role="alert">
                    {error.mensaje}
                </p>
            )}
            {aviso && (
                <p className="field-error selector-aviso" role="alert">
                    {aviso}
                </p>
            )}
            {!cargando && !error && equipos.length === 0 && (
                <p className="muted selector-aviso">No hay equipos disponibles en este campus.</p>
            )}

            <div className="table-wrap">
                <table className="table">
                    <thead>
                        <tr>
                            <th scope="col">Equipo</th>
                            <th scope="col">No. activo</th>
                            <th scope="col">Disponibilidad</th>
                            <th scope="col">
                                <span className="sr-only">Quitar</span>
                            </th>
                        </tr>
                    </thead>
                    <tbody>
                        {seleccionados.map((e) => (
                            <tr key={e.id}>
                                <td>
                                    <strong>{e.nombre}</strong>
                                </td>
                                <td>{e.numeroActivo}</td>
                                <td>
                                    <span className="badge ok">Disponible</span>
                                </td>
                                <td className="num">
                                    <button
                                        type="button"
                                        className="row-btn danger"
                                        onClick={() => quitar(e.id)}
                                        aria-label={`Quitar ${e.nombre}`}
                                    >
                                        <Trash2 size={16} />
                                    </button>
                                </td>
                            </tr>
                        ))}
                        {seleccionados.length === 0 && (
                            <tr>
                                <td colSpan={4} className="muted center">
                                    Aún no agregas equipos al préstamo.
                                </td>
                            </tr>
                        )}
                    </tbody>
                </table>
            </div>
        </section>
    )
}