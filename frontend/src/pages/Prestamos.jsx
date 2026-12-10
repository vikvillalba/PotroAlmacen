import { useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { AlertTriangle, Plus } from 'lucide-react'
import Layout from '../components/Layout.jsx'
import CampoBusqueda from '../components/CampoBusqueda.jsx'
import CampoSelect from '../components/CampoSelect.jsx'
import { usePrestamos } from '../hooks/usePrestamos.js'
import { aFecha, equipoDeFila, estadoVisible } from '../utils/prestamos.js'
import { normalizar } from '../utils/texto.js'

const BADGE = { 'En préstamo': 'info', 'Con retraso': 'bad', Devuelto: 'ok', 'Por entregar': 'neutral' }

const FILTROS = [
    { id: 'activos', nombre: 'Activos' },
    { id: 'retraso', nombre: 'Con retraso' },
    { id: 'porEntregar', nombre: 'Por entregar' },
    { id: 'devueltos', nombre: 'Devueltos' },
]

const COINCIDE_FILTRO = {
    activos: (p) => p.estado === 'ENTREGADO',
    retraso: (p) => p.visible === 'Con retraso',
    porEntregar: (p) => p.estado === 'SOLICITADO' || p.estado === 'VALIDADO',
    devueltos: (p) => p.estado === 'DEVUELTO',
}

const fechaCorta = (iso) =>
    aFecha(iso).toLocaleDateString('es-MX', { day: '2-digit', month: '2-digit', year: 'numeric' })

export default function Prestamos() {
    const navigate = useNavigate()
    const [ahora] = useState(() => new Date())
    const [busqueda, setBusqueda] = useState('')
    const [filtro, setFiltro] = useState('activos')
    const { prestamos, cargando, error } = usePrestamos()

    const todos = useMemo(
        () =>
            prestamos
                .map((p) => ({ ...p, visible: estadoVisible(p, ahora) }))
                .sort(
                    (a, b) =>
                        Number(b.visible === 'Con retraso') - Number(a.visible === 'Con retraso') ||
                        a.fechaDevolucionProyectada.localeCompare(b.fechaDevolucionProyectada),
                ),
        [prestamos, ahora],
    )

    const texto = normalizar(busqueda.trim())
    const visibles = todos.filter(
        (p) =>
            (!filtro || COINCIDE_FILTRO[filtro](p)) &&
            (!texto || normalizar(`${p.folio} ${p.nombreEmpleado} ${equipoDeFila(p).nombre}`).includes(texto)),
    )
    const totalVencidos = todos.filter((p) => p.visible === 'Con retraso').length

    const abrir = (folio) => navigate(`/prestamos/${folio}`)

    return (
        <Layout
            active="mantenimiento"
            crumbs={[{ label: 'Mantenimiento', to: '/mantenimiento' }, { label: 'Préstamos' }]}
            back="/mantenimiento"
            title="Préstamos de equipo"
            subtitle="Busca un préstamo y ábrelo para ver su detalle, entregarlo o registrar su devolución."
            actions={
                <Link to="/prestamos/nuevo" className="btn primary">
                    <Plus size={16} /> Nuevo préstamo
                </Link>
            }
        >
            <div className="stack">
                {error && <p className="alert error" role="alert">{error.mensaje}</p>}
                {!error && totalVencidos > 0 && (
                    <p className="alert error" role="status">
                        <AlertTriangle size={16} aria-hidden="true" /> {totalVencidos}{' '}
                        {totalVencidos === 1 ? 'préstamo vencido' : 'préstamos vencidos'} sin devolución registrada.
                    </p>
                )}

                <section className="card" aria-labelledby="titulo-prestamos">
                    <div className="card-head">
                        <h2 id="titulo-prestamos">Préstamos ({cargando || error ? '—' : visibles.length})</h2>
                        <small>Busca por folio, empleado o equipo</small>
                    </div>

                    <form className="filters" role="search" onSubmit={(e) => e.preventDefault()}>
                        <CampoBusqueda
                            etiqueta="Buscar préstamo"
                            placeholder="Folio, empleado o equipo"
                            valor={busqueda}
                            onCambio={setBusqueda}
                        />
                        <CampoSelect
                            etiqueta="Mostrar"
                            name="filtro"
                            valor={filtro}
                            onCambio={setFiltro}
                            todas="Todos los préstamos"
                            opciones={FILTROS}
                        />
                    </form>

                    <div className="table-wrap">
                        <table className="table">
                            <thead>
                                <tr>
                                    <th scope="col">Folio</th>
                                    <th scope="col">Equipo</th>
                                    <th scope="col">Solicitante</th>
                                    <th scope="col">Devolución</th>
                                    <th scope="col">Estado</th>
                                </tr>
                            </thead>
                            <tbody>
                                {visibles.map((p) => {
                                    const equipo = equipoDeFila(p)
                                    return (
                                        <tr
                                            key={p.folio}
                                            className={`pick ${p.visible === 'Con retraso' ? 'vencido' : ''}`}
                                            tabIndex={0}
                                            onClick={() => abrir(p.folio)}
                                            onKeyDown={(e) => e.key === 'Enter' && abrir(p.folio)}
                                        >
                                            <td>{p.folio}</td>
                                            <td>
                                                <strong>{equipo.nombre}</strong>
                                                <small>{equipo.activo}</small>
                                            </td>
                                            <td>
                                                <strong>{p.nombreEmpleado}</strong>
                                                <small>{p.nombreArea}</small>
                                            </td>
                                            <td>{fechaCorta(p.fechaDevolucionProyectada)}</td>
                                            <td>
                                                <span className={`badge ${BADGE[p.visible]}`}>{p.visible}</span>
                                            </td>
                                        </tr>
                                    )
                                })}
                                {cargando && (
                                    <tr><td colSpan={5} className="muted center">Cargando préstamos…</td></tr>
                                )}
                                {!cargando && !error && visibles.length === 0 && (
                                    <tr>
                                        <td colSpan={5} className="muted center">
                                            Ningún préstamo coincide con la búsqueda o el filtro.
                                        </td>
                                    </tr>
                                )}
                            </tbody>
                        </table>
                    </div>
                </section>
            </div>
        </Layout>
    )
}