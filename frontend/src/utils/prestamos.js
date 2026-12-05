export const aFecha = (iso) => {
    const [anio, mes, dia] = iso.split('-').map(Number)
    return new Date(anio, mes - 1, dia)
}

const inicioDeDia = (fecha) => new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate())

const esEntregado = (prestamo) => prestamo.estado === 'ENTREGADO'

const estaVencido = (prestamo, hoy) =>
    esEntregado(prestamo) && aFecha(prestamo.fechaDevolucionProyectada) < inicioDeDia(hoy)

export function estadoVisible(prestamo, hoy) {
    if (prestamo.estado === 'DEVUELTO') return 'Devuelto'
    if (esEntregado(prestamo)) return estaVencido(prestamo, hoy) ? 'Con retraso' : 'En préstamo'
    return 'Por entregar' // SOLICITADO o VALIDADO
}

const claveDeMes = (fecha, desplazamiento = 0) => {
    const mes = new Date(fecha.getFullYear(), fecha.getMonth() + desplazamiento, 1)
    return `${mes.getFullYear()}-${mes.getMonth()}`
}

const entregadoEnMes = (prestamo, hoy, desplazamiento) =>
    (esEntregado(prestamo) || prestamo.estado === 'DEVUELTO') &&
    claveDeMes(aFecha(prestamo.fechaPrestamo)) === claveDeMes(hoy, desplazamiento)

export function resumenPrestamos(prestamos, hoy) {
    const hoyMs = inicioDeDia(hoy).getTime()
    const entregados = prestamos.filter(esEntregado)
    const delMes = prestamos.filter((p) => entregadoEnMes(p, hoy, 0)).length
    const delMesAnterior = prestamos.filter((p) => entregadoEnMes(p, hoy, -1)).length
    return {
        activos: entregados.length,
        retrasados: entregados.filter((p) => estaVencido(p, hoy)).length,
        porDevolverHoy: entregados.filter((p) => aFecha(p.fechaDevolucionProyectada).getTime() === hoyMs).length,
        entregasMes: delMes,
        // null si el mes anterior no tiene entregas con las que comparar.
        variacionMes: delMesAnterior > 0 ? Math.round(((delMes - delMesAnterior) / delMesAnterior) * 100) : null,
    }
}

export function equipoDeFila(prestamo) {
    const [primero, ...resto] = prestamo.equipos
    if (!primero) return { nombre: 'Sin equipos', activo: '' }
    return {
        nombre: primero.nombre + (resto.length > 0 ? ` y ${resto.length} más` : ''),
        activo: primero.numeroActivo,
    }
}