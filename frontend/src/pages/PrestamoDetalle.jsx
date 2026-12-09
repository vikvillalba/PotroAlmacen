import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Check, Pencil, Printer } from 'lucide-react'
import Layout from '../components/Layout.jsx'
import ModalFirma from '../components/ModalFirma.jsx'
import { useEmpleados } from '../hooks/useEmpleados.js'
import { entregarPrestamo, obtenerPrestamo, validarPrestamo } from '../api/prestamos.js'
import { aFecha } from '../utils/prestamos.js'
import { mensajeDeError } from '../utils/erroresPrestamo.js'

const fechaCorta = (iso) =>
    iso ? aFecha(iso).toLocaleDateString('es-MX', { day: '2-digit', month: '2-digit', year: 'numeric' }) : '—'

const ESTADOS = { SOLICITADO: 'Solicitado', VALIDADO: 'Validado', ENTREGADO: 'Entregado', DEVUELTO: 'Devuelto' }
const CONDICIONES = { BUENO: 'Buen estado', DANADO: 'Dañado' }

export default function PrestamoDetalle() {
    const { folio } = useParams()
    const personal = useEmpleados()
    const [consulta, setConsulta] = useState({ folio: null, prestamo: null, error: null })
    const [errorAccion, setErrorAccion] = useState(null)
    const [verFirma, setVerFirma] = useState(false)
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

    const nombreEmpleado = (id) => {
        const encontrado = personal.empleados.find((e) => Number(e.id) === Number(id))
        return encontrado ? encontrado.nombre : `Empleado #${id}`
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
            { label: 'Préstamos', to: '/prestamos' },
            { label: folio },
        ],
        back: '/prestamos',
        title: `Préstamo ${folio}`,
        subtitle: 'Detalle, entrega y comprobante de préstamo de equipo.',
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
                            <Link to="/prestamos" className="btn">Volver al listado</Link>
                        </div>
                    </div>
                </section>
            </Layout>
        )
    }

    const puedeEntregar = prestamo.estado === 'SOLICITADO' || prestamo.estado === 'VALIDADO'

    return (
        <Layout {...layout}>
            <div className="stack">
                {error && (
                    <p className="alert error" role="alert">
                        {mensajeDeError(error)}
                    </p>
                )}

                <section className="card">
                    <div className="card-head split">
                        <div>
                            <h2>Folio {prestamo.folio}</h2>
                            <small>Estado: {ESTADOS[prestamo.estado] ?? prestamo.estado}</small>
                        </div>
                        <div className="footbar-end">
                            {prestamo.estado === 'SOLICITADO' && (
                                <button
                                    type="button"
                                    className="btn soft"
                                    disabled={enviando}
                                    onClick={handleValidar}
                                >
                                    <Check size={16} /> {enviando ? 'Validando…' : 'Validar'}
                                </button>
                            )}

                            {prestamo.estado === 'VALIDADO' && (
                                <button
                                    type="button"
                                    className="btn primary"
                                    disabled={enviando}
                                    onClick={() => setVerFirma(true)}
                                >
                                    <Pencil size={16} /> {enviando ? 'Entregando…' : 'Firmar y entregar'}
                                </button>
                            )}

                            {!puedeEntregar && (
                                <button type="button" className="btn" onClick={() => window.print()}>
                                    <Printer size={16} /> Imprimir comprobante
                                </button>
                            )}
                        </div>
                    </div>

                    <dl className="resumen-lista">
                        <div className="resumen-fila">
                            <dt>Solicitante</dt>
                            <dd>{nombreEmpleado(prestamo.empleadoId)}</dd>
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
                            <dt>Devolución proyectada</dt>
                            <dd>{fechaCorta(prestamo.fechaDevolucionProyectada)}</dd>
                        </div>
                        {prestamo.fechaDevolucionReal && (
                            <div className="resumen-fila">
                                <dt>Devolución real</dt>
                                <dd>{fechaCorta(prestamo.fechaDevolucionReal)}</dd>
                            </div>
                        )}
                        {prestamo.condicionDevolucion && (
                            <div className="resumen-fila">
                                <dt>Condición de devolución</dt>
                                <dd>{CONDICIONES[prestamo.condicionDevolucion] ?? prestamo.condicionDevolucion}</dd>
                            </div>
                        )}
                        {prestamo.observaciones && (
                            <div className="resumen-fila">
                                <dt>Observaciones</dt>
                                <dd>{prestamo.observaciones}</dd>
                            </div>
                        )}
                    </dl>
                </section>

                <section className="card">
                    <div className="card-head">
                        <h2>Equipos incluidos</h2>
                        <small>{prestamo.equipos?.length ?? 0} equipo(s)</small>
                    </div>
                    <div className="table-wrap">
                        <table className="table">
                            <thead>
                                <tr>
                                    <th scope="col">No. Activo</th>
                                    <th scope="col">Equipo</th>
                                </tr>
                            </thead>
                            <tbody>
                                {(prestamo.equipos ?? []).map((eq) => (
                                    <tr key={eq.idEquipo}>
                                        <td className="muted">{eq.numeroActivo}</td>
                                        <td><strong>{eq.nombre}</strong></td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </section>

                <div className="footbar-end">
                    <Link to="/prestamos" className="btn">Volver a préstamos</Link>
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