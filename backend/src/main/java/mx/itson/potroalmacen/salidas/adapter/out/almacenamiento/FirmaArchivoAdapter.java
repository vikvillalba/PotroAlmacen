package mx.itson.potroalmacen.salidas.adapter.out.almacenamiento;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import mx.itson.potroalmacen.salidas.application.port.out.AlmacenamientoFirmaException;
import mx.itson.potroalmacen.salidas.application.port.out.AlmacenamientoFirmaPort;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Guarda cada firma como un archivo {@code prestamos/<folio>.png} dentro de un directorio configurable
 * ({@code potro.almacenamiento.firmas.directorio}). La referencia que devuelve es esa ruta relativa al directorio.
 *
 * <p>El archivo se escribe primero a un temporal y luego se mueve a su lugar, así nunca queda una firma a medias.
 * El directorio se crea la primera vez que se guarda una firma.
 */
@Component
class FirmaArchivoAdapter implements AlmacenamientoFirmaPort {

    static final int TAMANO_MAXIMO_BYTES = 2 * 1024 * 1024;

    private static final String SUBCARPETA = "prestamos";
    private static final String EXTENSION = ".png";
    // El folio forma parte del nombre del archivo: solo letras, números y guiones (nada de rutas).
    private static final Pattern FOLIO_VALIDO = Pattern.compile("[A-Za-z0-9-]{1,20}");
    private static final byte[] CABECERA_PNG = {(byte) 0x89, 'P', 'N', 'G'};

    private final Path raiz;

    FirmaArchivoAdapter(@Value("${potro.almacenamiento.firmas.directorio:./almacenamiento/firmas}") String directorio) {
        Objects.requireNonNull(directorio, "El directorio de firmas es obligatorio");
        this.raiz = Path.of(directorio).toAbsolutePath().normalize();
    }

    @Override
    public String guardar(String folio, byte[] imagen) {
        validarFolio(folio);
        validarImagen(imagen);

        String referencia = SUBCARPETA + "/" + folio + EXTENSION;
        Path destino = resolver(referencia);
        try {
            Files.createDirectories(destino.getParent());
            Path temporal = Files.createTempFile(destino.getParent(), "firma-", ".tmp");
            try {
                Files.write(temporal, imagen);
                moverAlDestino(temporal, destino);
            } finally {
                Files.deleteIfExists(temporal);
            }
        } catch (IOException e) {
            throw new AlmacenamientoFirmaException("No se pudo guardar la firma del préstamo " + folio, e);
        }
        return referencia;
    }

    @Override
    public Optional<byte[]> cargar(String referencia) {
        if (referencia == null || referencia.isBlank()) {
            return Optional.empty();
        }
        Path archivo = resolver(referencia);
        try {
            return Files.isRegularFile(archivo) ? Optional.of(Files.readAllBytes(archivo)) : Optional.empty();
        } catch (IOException e) {
            throw new AlmacenamientoFirmaException("No se pudo leer la firma " + referencia, e);
        }
    }

    private static void moverAlDestino(Path temporal, Path destino) throws IOException {
        try {
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Resuelve la referencia dentro del directorio raíz; rechaza cualquier ruta que se salga de él. */
    private Path resolver(String referencia) {
        Path ruta = raiz.resolve(referencia).normalize();
        if (!ruta.startsWith(raiz)) {
            throw new AlmacenamientoFirmaException("La referencia de la firma no es válida");
        }
        return ruta;
    }

    private static void validarFolio(String folio) {
        if (folio == null || !FOLIO_VALIDO.matcher(folio).matches()) {
            throw new PrestamoInvalidoException("El folio del préstamo no es válido para guardar la firma");
        }
    }

    private static void validarImagen(byte[] imagen) {
        if (imagen == null || imagen.length == 0) {
            throw new PrestamoInvalidoException("La firma del solicitante es obligatoria");
        }
        if (imagen.length > TAMANO_MAXIMO_BYTES) {
            throw new PrestamoInvalidoException("La imagen de la firma no puede pesar más de 2 MB");
        }
        if (imagen.length < CABECERA_PNG.length || !empiezaConCabeceraPng(imagen)) {
            throw new PrestamoInvalidoException("La firma debe ser una imagen PNG");
        }
    }

    private static boolean empiezaConCabeceraPng(byte[] imagen) {
        for (int i = 0; i < CABECERA_PNG.length; i++) {
            if (imagen[i] != CABECERA_PNG[i]) {
                return false;
            }
        }
        return true;
    }
}
