import { useEffect, useState } from 'react'
import { listarEquiposDisponibles } from '../api/equipos.js'

export function useEquiposDisponibles(campus) {
    const [estado, setEstado] = useState({ campus: null, equipos: [], error: null })

    useEffect(() => {
        if (!campus) return undefined
        const controlador = new AbortController()
        Promise.all(
            campus.map((c) =>
                listarEquiposDisponibles(c.id, controlador.signal).then((lista) =>
                    lista.map((equipo) => ({ ...equipo, campus: c.nombre })),
                ),
            ),
        )
            .then((listas) => {
                const equipos = listas.flat().sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
                setEstado({ campus, equipos, error: null })
            })
            .catch((error) => {
                if (error.name !== 'AbortError') setEstado({ campus, equipos: [], error })
            })
        return () => controlador.abort()
    }, [campus])

    const listo = Boolean(campus) && estado.campus === campus
    return {
        equipos: listo ? estado.equipos : [],
        cargando: !listo,
        error: listo ? estado.error : null,
    }
}