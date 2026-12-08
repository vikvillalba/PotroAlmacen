package mx.itson.potroalmacen.materiales.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import mx.itson.potroalmacen.materiales.domain.exceptions.ExistenciaInsuficienteException;
import mx.itson.potroalmacen.materiales.domain.exceptions.MaterialInvalidoException;
import org.junit.jupiter.api.Test;

class MaterialTest {

    @Test
    void crearRequiereIdentidadYDatosDeCatalogo() {
        assertThrows(
                NullPointerException.class,
                () -> Material.crear(
                        null,
                        "Pintura",
                        Categoria.PINTURA,
                        UnidadMedida.LITRO,
                        Presentacion.CUBETA,
                        null,
                        Campus.GUAYMAS,
                        BigDecimal.ZERO,
                        0,
                        0,
                        null,
                        null,
                        1,
                        30));
        assertThrows(MaterialInvalidoException.class, () -> crear("MAT-1", " "));
        assertThrows(
                MaterialInvalidoException.class,
                () -> Material.crear(
                        new CodigoMaterial("MAT-1"),
                        "Pintura",
                        null,
                        UnidadMedida.LITRO,
                        Presentacion.CUBETA,
                        null,
                        Campus.GUAYMAS,
                        BigDecimal.ZERO,
                        0,
                        0,
                        null,
                        null,
                        1,
                        30));
        assertThrows(
                MaterialInvalidoException.class,
                () -> Material.crear(
                        new CodigoMaterial("MAT-1"),
                        "Pintura",
                        Categoria.PINTURA,
                        null,
                        Presentacion.CUBETA,
                        null,
                        Campus.GUAYMAS,
                        BigDecimal.ZERO,
                        0,
                        0,
                        null,
                        null,
                        1,
                        30));
        assertThrows(
                MaterialInvalidoException.class,
                () -> Material.crear(
                        new CodigoMaterial("MAT-1"),
                        "Pintura",
                        Categoria.PINTURA,
                        UnidadMedida.LITRO,
                        null,
                        null,
                        Campus.GUAYMAS,
                        BigDecimal.ZERO,
                        0,
                        0,
                        null,
                        null,
                        1,
                        30));
        assertThrows(
                MaterialInvalidoException.class,
                () -> Material.crear(
                        new CodigoMaterial("MAT-1"),
                        "Pintura",
                        Categoria.PINTURA,
                        UnidadMedida.LITRO,
                        Presentacion.CUBETA,
                        null,
                        null,
                        BigDecimal.ZERO,
                        0,
                        0,
                        null,
                        null,
                        1,
                        30));
    }

    @Test
    void crearValidaLongitudDeTextoPrecioYExistenciasNoNegativas() {
        assertThrows(
                MaterialInvalidoException.class,
                () -> Material.crear(
                        new CodigoMaterial("MAT-1"),
                        "N".repeat(Material.NOMBRE_MAXIMO + 1),
                        Categoria.PINTURA,
                        UnidadMedida.LITRO,
                        Presentacion.CUBETA,
                        null,
                        Campus.GUAYMAS,
                        BigDecimal.ZERO,
                        0,
                        0,
                        null,
                        null,
                        1,
                        30));
        assertThrows(
                MaterialInvalidoException.class,
                () -> Material.crear(
                        new CodigoMaterial("MAT-1"),
                        "Pintura",
                        Categoria.PINTURA,
                        UnidadMedida.LITRO,
                        Presentacion.CUBETA,
                        "C".repeat(Material.CONTENIDO_PRESENTACION_MAXIMO + 1),
                        Campus.GUAYMAS,
                        BigDecimal.ZERO,
                        0,
                        0,
                        null,
                        null,
                        1,
                        30));
        assertThrows(
                MaterialInvalidoException.class,
                () -> Material.crear(
                        new CodigoMaterial("MAT-1"),
                        "Pintura",
                        Categoria.PINTURA,
                        UnidadMedida.LITRO,
                        Presentacion.CUBETA,
                        null,
                        Campus.GUAYMAS,
                        BigDecimal.valueOf(-1),
                        0,
                        0,
                        null,
                        null,
                        1,
                        30));
        assertThrows(MaterialInvalidoException.class, () -> crearConExistencia(-1, 0, null));
        assertThrows(MaterialInvalidoException.class, () -> crearConExistencia(0, -1, null));
    }

    @Test
    void crearValidaStockMaximoExistenciaInicialYLimiteDeEntrega() {
        assertThrows(MaterialInvalidoException.class, () -> crearConExistencia(3, 2, 2));
        assertThrows(MaterialInvalidoException.class, () -> crearConExistencia(3, 0, 2));
        assertThrows(MaterialInvalidoException.class, () -> crearConExistencia(0, 0, -1));
        assertThrows(MaterialInvalidoException.class, () -> crearConLimite(null, 30));
        assertThrows(MaterialInvalidoException.class, () -> crearConLimite(2, null));
        assertThrows(MaterialInvalidoException.class, () -> crearConLimite(0, 30));
        assertThrows(MaterialInvalidoException.class, () -> crearConLimite(2, 0));
    }

    @Test
    void operacionesDeExistenciaValidanCantidadesYStockMaximo() {
        Material material = crearMaterial(3, 1, 5);

        assertThrows(MaterialInvalidoException.class, () -> material.registrarEntrada(0));
        assertThrows(MaterialInvalidoException.class, () -> material.registrarEntrada(3));
        assertThrows(MaterialInvalidoException.class, () -> material.registrarSalida(0));
        assertThrows(ExistenciaInsuficienteException.class, () -> material.registrarSalida(4));
        material.registrarSalida(2);
        material.registrarEntrada(1);

        assertEquals(2, material.getCantidad());
    }

    @Test
    void cambioDeStockMinimoYMaximoConservaLaRelacionValida() {
        Material material = crearMaterial(3, 1, 5);

        assertThrows(MaterialInvalidoException.class, () -> material.cambiarStockMinimo(-1));
        assertThrows(MaterialInvalidoException.class, () -> material.cambiarStockMinimo(5));
        assertThrows(MaterialInvalidoException.class, () -> material.cambiarStockMaximo(1));
        material.cambiarStockMaximo(null);
        material.cambiarStockMinimo(5);

        assertEquals(5, material.getStockMinimo());
        assertEquals(null, material.getStockMaximo());
    }

    @Test
    void actualizacionesValidanDatosAntesDeCambiarElMaterial() {
        Material material = crearMaterial(3, 1, 5);

        assertThrows(
                MaterialInvalidoException.class,
                () -> material.actualizarDatos("", Categoria.PINTURA, UnidadMedida.LITRO, Presentacion.CUBETA, null));
        assertThrows(
                MaterialInvalidoException.class,
                () -> material.actualizarDatos(
                        "Nuevo",
                        Categoria.PINTURA,
                        UnidadMedida.LITRO,
                        Presentacion.CUBETA,
                        "C".repeat(Material.CONTENIDO_PRESENTACION_MAXIMO + 1)));
        assertThrows(
                MaterialInvalidoException.class,
                () -> material.actualizarUsoPrecauciones("U".repeat(Material.USO_PRECAUCIONES_MAXIMO + 1)));
        assertThrows(MaterialInvalidoException.class, () -> material.actualizarPrecio(BigDecimal.valueOf(-1)));

        assertEquals("Pintura", material.getNombre());
        assertEquals(BigDecimal.ZERO, material.getPrecioUnitario());
    }

    private static Material crear(String codigo, String nombre) {
        return Material.crear(
                new CodigoMaterial(codigo),
                nombre,
                Categoria.PINTURA,
                UnidadMedida.LITRO,
                Presentacion.CUBETA,
                null,
                Campus.GUAYMAS,
                BigDecimal.ZERO,
                0,
                0,
                null,
                null,
                1,
                30);
    }

    private static Material crearConExistencia(int cantidad, int minimo, Integer maximo) {
        return Material.crear(
                new CodigoMaterial("MAT-1"),
                "Pintura",
                Categoria.PINTURA,
                UnidadMedida.LITRO,
                Presentacion.CUBETA,
                null,
                Campus.GUAYMAS,
                BigDecimal.ZERO,
                cantidad,
                minimo,
                maximo,
                null,
                1,
                30);
    }

    private static Material crearConLimite(Integer limite, Integer periodo) {
        return Material.crear(
                new CodigoMaterial("MAT-1"),
                "Pintura",
                Categoria.PINTURA,
                UnidadMedida.LITRO,
                Presentacion.CUBETA,
                null,
                Campus.GUAYMAS,
                BigDecimal.ZERO,
                0,
                0,
                null,
                null,
                limite,
                periodo);
    }

    private static Material crearMaterial(int cantidad, int minimo, Integer maximo) {
        return crearConExistencia(cantidad, minimo, maximo);
    }
}
