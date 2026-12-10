import { useCallback, useEffect, useMemo, useState } from 'react'
import { listarPrestamos } from '../api/prestamos.js'
import { useEmpleados } from './useEmpleados.js'

export function usePrestamos() {
    const personal = useEmpleados()
    const [estado, setEstado] = useState({ lista: [], cargando: true, error: null })
    const [version, setVersion] = useState(0)

    const recargar = useCallback(() => setVersion((v) => v + 1), [])

    useEffect(() => {
        const control = new AbortController()
        listarPrestamos(control.signal)
            .then((lista) => setEstado({ lista, cargando: false, error: null }))
            .catch((error) => {
                if (error.name === 'AbortError') return
                setEstado({ lista: [], cargando: false, error })
            })
        return () => control.abort()
    }, [version])

    const prestamos = useMemo(
        () =>
            estado.lista.map((p) => {
                const empleado = personal.empleados.find((e) => Number(e.id) === p.empleadoId)
                return {
                    ...p,
                    nombreEmpleado: empleado?.nombre ?? `Empleado #${p.empleadoId}`,
                    nombreArea: empleado?.area ?? `Área #${p.areaId}`,
                }
            }),
        [estado.lista, personal.empleados],
    )

    return { prestamos, cargando: estado.cargando || personal.cargando, error: estado.error, recargar }
}