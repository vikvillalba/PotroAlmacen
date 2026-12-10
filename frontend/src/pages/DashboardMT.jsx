import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
    AlertTriangle, ArrowRight, ChevronRight, Clock, Layers, Plus, RotateCcw, Truck, Wrench,
} from 'lucide-react'
import Layout from '../components/Layout.jsx'
import { usePrestamos } from '../hooks/usePrestamos.js'
import { aFecha, equipoDeFila, estadoVisible, resumenPrestamos } from '../utils/prestamos.js'
import { fechaLarga } from '../utils/fechas.js'


const CAMPUS = 'Campus Nainari'
const RECIENTES = 5

const BADGE = { 'En préstamo': 'info', 'Con retraso': 'bad', Devuelto: 'ok', 'Por entregar': 'neutral' }

const MODULOS = [
    { title: 'Préstamo de equipo', sub: 'Salida temporal de herramienta', icon: Wrench, to: '/prestamos/nuevo' },
    { title: 'Devoluciones', sub: 'Recibir equipo prestado', icon: RotateCcw, to: '/prestamos' },
    { title: 'Entregar material', sub: 'Material de consumo para áreas', icon: Truck, to: '/entregas/nueva' },
    { title: 'Equipos', sub: 'Catálogo de activos', icon: Layers },
]

const fechaCorta = (iso) =>
    aFecha(iso).toLocaleDateString('es-MX', { day: '2-digit', month: '2-digit', year: 'numeric' })

export default function DashboardMT() {
    const [ahora] = useState(() => new Date())
    const { prestamos, cargando, error } = usePrestamos()
    const navigate = useNavigate()
    const resumen = resumenPrestamos(prestamos, ahora)
    const valor = (n) => (cargando || error ? '—' : n)
    const mesAnterior = new Date(ahora.getFullYear(), ahora.getMonth() - 1, 1).toLocaleDateString('es-MX', {
        month: 'long',
    })

    const stats = [
        {
            label: 'Préstamos activos',
            value: valor(resumen.activos),
            note: 'Equipo fuera del almacén',
            noteClass: 'muted',
            icon: Wrench,
            tone: 'blue',
        },
        {
            label: 'Préstamos retrasados',
            value: valor(resumen.retrasados),
            note: 'Sin devolución registrada',
            noteClass: resumen.retrasados > 0 ? 'red' : 'muted',
            icon: AlertTriangle,
            tone: 'red',
        },
        {
            label: 'Por devolver hoy',
            value: valor(resumen.porDevolverHoy),
            note: resumen.porDevolverHoy > 0 ? 'Vencen hoy' : 'Nada pendiente hoy',
            noteClass: resumen.porDevolverHoy > 0 ? 'red' : 'muted',
            icon: Clock,
            tone: 'red',
        },
        {
            label: 'Entregas del mes',
            value: valor(resumen.entregasMes),
            note:
                resumen.variacionMes === null
                    ? `Sin datos de ${mesAnterior}`
                    : `${resumen.variacionMes > 0 ? '+' : ''}${resumen.variacionMes} % vs. ${mesAnterior}`,
            noteClass: resumen.variacionMes === null ? 'muted' : resumen.variacionMes >= 0 ? 'green' : 'red',
            icon: Truck,
            tone: 'green',
        },
    ]

    const recientes = [...prestamos]
        .sort((a, b) => b.fechaPrestamo.localeCompare(a.fechaPrestamo) || b.folio.localeCompare(a.folio))
        .slice(0, RECIENTES)

    return (
        <Layout
            active="mantenimiento"
            crumbs={[{ label: 'Mantenimiento' }, { label: 'Inicio' }]}
            title="Panel de Mantenimiento"
            subtitle={`${fechaLarga(ahora)} · ${CAMPUS}`}
            actions={
                <>
                    <Link to="/entregas/nueva" className="btn">
                        <Truck size={16} /> Entregar material
                    </Link>
                    <Link to="/prestamos/nuevo" className="btn primary">
                        <Plus size={16} /> Nuevo préstamo
                    </Link>
                </>
            }
        >
            {error && (
                <p className="alert error" role="alert">
                    {error.mensaje}
                </p>
            )}

            <section className="stats s4" aria-label="Resumen de préstamos">
                {stats.map(({ label, value, note, noteClass, icon: Icon, tone }) => (
                    <div className="card stat" key={label}>
                        <span className="stat-top">
                            <span className="label">{label}</span>
                            <span className={`chip-icon ${tone}`} aria-hidden="true">
                                <Icon size={18} />
                            </span>
                        </span>
                        <span className="stat-value">{value}</span>
                        <small className={noteClass}>{note}</small>
                    </div>
                ))}
            </section>

            <div className="sg-grid">
                <section className="card" aria-labelledby="titulo-prestamos">
                    <div className="card-head split">
                        <div>
                            <h2 id="titulo-prestamos">Préstamos de equipo</h2>
                            <small>Movimientos recientes</small>
                        </div>
                        <Link to="/prestamos" className="link-more">
                            Ver todos <ArrowRight size={16} aria-hidden="true" />
                        </Link>
                    </div>
                    <div className="table-wrap">
                        <table className="table">
                            <thead>
                                <tr>
                                    <th scope="col">Equipo</th>
                                    <th scope="col">Solicitante</th>
                                    <th scope="col">Devolución</th>
                                    <th scope="col">Estado</th>
                                </tr>
                            </thead>
                            <tbody>
                                {recientes.map((p) => {
                                    const equipo = equipoDeFila(p)
                                    const estado = estadoVisible(p, ahora)
                                    const abrir = () => navigate(`/prestamos/${p.folio}`)
                                    return (
                                        <tr
                                            key={p.folio}
                                            className={`pick ${estado === 'Con retraso' ? 'vencido' : ''}`}
                                            tabIndex={0}
                                            onClick={abrir}
                                            onKeyDown={(e) => e.key === 'Enter' && abrir()}
                                        >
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
                                                <span className={`badge ${BADGE[estado]}`}>{estado}</span>
                                            </td>
                                        </tr>
                                    )
                                })}
                                {cargando && (
                                    <tr>
                                        <td colSpan={4} className="muted center">Cargando préstamos…</td>
                                    </tr>
                                )}
                                {!cargando && !error && recientes.length === 0 && (
                                    <tr>
                                        <td colSpan={4} className="muted center">Aún no hay préstamos registrados.</td>
                                    </tr>
                                )}
                            </tbody>
                        </table>
                    </div>
                </section>

                <aside className="stack" aria-label="Módulos">
                    <section className="card">
                        <h2 className="panel-title">Módulos</h2>
                        <ul className="modulos">
                            {MODULOS.map(({ title, sub, icon: Icon, to }) => {
                                const Tag = to ? Link : 'button'
                                return (
                                    <li key={title}>
                                        <Tag className="modulo" {...(to ? { to } : { type: 'button' })}>
                                            <span className="chip-icon blue lg" aria-hidden="true">
                                                <Icon size={18} />
                                            </span>
                                            <span className="grow">
                                                <strong>{title}</strong>
                                                <small>{sub}</small>
                                            </span>
                                            <ChevronRight size={16} color="#9ca3af" aria-hidden="true" />
                                        </Tag>
                                    </li>
                                )
                            })}
                        </ul>
                    </section>
                </aside>
            </div>
        </Layout>
    )
}