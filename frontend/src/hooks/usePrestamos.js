import { useState } from 'react'

const aIso = (diasDesdeHoy) => {
    const fecha = new Date()
    fecha.setDate(fecha.getDate() + diasDesdeHoy)
    return `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}-${String(fecha.getDate()).padStart(2, '0')}`
}

const prestamo = (folio, estado, equipo, numeroActivo, nombreEmpleado, nombreArea, prestadoHace, devuelveEn) => ({
    folio,
    estado,
    nombreEmpleado,
    nombreArea,
    fechaPrestamo: aIso(-prestadoHace),
    fechaDevolucionProyectada: aIso(devuelveEn),
    equipos: [{ idEquipo: 1, numeroActivo, nombre: equipo }],
})

const prestamosDePrueba = () => [
    prestamo('PRE-0001', 'ENTREGADO', 'Aspiradora industrial', 'ACT-0421', 'Juan Pérez', 'Edificio A', 2, 5),
    prestamo('PRE-0002', 'ENTREGADO', 'Taladro percutor', 'ACT-0388', 'María González', 'Aulas 4', 3, 0),
    prestamo('PRE-0003', 'ENTREGADO', 'Escalera de tijera', 'ACT-0112', 'Pedro Sánchez', 'Gimnasio', 9, -2),
    prestamo('PRE-0004', 'DEVUELTO', 'Pulidora de piso', 'ACT-0207', 'Laura Méndez', 'Biblioteca', 12, -4),
    prestamo('PRE-0005', 'ENTREGADO', 'Hidrolavadora', 'ACT-0533', 'Diego Flores', 'Patio central', 1, 3),
    prestamo('PRE-0006', 'VALIDADO', 'Pistola de calor', 'ACT-0202', 'Ana Torres', 'Edificio B', 0, 4),
    prestamo('PRE-0007', 'DEVUELTO', 'Carretilla de carga', 'ACT-0204', 'Luis Ramos', 'Almacén', 40, -35),
]

export function usePrestamos() {
    const [prestamos] = useState(prestamosDePrueba)
    return { prestamos, cargando: false, error: null }
}