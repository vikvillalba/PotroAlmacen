import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { Check, CheckCircle2, Pencil, Printer, X } from 'lucide-react'
import Layout from '../components/Layout.jsx'
import Modal from '../components/Modal.jsx'
import ModalFirma from '../components/ModalFirma.jsx'
import { useEmpleados } from '../hooks/useEmpleados.js'
import { devolverPrestamo, entregarPrestamo, obtenerPrestamo, validarPrestamo } from '../api/prestamos.js'
import { aFecha, estadoVisible } from '../utils/prestamos.js'
import { mensajeDeError } from '../utils/erroresPrestamo.js'

const DIA_MS = 86_400_000
const CONDICION = { BUENO: 'Buen estado', DANADO: 'Con daños' }

const fechaCorta = (iso) =>
    iso ? aFecha(iso).toLocaleDateString('es-MX', { day: '2-digit', month: '2-digit', year: 'numeric' }) : '—'

const BADGE = { 'En préstamo': 'info', 'Con retraso': 'bad', Devuelto: 'ok', 'Por entregar': 'neutral' }

const plural = (n, singular, pluralTexto) => `${n} ${n === 1 ? singular : pluralTexto}`

function diasParaDevolver(prestamo, hoy) {
    const inicio = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate())
    return Math.round((aFecha(prestamo.fechaDevolucionProyectada) - inicio) / DIA_MS)
}

/** Pasos del seguimiento según el estado del préstamo. */
function pasosDeSeguimiento(p) {
    const validado = p.estado !== 'SOLICITADO'
    const entregado = p.estado === 'ENTREGADO' || p.estado === 'DEVUELTO'
    const devuelto = p.estado === 'DEVUELTO'
    return [
        { titulo: 'Préstamo registrado', detalle: fechaCorta(p.fechaPrestamo), hecho: true },
        { titulo: 'Validado', detalle: validado ? 'Solicitud validada' : 'Pendiente de validar', hecho: validado },
        {
            titulo: 'En uso por el solicitante',
            detalle: entregado ? 'Equipo entregado con firma' : 'Pendiente de entrega',
            hecho: entregado,
        },
        {
            titulo: 'Devolución',
            detalle: devuelto
                ? `Devuelto el ${fechaCorta(p.fechaDevolucionReal)}`
                : `Programada para el ${fechaCorta(p.fechaDevolucionProyectada)}`,
            hecho: devuelto,
        },
    ]
}

export default function PrestamoDetalle() {
    const { folio } = useParams()
    const { state } = useLocation()
    const personal = useEmpleados()
    const [ahora] = useState(() => new Date())
    const [consulta, setConsulta] = useState({ folio: null, prestamo: null, error: null })
    const [errorAccion, setErrorAccion] = useState(null)
    const [avisoVisible, setAvisoVisible] = useState(Boolean(state?.creado))
    const [verFirma, setVerFirma] = useState(false)
    const [verDevolucion, setVerDevolucion] = useState(false)
    const [hayDanos, setHayDanos] = useState(false)
    const [enviando, setEnviando] = useState(false)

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

    const empleado = (id) => personal.empleados.find((e) => Number(e.id) === Number(id))
    const nombreEmpleado = (id) => empleado(id)?.nombre ?? `Empleado #${id}`

    const actualizar = (actualizado) => setConsulta({ folio, prestamo: actualizado, error: null })

    const ejecutar = async (accion) => {
        setEnviando(true)
        setErrorAccion(null)
        try {
            actualizar(await accion())
            return true
        } catch (err) {
            setErrorAccion(err)
            return false
        } finally {
            setEnviando(false)
        }
    }

    const handleValidar = () => ejecutar(() => validarPrestamo(prestamo.folio))

    const handleEntregar = (dataUrl) => {
        setVerFirma(false)
        const firmaBase64 = dataUrl.includes(',') ? dataUrl.split(',')[1] : dataUrl
        return ejecutar(() => entregarPrestamo(prestamo.folio, firmaBase64))
    }

    const abrirDevolucion = () => {
        setHayDanos(false)
        setErrorAccion(null)
        setVerDevolucion(true)
    }

    const handleDevolver = async () => {
        if (await ejecutar(() => devolverPrestamo(prestamo.folio, hayDanos ? 'DANADO' : 'BUENO'))) {
            setVerDevolucion(false)
        }
    }

    const layoutBase = {
        active: 'mantenimiento',
        crumbs: [
            { label: 'Mantenimiento', to: '/mantenimiento' },
            { label: 'Préstamos', to: '/prestamos' },
            { label: folio },
        ],
        back: '/prestamos',
        title: `Préstamo ${folio}`,
    }

    if (cargando) {
        return (
            <Layout {...layoutBase} subtitle="Cargando información del préstamo…">
                <section className="card"><div className="form"><p className="muted">Cargando…</p></div></section>
            </Layout>
        )
    }

    if (!prestamo) {
        return (
            <Layout {...layoutBase} subtitle="No se pudo abrir el préstamo.">
                <section className="card">
                    <div className="form">
                        <p className="alert error" role="alert">
                            {mensajeDeError(error) || 'No se encontró el préstamo solicitado.'}
                        </p>
                        <div className="footbar-end">
                            <Link to="/prestamos" className="btn">Volver al listado</Link>
                        </div>
                    </div>
                </section>
            </Layout>
        )
    }

    const solicitante = empleado(prestamo.empleadoId)
    const estado = estadoVisible(prestamo, ahora)
    const dias = diasParaDevolver(prestamo, ahora)
    const equipos = prestamo.equipos ?? []
    const puedeImprimir = prestamo.estado === 'ENTREGADO' || prestamo.estado === 'DEVUELTO'

    let badgeDevolucion
    if (prestamo.estado === 'DEVUELTO') {
        badgeDevolucion = { clase: 'ok', texto: `${fechaCorta(prestamo.fechaDevolucionReal)} · devuelto` }
    } else {
        const fecha = fechaCorta(prestamo.fechaDevolucionProyectada)
        if (dias < 0) badgeDevolucion = { clase: 'bad', texto: `${fecha} · hace ${plural(-dias, 'día', 'días')}` }
        else if (dias === 0) badgeDevolucion = { clase: 'warn', texto: `${fecha} · hoy` }
        else badgeDevolucion = { clase: 'warn', texto: `${fecha} · en ${plural(dias, 'día', 'días')}` }
    }

    const acciones = (
        <>
            {puedeImprimir && (
                <button type="button" className="btn" onClick={() => window.print()}>
                    <Printer size={16} /> Imprimir
                </button>
            )}
            {prestamo.estado === 'SOLICITADO' && (
                <button type="button" className="btn primary" disabled={enviando} onClick={handleValidar}>
                    <Check size={16} /> {enviando ? 'Validando…' : 'Validar'}
                </button>
            )}
            {prestamo.estado === 'VALIDADO' && (
                <button type="button" className="btn primary" disabled={enviando} onClick={() => setVerFirma(true)}>
                    <Pencil size={16} /> {enviando ? 'Entregando…' : 'Firmar y entregar'}
                </button>
            )}
            {prestamo.estado === 'ENTREGADO' && (
                <button type="button" className="btn primary" disabled={enviando} onClick={abrirDevolucion}>
                    <Check size={16} /> Marcar como devuelto
                </button>
            )}
        </>
    )

    return (
        <Layout
            {...layoutBase}
            subtitle={`Registrado el ${fechaCorta(prestamo.fechaPrestamo)}`}
            actions={acciones}
        >
            <div className="stack">
                {avisoVisible && (
                    <p className="alert success aviso-cierre" role="status">
                        <CheckCircle2 size={16} aria-hidden="true" />
                        <span className="grow">Préstamo registrado correctamente.</span>
                        <button
                            type="button"
                            className="icon-btn"
                            aria-label="Cerrar aviso"
                            onClick={() => setAvisoVisible(false)}
                        >
                            <X size={14} />
                        </button>
                    </p>
                )}
                {error && !verDevolucion && (
                    <p className="alert error" role="alert">{mensajeDeError(error)}</p>
                )}

                <div className="sg-grid">
                    <section className="card" aria-labelledby="titulo-equipos">
                        <div className="card-head">
                            <h2 id="titulo-equipos">Equipo prestado</h2>
                            <small>{plural(equipos.length, 'equipo', 'equipos')}</small>
                        </div>
                        <div className="table-wrap">
                            <table className="table">
                                <thead>
                                    <tr>
                                        <th scope="col">Equipo</th>
                                        <th scope="col">No. activo</th>
                                        <th scope="col">Estado</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {equipos.map((eq) => (
                                        <tr key={eq.idEquipo}>
                                            <td><strong>{eq.nombre}</strong></td>
                                            <td>{eq.numeroActivo}</td>
                                            <td><span className={`badge ${BADGE[estado]}`}>{estado}</span></td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    </section>

                    <aside className="stack" aria-label="Resumen y seguimiento">
                        <section className="card" aria-labelledby="titulo-resumen">
                            <div className="card-head"><h2 id="titulo-resumen">Resumen</h2></div>
                            <dl className="resumen-lista">
                                <div className="resumen-fila">
                                    <dt>Recibe</dt>
                                    <dd>{nombreEmpleado(prestamo.empleadoId)}</dd>
                                </div>
                                <div className="resumen-fila">
                                    <dt>Área</dt>
                                    <dd>{solicitante?.area ?? `Área #${prestamo.areaId}`}</dd>
                                </div>
                                <div className="resumen-fila">
                                    <dt>Autorizó</dt>
                                    <dd>{nombreEmpleado(prestamo.autorizoId)}</dd>
                                </div>
                                <div className="resumen-fila">
                                    <dt>Fecha de préstamo</dt>
                                    <dd>{fechaCorta(prestamo.fechaPrestamo)}</dd>
                                </div>
                                <div className="resumen-fila">
                                    <dt>Fecha de devolución</dt>
                                    <dd><span className={`badge ${badgeDevolucion.clase}`}>{badgeDevolucion.texto}</span></dd>
                                </div>
                                {prestamo.observaciones && (
                                    <div className="resumen-fila">
                                        <dt>Observaciones</dt>
                                        <dd>{prestamo.observaciones}</dd>
                                    </div>
                                )}
                                {prestamo.condicionDevolucion && (
                                    <div className="resumen-fila">
                                        <dt>Al devolver</dt>
                                        <dd>{CONDICION[prestamo.condicionDevolucion] ?? prestamo.condicionDevolucion}</dd>
                                    </div>
                                )}
                            </dl>
                        </section>

                        <section className="card" aria-labelledby="titulo-seguimiento">
                            <div className="card-head"><h2 id="titulo-seguimiento">Seguimiento</h2></div>
                            <ol className="seguimiento">
                                {pasosDeSeguimiento(prestamo).map((paso) => (
                                    <li key={paso.titulo} className={paso.hecho ? 'hecho' : undefined}>
                                        <span className="seguimiento-punto" aria-hidden="true">
                                            {paso.hecho && <Check size={14} />}
                                        </span>
                                        <span>
                                            <strong>{paso.titulo}</strong>
                                            <small>{paso.detalle}</small>
                                        </span>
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

            {verDevolucion && (
                <Modal
                    titulo="Marcar como devuelto"
                    subtitulo={`Folio ${prestamo.folio} · ${nombreEmpleado(prestamo.empleadoId)}`}
                    onCerrar={() => setVerDevolucion(false)}
                    pie={
                        <div className="modal-actions">
                            <button type="button" className="btn" onClick={() => setVerDevolucion(false)}>
                                Cancelar
                            </button>
                            <button type="button" className="btn primary" disabled={enviando} onClick={handleDevolver}>
                                <Check size={16} /> {enviando ? 'Registrando…' : 'Confirmar devolución'}
                            </button>
                        </div>
                    }
                >
                    <div className="form">
                        {error && <p className="alert error" role="alert">{mensajeDeError(error)}</p>}

                        <div className="field">
                            <span>
                                Se devolverán {plural(equipos.length, 'equipo', 'equipos')} a la vez
                            </span>
                            <ul className="devolucion-equipos">
                                {equipos.map((eq) => (
                                    <li key={eq.idEquipo}>
                                        <strong>{eq.nombre}</strong>
                                        <small>{eq.numeroActivo}</small>
                                    </li>
                                ))}
                            </ul>
                        </div>

                        <label className="check">
                            <input type="checkbox" checked={hayDanos} onChange={(e) => setHayDanos(e.target.checked)} />
                            <span>Algún equipo regresó con daños</span>
                        </label>
                    </div>
                </Modal>
            )}
        </Layout>
    )
}