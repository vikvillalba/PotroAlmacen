import { useEffect, useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { Check, ChevronDown, Pencil } from 'lucide-react'
import Layout from '../components/Layout.jsx'
import PieAcciones from '../components/PieAcciones.jsx'
import SelectorEquipos from '../components/SelectorEquipos.jsx'
import ModalFirma from '../components/ModalFirma.jsx'
import { listarEmpleadosAlmacen } from '../api/empleados.js'
import { entregarPrestamo, solicitarPrestamo, validarPrestamo } from '../api/prestamos.js'
import { CAMPUS_USUARIO } from '../utils/campus.js'
import { aFecha } from '../utils/prestamos.js'
import { mensajeDeError } from '../utils/erroresPrestamo.js'

const DIAS_PRESTAMO_PREDETERMINADO = 7
const OBSERVACIONES_MAXIMO = 500

const aIso = (fecha) =>
    `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}-${String(fecha.getDate()).padStart(2, '0')}`

const desdeHoy = (dias) => {
    const fecha = new Date()
    fecha.setDate(fecha.getDate() + dias)
    return aIso(fecha)
}

const diasEntre = (inicio, fin) =>
    inicio && fin ? Math.round((aFecha(fin) - aFecha(inicio)) / 86_400_000) : null

const plural = (n, singular, plural) => `${n} ${n === 1 ? singular : plural}`

const textoDeError = (error) => error?.mensaje ?? error?.message ?? null

export default function PrestamoEquipo() {
    const { state } = useLocation()
    const solicitante = state?.solicitante

    const [equipos, setEquipos] = useState([])
    const [autorizadores, setAutorizadores] = useState([])
    const [cargandoAutorizadores, setCargandoAutorizadores] = useState(true)
    const [errorPersonal, setErrorPersonal] = useState(null)
    const [autorizoId, setAutorizoId] = useState('')
    const [fechaPrestamo, setFechaPrestamo] = useState(() => desdeHoy(0))
    const [fechaDevolucion, setFechaDevolucion] = useState(() => desdeHoy(DIAS_PRESTAMO_PREDETERMINADO))
    const [observaciones, setObservaciones] = useState('')
    const [firma, setFirma] = useState(null)
    const [verFirma, setVerFirma] = useState(false)
    const [errores, setErrores] = useState({})
    const [errorApi, setErrorApi] = useState(null)
    const [enviando, setEnviando] = useState(false)
    const [creado, setCreado] = useState(null)

    useEffect(() => {
        listarEmpleadosAlmacen()
            .then((lista) => {
                setAutorizadores(lista)
                if (lista.length > 0) {
                    setAutorizoId(String(lista[0].id))
                }
            })
            .catch((e) => setErrorPersonal(textoDeError(e)))
            .finally(() => setCargandoAutorizadores(false))
    }, [])

    if (!solicitante) return <Navigate to="/prestamos/nuevo" replace />

    const estadoPrevio = { solicitante }
    const dias = diasEntre(fechaPrestamo, fechaDevolucion)

    const validar = () => {
        const e = {}
        if (equipos.length === 0) e.equipos = 'Agrega al menos un equipo al préstamo.'
        if (!autorizoId) e.autorizo = 'Selecciona quién autoriza.'
        if (!firma) e.firma = 'La firma del solicitante es obligatoria para realizar el préstamo.'
        if (!fechaPrestamo) e.fechaPrestamo = 'Indica la fecha del préstamo.'
        if (!fechaDevolucion) e.fechaDevolucion = 'Indica la fecha de devolución.'
        else if (fechaPrestamo && fechaDevolucion < fechaPrestamo) {
            e.fechaDevolucion = 'No puede ser anterior a la fecha del préstamo.'
        }
        return e
    }

    const cambiarEquipos = (nuevos) => {
        setEquipos(nuevos)
        setErrores((e) => ({ ...e, equipos: undefined }))
    }

    const cambiar = (setter, campo) => (valor) => {
        setter(valor)
        setErrores((e) => ({ ...e, [campo]: undefined }))
    }

    const guardarFirma = (dataUrl) => {
        setFirma(dataUrl)
        setVerFirma(false)
        setErrores((e) => ({ ...e, firma: undefined }))
    }

    const enviar = async (evento) => {
        evento.preventDefault()
        const encontrados = validar()
        setErrores(encontrados)
        setErrorApi(null)
        if (Object.values(encontrados).some(Boolean)) return

        setEnviando(true)
        try {
            const solicitado = await solicitarPrestamo({
                empleadoId: Number(solicitante.id),
                autorizoId: Number(autorizoId),
                areaId: Number(solicitante.idArea),
                fechaPrestamo,
                fechaDevolucionProyectada: fechaDevolucion,
                observaciones: observaciones.trim() || null,
                equipos: equipos.map((e) => ({ idEquipo: e.id })),
            })

            await validarPrestamo(solicitado.folio)

            const firmaBase64 = firma.includes(',') ? firma.split(',')[1] : firma
            const entregado = await entregarPrestamo(solicitado.folio, firmaBase64)

            setCreado(entregado)
        } catch (error) {
            setErrorApi(error)
        } finally {
            setEnviando(false)
        }
    }

    const layout = {
        active: 'mantenimiento',
        crumbs: [{ label: 'Mantenimiento', to: '/mantenimiento' }, { label: 'Préstamo de equipo' }],
        back: '/prestamos/nuevo',
        backState: estadoPrevio,
        title: 'Préstamo de equipo',
        subtitle: 'Registra la salida temporal de equipo y su fecha de devolución.',
    }

    if (creado) {
        return (
            <Layout {...layout}>
                <section className="card">
                    <div className="form">
                        <p className="alert success" role="status">
                            <Check size={16} aria-hidden="true" /> Préstamo registrado y entregado.
                        </p>
                        <p>
                            Folio: <strong>{creado.folio}</strong>
                            <small>
                                {plural(creado.equipos.length, 'equipo', 'equipos')} · devolución proyectada el{' '}
                                {aFecha(creado.fechaDevolucionProyectada).toLocaleDateString('es-MX')}
                            </small>
                        </p>
                        <div className="footbar-end">
                            <Link to="/prestamos/nuevo" className="btn">Registrar otro préstamo</Link>
                            <Link to="/mantenimiento" className="btn primary">Volver al panel</Link>
                        </div>
                    </div>
                </section>
            </Layout>
        )
    }

    return (
        <Layout {...layout}>
            <form className="stack" onSubmit={enviar} noValidate>
                {errorPersonal && <p className="alert error" role="alert">{errorPersonal}</p>}
                {errorApi && <p className="alert error" role="alert">{mensajeDeError(errorApi)}</p>}

                <div className="sg-grid prestamo-grid">
                    <div className="stack">
                        <SelectorEquipos campus={CAMPUS_USUARIO} seleccionados={equipos} onCambio={cambiarEquipos} />
                        {errores.equipos && <small className="field-error" role="alert">{errores.equipos}</small>}
                    </div>

                    <section className="card" aria-labelledby="titulo-datos">
                        <div className="card-head">
                            <h2 id="titulo-datos">Datos del préstamo</h2>
                            <small>Responsable y fechas</small>
                        </div>
                        <div className="form">
                            <div className="field">
                                <span>Solicitante</span>
                                <span className="input">
                                    <span className="grow">{solicitante.nombre}</span>
                                    <Link to="/prestamos/nuevo" state={estadoPrevio} className="btn-link">
                                        Cambiar
                                    </Link>
                                </span>
                                <small>Área: {solicitante.area}</small>
                            </div>

                            <div className="field">
                                <label htmlFor="folio">No. de solicitud</label>
                                <span className="input">
                                    <input id="folio" type="text" value="" placeholder="Se asigna al registrar" disabled readOnly />
                                </span>
                            </div>

                            <div className={`field${errores.autorizo ? ' invalid' : ''}`}>
                                <label htmlFor="autorizo">Autorizó</label>
                                <span className="input select">
                                    <select
                                        id="autorizo"
                                        value={autorizoId}
                                        onChange={(e) => cambiar(setAutorizoId, 'autorizo')(e.target.value)}
                                        disabled={cargandoAutorizadores || autorizadores.length === 0}
                                        aria-invalid={errores.autorizo ? true : undefined}
                                    >
                                        {cargandoAutorizadores && (
                                            <option value="">Cargando personal de almacén…</option>
                                        )}
                                        {!cargandoAutorizadores && autorizadores.length === 0 && (
                                            <option value="">Sin personal de almacén disponible</option>
                                        )}
                                        {autorizadores.map((e) => (
                                            <option key={e.id} value={e.id}>
                                                {e.nombre} {e.puesto ? `(${e.puesto})` : ''}
                                            </option>
                                        ))}
                                    </select>
                                    <ChevronDown size={16} color="#6b7280" aria-hidden="true" />
                                </span>
                                {errores.autorizo && <small className="field-error" role="alert">{errores.autorizo}</small>}
                            </div>

                            <div className="row2">
                                <div className={`field${errores.fechaPrestamo ? ' invalid' : ''}`}>
                                    <label htmlFor="fecha-prestamo">Fecha de préstamo</label>
                                    <span className="input">
                                        <input
                                            id="fecha-prestamo"
                                            type="date"
                                            value={fechaPrestamo}
                                            onChange={(e) => cambiar(setFechaPrestamo, 'fechaPrestamo')(e.target.value)}
                                        />
                                    </span>
                                    {errores.fechaPrestamo && (
                                        <small className="field-error" role="alert">{errores.fechaPrestamo}</small>
                                    )}
                                </div>
                                <div className={`field${errores.fechaDevolucion ? ' invalid' : ''}`}>
                                    <label htmlFor="fecha-devolucion">Devolución</label>
                                    <span className="input">
                                        <input
                                            id="fecha-devolucion"
                                            type="date"
                                            min={fechaPrestamo || undefined}
                                            value={fechaDevolucion}
                                            onChange={(e) => cambiar(setFechaDevolucion, 'fechaDevolucion')(e.target.value)}
                                        />
                                    </span>
                                    {errores.fechaDevolucion && (
                                        <small className="field-error" role="alert">{errores.fechaDevolucion}</small>
                                    )}
                                </div>
                            </div>

                            <div className="field">
                                <label htmlFor="observaciones">Observaciones</label>
                                <span className="input">
                                    <textarea
                                        id="observaciones"
                                        rows={4}
                                        maxLength={OBSERVACIONES_MAXIMO}
                                        placeholder="Estado del equipo al momento de la entrega…"
                                        value={observaciones}
                                        onChange={(e) => setObservaciones(e.target.value)}
                                    />
                                </span>
                            </div>

                            <div className={`field${errores.firma ? ' invalid' : ''}`}>
                                <span>Firma del solicitante</span>
                                <div className="firma-campo">
                                    {firma && <img className="firma-vista" src={firma} alt="Firma del solicitante" />}
                                    <button type="button" className="btn soft" onClick={() => setVerFirma(true)}>
                                        <Pencil size={16} /> {firma ? 'Cambiar firma' : 'Agregar firma'}
                                    </button>
                                </div>
                                {errores.firma && <small className="field-error" role="alert">{errores.firma}</small>}
                            </div>
                        </div>
                    </section>
                </div>

                <PieAcciones volver="/prestamos/nuevo" estadoVolver={estadoPrevio}>
                    <small role="status">
                        {plural(equipos.length, 'equipo', 'equipos')}
                        {dias !== null && dias >= 0 && ` · devolución en ${plural(dias, 'día', 'días')}`}
                    </small>
                    <button type="submit" className="btn primary" disabled={enviando}>
                        <Check size={16} /> {enviando ? 'Registrando…' : 'Realizar préstamo'}
                    </button>
                </PieAcciones>
            </form>

            {verFirma && (
                <ModalFirma
                    nombre={solicitante.nombre}
                    inicial={firma}
                    onGuardar={guardarFirma}
                    onCerrar={() => setVerFirma(false)}
                />
            )}
        </Layout>
    )
}