import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { ArrowRight } from 'lucide-react'
import Layout from '../components/Layout.jsx'
import PieAcciones from '../components/PieAcciones.jsx'
import TablaSolicitantes from '../components/TablaSolicitantes.jsx'

// El backend solo acepta solicitantes activos y que pertenezcan a un área.
const puedeSolicitar = (empleado) => empleado.activo && empleado.idArea != null

export default function PrestamoSolicitante() {
    const navigate = useNavigate()
    const { state } = useLocation()
    const [seleccionado, setSeleccionado] = useState(state?.solicitante ?? null)

    return (
        <Layout
            active="mantenimiento"
            crumbs={[{ label: 'Mantenimiento', to: '/mantenimiento' }, { label: 'Préstamo de equipo' }]}
            back="/mantenimiento"
            title="Préstamo de equipo"
            subtitle="Selecciona a la persona que solicita el equipo."
        >
            <div className="stack">
                <TablaSolicitantes
                    seleccionado={seleccionado}
                    onSeleccionar={setSeleccionado}
                    elegible={puedeSolicitar}
                />

                <PieAcciones volver="/mantenimiento">
                    {seleccionado && (
                        <small role="status">
                            Seleccionado: {seleccionado.nombre} · {seleccionado.area}
                        </small>
                    )}
                    <button
                        type="button"
                        className="btn primary"
                        disabled={!seleccionado}
                        onClick={() => navigate('/prestamos/nuevo/equipo', { state: { solicitante: seleccionado } })}
                    >
                        Siguiente <ArrowRight size={16} />
                    </button>
                </PieAcciones>
            </div>
        </Layout>
    )
}