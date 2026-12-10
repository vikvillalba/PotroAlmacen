import { useState } from 'react'
import { Link } from 'react-router-dom'
import {
  BarChart3, Inbox, Truck, Wrench, AlertTriangle, Users, Box, FileText,
  MapPin, Shield, History, ChevronRight,
} from 'lucide-react'
import Layout from '../components/Layout.jsx'
import { useResumenSG } from '../hooks/useResumenSG.js'
import { usePrestamos } from '../hooks/usePrestamos.js'
import { useEmpleados } from '../hooks/useEmpleados.js'
import { resumenPrestamos } from '../utils/prestamos.js'

const ACCESOS = [
  { title: 'Inventario de productos', sub: 'Existencias por campus', icon: Box, to: '/inventario' },
  { title: 'Préstamos de equipo', sub: 'Seguimiento y devoluciones', icon: Wrench, to: '/prestamos' },
  { title: 'Fichas técnicas', sub: 'Especificaciones de material', icon: FileText },
  { title: 'Áreas y espacios', sub: 'Edificios y consumo', icon: MapPin },
  { title: 'Reportes', sub: 'Indicadores mensuales', icon: BarChart3 },
  { title: 'Empleados / Personal', sub: 'Padrón de intendencia', icon: Users },
  { title: 'Seguridad y usuarios', sub: 'Roles y permisos', icon: Shield },
  { title: 'Auditoría', sub: 'Bitácora de movimientos', icon: History },
  { title: 'Recepción de material', sub: 'Entradas con factura', icon: Inbox },
]

const nombreDeMes = (fecha) => fecha.toLocaleDateString('es-MX', { month: 'long' })

const mismoMes = (fecha, referencia, desplazamiento = 0) => {
  const mes = new Date(referencia.getFullYear(), referencia.getMonth() + desplazamiento, 1)
  return fecha.getFullYear() === mes.getFullYear() && fecha.getMonth() === mes.getMonth()
}

const textoDeError = (error) => error?.mensaje ?? error?.message ?? null

export default function Dashboard() {
  const [ahora] = useState(() => new Date())
  const resumenSG = useResumenSG()
  const prestamos = usePrestamos()
  const personal = useEmpleados()

  const cargando = resumenSG.cargando || prestamos.cargando || personal.cargando
  const errores = [resumenSG.error, prestamos.error, personal.error].map(textoDeError).filter(Boolean)
  const valor = (n) => (cargando || errores.length > 0 ? '—' : n)

  const fechasEntregas = resumenSG.boletas
    .filter((b) => b.estado !== 'CANCELADA')
    .map((b) => new Date(b.fechaHora))
  const entregasMes = fechasEntregas.filter((f) => mismoMes(f, ahora)).length
  const entregasMesAnterior = fechasEntregas.filter((f) => mismoMes(f, ahora, -1)).length
  const mesAnterior = nombreDeMes(new Date(ahora.getFullYear(), ahora.getMonth() - 1, 1))
  const variacion =
    entregasMesAnterior > 0 ? Math.round(((entregasMes - entregasMesAnterior) / entregasMesAnterior) * 100) : null

  const { activos, retrasados } = resumenPrestamos(prestamos.prestamos, ahora)

  const agotados = resumenSG.materiales.filter((m) => m.estado === 'Agotado').length
  const stockBajo = resumenSG.materiales.filter((m) => m.estado === 'Stock bajo').length

  const empleadosActivos = personal.empleados.filter((e) => e.activo)
  const enPrestamo = empleadosActivos.filter((e) => e.estado === 'En préstamo').length

  const STATS = [
    {
      label: 'Entregas del mes',
      value: valor(entregasMes),
      note: variacion === null ? `Sin datos de ${mesAnterior}` : `${variacion > 0 ? '+' : ''}${variacion} % vs. ${mesAnterior}`,
      noteClass: variacion === null ? 'muted' : variacion >= 0 ? 'green' : 'red',
      icon: Truck,
      tone: 'green',
    },
    {
      label: 'Préstamos activos',
      value: valor(activos),
      note: retrasados > 0 ? `${retrasados} con retraso` : 'Sin préstamos vencidos',
      noteClass: retrasados > 0 ? 'red' : 'muted',
      icon: Wrench,
      tone: 'blue',
      to: '/prestamos',
    },
    {
      label: 'Material con stock bajo',
      value: valor(stockBajo + agotados),
      note: agotados > 0 ? `${agotados} agotados · requiere reabastecimiento` : 'Requiere reabastecimiento',
      noteClass: stockBajo + agotados > 0 ? 'red' : 'muted',
      icon: AlertTriangle,
      tone: 'red',
      to: '/inventario',
    },
    {
      label: 'Personal activo',
      value: valor(empleadosActivos.length),
      note: `${enPrestamo} con equipo en préstamo`,
      noteClass: 'muted',
      icon: Users,
      tone: 'blue',
    },
  ]

  const mesActual = nombreDeMes(ahora)

  return (
    <Layout
      active="admin"
      crumbs={[{ label: 'Administración' }, { label: 'Inicio' }]}
      title="Panel de administración"
      subtitle={`${mesActual.charAt(0).toUpperCase()}${mesActual.slice(1)} ${ahora.getFullYear()} · Resumen general de ambos departamentos`}
      actions={
        <>
          <button className="btn"><BarChart3 size={16} /> Ver reportes</button>
          <button className="btn primary"><Inbox size={16} /> Recepción de material</button>
        </>
      }
    >
      {errores.map((mensaje) => (
        <p className="alert error" role="alert" key={mensaje}>{mensaje}</p>
      ))}

      <section className="stats s4" aria-label="Resumen del mes">
        {STATS.map(({ label, value, note, noteClass, icon: Icon, tone, to }) => {
          const Tag = to ? Link : 'div'
          return (
            <Tag className="card stat" key={label} {...(to ? { to } : {})}>
              <span className="stat-top">
                <span className="label">{label}</span>
                <span className={`chip-icon ${tone}`} aria-hidden="true"><Icon size={18} /></span>
              </span>
              <span className="stat-value">{value}</span>
              <small className={noteClass || 'muted'}>{note}</small>
            </Tag>
          )
        })}
      </section>

      <section className="card panel">
        <h2 className="panel-title">Accesos de administración</h2>
        <div className="accesos">
          {ACCESOS.map(({ title, sub, icon: Icon, to }) => {
            const Tag = to ? Link : 'button'
            return (
              <Tag className="acceso" key={title} {...(to ? { to } : {})}>
                <span className="chip-icon blue lg" aria-hidden="true"><Icon size={18} /></span>
                <span className="grow">
                  <strong>{title}</strong>
                  <small>{sub}</small>
                </span>
                <ChevronRight size={16} color="#9ca3af" aria-hidden="true" />
              </Tag>
            )
          })}
        </div>
      </section>
    </Layout>
  )
}