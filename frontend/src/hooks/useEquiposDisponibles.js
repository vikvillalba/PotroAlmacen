import { useEffect, useState } from 'react'
import { listarEquiposDisponibles } from '../api/equipos.js'

export function useEquiposDisponibles(campus) {
    const [estado, setEstado] = useState({ campus: null, equipos: [], error: null })

    useEffect(() => {
        const controlador = new AbortController()
        listarEquiposDisponibles(campus, controlador.signal)
            .then((equipos) => setEstado({ campus, equipos, error: null }))
            .catch((error) => {
                if (error.name !== 'AbortError') setEstado({ campus, equipos: [], error })
            })
        return () => controlador.abort()
    }, [campus])

    const listo = estado.campus === campus
    return {
        equipos: listo ? estado.equipos : [],
        cargando: !listo,
        error: listo ? estado.error : null,
    }
}