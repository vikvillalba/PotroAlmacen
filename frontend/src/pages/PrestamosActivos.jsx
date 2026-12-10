import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { AlertTriangle, RotateCcw } from 'lucide-react'
import Layout from '../components/Layout.jsx'
import CampoBusqueda from '../components/CampoBusqueda.jsx'
import { usePrestamos } from '../hooks/usePrestamos.js'
import { aFecha, equipoDeFila, estadoVisible } from '../utils/prestamos.js'
import { normalizar } from '../utils/texto.js'

const DIA_MS = 86_400_000

const fechaCorta = (iso) =>
    aFecha(iso).toLocaleDateString('es-MX', { day: '2-digit', month: '2-digit', year: 'numeric' })

export default function PrestamosActivos() {
    const [ahora] = useState(() => new Date())
    const [busqueda, setBusqueda] = useState('')
    const { prestamos, cargando, error } = usePrestamos()

    const activos = useMemo(() => {
        const hoy = new Date(ahora.getFullYear(), ahora.getMonth(), ahora.getDate())
        return prestamos
            .filter((p) => p.estado === 'ENTREGADO')
            .map((p) => {
                const diasRetraso = Math.round((hoy - aFecha(p.fechaDevolucionProyectada)) / DIA_MS)
                return { ...p, vencido: diasRetraso > 0, diasRetraso }
            })
            // Vencidos primero (el más atrasado arriba); luego por la devolución más próxima.
            .sort(
                (a, b) =>
                    Number(b.vencido) - Number(a.vencido) ||
                    a.fechaDevolucionProyectada.localeCompare(b.fechaDevolucionProyectada),
            )
    }, [prestamos, ahora])

    const texto = normalizar(busqueda.trim())
    const visibles = activos.filter(
        (p) => !texto || normalizar(`${p.folio} ${p.nombreEmpleado} ${equipoDeFila(p).nombre}`).includes(texto),
    )
    const totalVencidos = activos.filter((p) => p.vencido).length

    return (
        <Layout
            active="mantenimiento"
            crumbs={[{ label: 'Mantenimiento', to: '/mantenimiento' }, { label: 'Préstamos activos' }]}
            back="/mantenimiento"
            title="Préstamos activos"
            subtitle="Equipo que sigue fuera del almacén. Los vencidos aparecen resaltados."
            actions={
                <Link to="/prestamos/devolucion" className="btn primary">
                    <RotateCcw size={16} /> Registrar devolución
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

                <section className="card" aria-labelledby="titulo-activos">
                    <div className="card-head">
                        <h2 id="titulo-activos">Activos ({cargando || error ? '—' : activos.length})</h2>
                        <small>Busca por folio, empleado o equipo</small>
                    </div>

                    <form className="filters" role="search" onSubmit={(e) => e.preventDefault()}>
                        <CampoBusqueda
                            etiqueta="Buscar préstamo"
                            placeholder="Folio, empleado o equipo"
                            valor={busqueda}
                            onCambio={setBusqueda}
                        />
                    </form>

                    <div className="table-wrap">
                        <table className="table">
                            <thead>
                                <tr>
                                    <th scope="col">Folio</th>
                                    <th scope="col">Equipo</th>
                                    <th scope="col">Solicitante</th>
                                    <th scope="col">Prestado</th>
                                    <th scope="col">Devolución</th>
                                    <th scope="col">Estado</th>
                                </tr>
                            </thead>
                            <tbody>
                                {visibles.map((p) => {
                                    const equipo = equipoDeFila(p)
                                    return (
                                        <tr key={p.folio} className={p.vencido ? 'vencido' : undefined}>
                                            <td><Link to={`/prestamos/${p.folio}`}>{p.folio}</Link></td>
                                            <td>
                                                <strong>{equipo.nombre}</strong>
                                                <small>{equipo.activo}</small>
                                            </td>
                                            <td>
                                                <strong>{p.nombreEmpleado}</strong>
                                                <small>{p.nombreArea}</small>
                                            </td>
                                            <td>{fechaCorta(p.fechaPrestamo)}</td>
                                            <td>
                                                {fechaCorta(p.fechaDevolucionProyectada)}
                                                {p.vencido && (
                                                    <small className="stock-error">
                                                        {p.diasRetraso} {p.diasRetraso === 1 ? 'día' : 'días'} de retraso
                                                    </small>
                                                )}
                                            </td>
                                            <td>
                                                <span className={`badge ${p.vencido ? 'bad' : 'info'}`}>
                                                    {estadoVisible(p, ahora)}
                                                </span>
                                            </td>
                                        </tr>
                                    )
                                })}
                                {cargando && (
                                    <tr><td colSpan={6} className="muted center">Cargando préstamos…</td></tr>
                                )}
                                {!cargando && !error && visibles.length === 0 && (
                                    <tr>
                                        <td colSpan={6} className="muted center">
                                            {busqueda ? 'Ningún préstamo activo coincide con la búsqueda.' : 'No hay préstamos activos.'}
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