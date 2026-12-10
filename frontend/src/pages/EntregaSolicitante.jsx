import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ArrowRight } from 'lucide-react'
import Layout from '../components/Layout.jsx'
import Pasos from '../components/Pasos.jsx'
import PieAcciones from '../components/PieAcciones.jsx'
import TablaSolicitantes from '../components/TablaSolicitantes.jsx'

const puedeRecibir = (empleado) => empleado.activo && empleado.idArea != null

export default function EntregaSolicitante() {
    const navigate = useNavigate()
    const [seleccionado, setSeleccionado] = useState(null)

    return (
        <Layout
            active="servicios"
            crumbs={[{ label: 'Servicios Generales', to: '/' }, { label: 'Entrega de material' }]}
            back="/"
            title="Entrega de material y/o equipo"
            subtitle="Selecciona a la persona o área que solicita el material."
        >
            <div className="stack">
                <Pasos actual={1} />

                <TablaSolicitantes
                    seleccionado={seleccionado}
                    onSeleccionar={setSeleccionado}
                    elegible={puedeRecibir}
                    acciones={<button type="button" className="btn primary">Entrega especial</button>}
                />

                <PieAcciones volver="/">
                    {seleccionado && (
                        <small role="status">
                            Seleccionado: {seleccionado.nombre} · {seleccionado.area}
                        </small>
                    )}
                    <button
                        type="button"
                        className="btn primary"
                        disabled={!seleccionado}
                        onClick={() => navigate('/entregas/nueva/materiales', { state: { solicitante: seleccionado } })}
                    >
                        Siguiente <ArrowRight size={16} />
                    </button>
                </PieAcciones>
            </div>
        </Layout>
    )
}