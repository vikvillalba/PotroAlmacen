import { useEffect, useState } from 'react'
import { listarEmpleados } from '../api/empleados.js'

export function useEmpleados() {
    const [estado, setEstado] = useState({ empleados: [], cargando: true, error: null })

    useEffect(() => {
        let vigente = true
        listarEmpleados()
            .then((empleados) => vigente && setEstado({ empleados, cargando: false, error: null }))
            .catch((error) => vigente && setEstado({ empleados: [], cargando: false, error }))
        return () => {
            vigente = false
        }
    }, [])

    return estado
}