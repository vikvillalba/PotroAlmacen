const POR_CODIGO = {
    EMPLEADO_INACTIVO: 'El empleado está inactivo y no puede solicitar ni autorizar préstamos.',
    EMPLEADO_NO_PERTENECE_AREA: 'Área no permitida: el empleado no pertenece al área seleccionada.',
    PRESTAMO_NO_ENCONTRADO: 'No existe un préstamo con ese folio.',
    PRESTAMO_ESTADO_INVALIDO: 'El préstamo no está en la etapa correcta para esta operación.',
    RED: 'No se pudo conectar con el servidor. Revisa tu conexión e intenta de nuevo.',
}

// Errores que el backend manda como VALIDACION y solo se distinguen por su mensaje.
const POR_MENSAJE = [
    [/no existe o (ya )?no est[aá] disponible/i, 'Equipo no disponible: ya está prestado o no existe. Quítalo de la lista.'],
    [/pr[eé]stamo vencido/i, 'El empleado tiene un préstamo vencido pendiente de devolución. Debe devolverlo primero.'],
    [/inactivo/i, POR_CODIGO.EMPLEADO_INACTIVO],
    [/pertenece al [aá]rea/i, POR_CODIGO.EMPLEADO_NO_PERTENECE_AREA],
    [/[aá]rea.*no (fue )?encontrad/i, 'Área no permitida: el área seleccionada no existe.'],
    [/fecha/i, 'La fecha indicada no es válida. Revisa las fechas del préstamo.'],
    [/firma/i, 'La firma del solicitante es obligatoria.'],
]

/** Convierte un ApiError (o cualquier Error) en un mensaje claro para mostrar al usuario. */
export function mensajeDeError(error) {
    if (!error) return null
    if (POR_CODIGO[error.codigo]) return POR_CODIGO[error.codigo]
    const texto = error.mensaje ?? error.message ?? ''
    const coincidencia = POR_MENSAJE.find(([patron]) => patron.test(texto))
    return coincidencia ? coincidencia[1] : texto || 'Ocurrió un error inesperado. Intenta de nuevo.'
}