import { useEffect, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { Check, CheckCircle2, Circle, Pencil, Printer, X } from 'lucide-react'
import Layout from '../components/Layout.jsx'
import ModalFirma from '../components/ModalFirma.jsx'
import { useEmpleados } from '../hooks/useEmpleados.js'
import { entregarPrestamo, obtenerPrestamo, validarPrestamo } from '../api/prestamos.js'
import { aFecha } from '../utils/prestamos.js'
import { mensajeDeError } from '../utils/erroresPrestamo.js'

const DIA_MS = 86_400_000

const fechaCorta = (iso) =>
    iso ? aFecha(iso).toLocaleDateString('es-MX', { day: '2-digit', month: '2-digit', year: 'numeric' }) : '—'

const CONDICIONES = { BUENO: 'Buen estado', DANADO: 'Dañado' }

function etiquetaDevolucion(prestamo, hoy) {
    if (prestamo.estado === 'DEVUELTO') {
        return { texto: `Devuelto el ${fechaCorta(prestamo.fechaDevolucionReal)}`, tono: 'ok' }
    }
    const base = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate())
    const diff = Math.round((aFecha(prestamo.fechaDevolucionProyectada) - base) / DIA_MS)
    const fecha = fechaCorta(prestamo.fechaDevolucionProyectada)
    if (diff < 0) return { texto: `${fecha} · vencido hace ${Math.abs(diff)} d`, tono: 'bad' }
    if (diff === 0) return { texto: `${fecha} · vence hoy`, tono: 'warn' }
    return { texto: `${fecha} · en ${diff} ${diff === 1 ? 'día' : 'días'}`, tono: 'warn' }
}

export default function PrestamoDetalle() {
    const { folio } = useParams()
    const [searchParams, setSearchParams] = useSearchParams()
    const [ahora] = useState(() => new Date())
    const personal = useEmpleados()
    const [consulta, setConsulta] = useState({ folio: null, prestamo: null, error: null })
    const [errorAccion, setErrorAccion] = useState(null)
    const [verFirma, setVerFirma] = useState(false)
    const [enviando, setEnviando] = useState(false)

    const mostrarAvisoNuevo = searchParams.get('nuevo') === '1'

    useEffect(() => {
        const controller = new AbortController()
        obtenerPrestamo(folio, controller.signal)
            .then((prestamo) => setConsulta({ folio, prestamo, error: null }))
            .catch((err) => {
                if (err.name !== 'AbortError') {
                    setConsulta({ folio, prestamo: null, error: err })
                }
            })
        return () => controller.abort()
    }, [folio])

    const cargando = consulta.folio !== folio
    const prestamo = consulta.folio === folio ? consulta.prestamo : null
    const error = errorAccion ?? (consulta.folio === folio ? consulta.error : null)

    const buscarEmpleado = (id) => personal.empleados.find((e) => Number(e.id) === Number(id))
    const nombreEmpleado = (id) => buscarEmpleado(id)?.nombre ?? `Empleado #${id}`

    const cerrarAvisoNuevo = () => {
        const next = new URLSearchParams(searchParams)
        next.delete('nuevo')
        setSearchParams(next, { replace: true })
    }

    const handleValidar = async () => {
        setEnviando(true)
        setErrorAccion(null)
        try {
            const actualizado = await validarPrestamo(prestamo.folio)
            setConsulta({ folio, prestamo: actualizado, error: null })
        } catch (err) {
            setErrorAccion(err)
        } finally {
            setEnviando(false)
        }
    }

    const handleEntregar = async (dataUrl) => {
        setVerFirma(false)
        setEnviando(true)
        setErrorAccion(null)
        try {
            const firmaBase64 = dataUrl.includes(',') ? dataUrl.split(',')[1] : dataUrl
            const actualizado = await entregarPrestamo(prestamo.folio, firmaBase64)
            setConsulta({ folio, prestamo: actualizado, error: null })
        } catch (err) {
            setErrorAccion(err)
        } finally {
            setEnviando(false)
        }
    }

    const layout = {
        active: 'mantenimiento',
        crumbs: [
            { label: 'Mantenimiento', to: '/mantenimiento' },
            { label: 'Préstamos', to: '/prestamos/activos' },
            { label: folio },
        ],
        back: '/prestamos/activos',
        title: `Préstamo ${folio}`,
        subtitle: prestamo ? `Registrado el ${fechaCorta(prestamo.fechaPrestamo)}` : 'Detalle del préstamo de equipo',
        actions: prestamo && (
            <>
                <button type="button" className="btn" onClick={() => window.print()}>
                    <Printer size={16} /> Imprimir
                </button>
                {prestamo.estado === 'SOLICITADO' && (
                    <button type="button" className="btn soft" disabled={enviando} onClick={handleValidar}>
                        <Check size={16} /> {enviando ? 'Validando…' : 'Validar'}
                    </button>
                )}
                {prestamo.estado === 'VALIDADO' && (
                    <button type="button" className="btn primary" disabled={enviando} onClick={() => setVerFirma(true)}>
                        <Pencil size={16} /> {enviando ? 'Entregando…' : 'Firmar y entregar'}
                    </button>
                )}
                {prestamo.estado === 'ENTREGADO' && (
                    <Link to={`/prestamos/devolucion?folio=${encodeURIComponent(prestamo.folio)}`} className="btn primary">
                        <Check size={16} /> Marcar como devuelto
                    </Link>
                )}
            </>
        ),
    }

    if (cargando) {
        return (
            <Layout {...layout}>
                <section className="card">
                    <div className="form">
                        <p>Cargando información del préstamo…</p>
                    </div>
                </section>
            </Layout>
        )
    }

    if (!prestamo) {
        return (
            <Layout {...layout}>
                <section className="card">
                    <div className="form">
                        <p className="alert error" role="alert">
                            {mensajeDeError(error) || 'No se encontró el préstamo solicitado.'}
                        </p>
                        <div className="footbar-end">
                            <Link to="/prestamos/activos" className="btn">Volver al listado</Link>
                        </div>
                    </div>
                </section>
            </Layout>
        )
    }

    const solicitante = buscarEmpleado(prestamo.empleadoId)
    const devBadge = etiquetaDevolucion(prestamo, ahora)
    const enUso = prestamo.estado === 'ENTREGADO' || prestamo.estado === 'DEVUELTO'
    const devuelto = prestamo.estado === 'DEVUELTO'

    const pasos = [
        {
            titulo: 'Préstamo registrado',
            subtitulo: fechaCorta(prestamo.fechaPrestamo),
            completado: true,
        },
        {
            titulo: 'En uso por el solicitante',
            subtitulo: enUso ? `Entregado el ${fechaCorta(prestamo.fechaPrestamo)}` : 'Pendiente de entrega y firma',
            completado: enUso,
        },
        {
            titulo: 'Devolución',
            subtitulo: devuelto
                ? `Devuelto el ${fechaCorta(prestamo.fechaDevolucionReal)} · ${CONDICIONES[prestamo.condicionDevolucion] ?? prestamo.condicionDevolucion}`
                : `Programada para el ${fechaCorta(prestamo.fechaDevolucionProyectada)}`,
            completado: devuelto,
        },
    ]

    return (
        <Layout {...layout}>
            <div className="stack">
                {mostrarAvisoNuevo && (
                    <div className="alert success" role="status" style={{ justifyContent: 'space-between' }}>
                        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8 }}>
                            <CheckCircle2 size={16} aria-hidden="true" />
                            Préstamo registrado correctamente. Se notificó a {nombreEmpleado(prestamo.empleadoId)} la fecha de devolución.
                        </span>
                        <button
                            type="button"
                            onClick={cerrarAvisoNuevo}
                            aria-label="Cerrar aviso"
                            style={{ background: 'none', border: 0, cursor: 'pointer', color: 'inherit' }}
                        >
                            <X size={16} />
                        </button>
                    </div>
                )}

                {error && (
                    <p className="alert error" role="alert">
                        {mensajeDeError(error)}
                    </p>
                )}

                <div className="sg-grid">
                    <section className="card" aria-labelledby="titulo-equipo-prestado">
                        <div className="card-head">
                            <div>
                                <h2 id="titulo-equipo-prestado">Equipo prestado</h2>
                                <small>
                                    {prestamo.equipos?.length ?? 0}{' '}
                                    {(prestamo.equipos?.length ?? 0) === 1 ? 'equipo' : 'equipos'}
                                </small>
                            </div>
                        </div>
                        <div className="table-wrap">
                            <table className="table">
                                <thead>
                                    <tr>
                                        <th scope="col">Equipo</th>
                                        <th scope="col">No. Activo</th>
                                        <th scope="col">Estado</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {(prestamo.equipos ?? []).map((eq) => (
                                        <tr key={eq.idEquipo}>
                                            <td>
                                                <strong>{eq.nombre}</strong>
                                                {eq.categoria && <small>{eq.categoria}</small>}
                                            </td>
                                            <td className="muted">{eq.numeroActivo}</td>
                                            <td>
                                                <span className={`badge ${devuelto ? 'ok' : enUso ? 'info' : 'neutral'}`}>
                                                    • {devuelto ? 'Devuelto' : enUso ? 'En préstamo' : 'Por entregar'}
                                                </span>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    </section>

                    <aside className="stack">
                        <section className="card" aria-labelledby="titulo-resumen">
                            <div className="card-head">
                                <h2 id="titulo-resumen">Resumen</h2>
                            </div>
                            <dl className="resumen-lista" style={{ padding: '0 20px 16px' }}>
                                <div className="resumen-fila">
                                    <dt>Recibe</dt>
                                    <dd><strong>{nombreEmpleado(prestamo.empleadoId)}</strong></dd>
                                </div>
                                <div className="resumen-fila">
                                    <dt>Área</dt>
                                    <dd><strong>{solicitante?.area ?? `Área #${prestamo.areaId}`}</strong></dd>
                                </div>
                                <div className="resumen-fila">
                                    <dt>Autorizó</dt>
                                    <dd><strong>{nombreEmpleado(prestamo.autorizoId)}</strong></dd>
                                </div>
                                <div className="resumen-fila">
                                    <dt>Fecha de préstamo</dt>
                                    <dd><strong>{fechaCorta(prestamo.fechaPrestamo)}</strong></dd>
                                </div>
                                <div className="resumen-fila">
                                    <dt>Fecha de devolución</dt>
                                    <dd>
                                        <span className={`badge ${devBadge.tono}`}>• {devBadge.texto}</span>
                                    </dd>
                                </div>
                                {prestamo.observaciones && (
                                    <div className="resumen-fila">
                                        <dt>Observaciones</dt>
                                        <dd>{prestamo.observaciones}</dd>
                                    </div>
                                )}
                            </dl>
                        </section>

                        <section className="card" aria-labelledby="titulo-seguimiento">
                            <div className="card-head">
                                <h2 id="titulo-seguimiento">Seguimiento</h2>
                            </div>
                            <ol style={{ listStyle: 'none', margin: 0, padding: '8px 20px 20px', display: 'grid', gap: 14 }}>
                                {pasos.map((paso, idx) => (
                                    <li key={paso.titulo} style={{ display: 'flex', gap: 12, alignItems: 'flex-start', position: 'relative' }}>
                                        <span style={{ color: paso.completado ? '#1e3a8a' : '#d1d5db', marginTop: 2 }}>
                                            {paso.completado ? <CheckCircle2 size={20} /> : <Circle size={20} />}
                                        </span>
                                        <div>
                                            <strong style={{ display: 'block', color: paso.completado ? '#111827' : '#9ca3af' }}>
                                                {paso.titulo}
                                            </strong>
                                            <small className="muted">{paso.subtitulo}</small>
                                        </div>
                                        {idx < pasos.length - 1 && (
                                            <span
                                                aria-hidden="true"
                                                style={{
                                                    position: 'absolute',
                                                    left: 9,
                                                    top: 24,
                                                    bottom: -12,
                                                    width: 2,
                                                    background: paso.completado ? '#1e3a8a' : '#e5e7eb',
                                                }}
                                            />
                                        )}
                                    </li>
                                ))}
                            </ol>
                        </section>
                    </aside>
                </div>
            </div>

            {verFirma && (
                <ModalFirma
                    nombre={nombreEmpleado(prestamo.empleadoId)}
                    onGuardar={handleEntregar}
                    onCerrar={() => setVerFirma(false)}
                />
            )}
        </Layout>
    )
}