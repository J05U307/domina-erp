package com.domina.erp.shared.archivos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * Archivos en un bucket de Cloudflare R2 (API compatible con S3, SDK AWS v2
 * con el cliente HTTP de {@code java.net}). Endpoint
 * {@code https://<accountId>.r2.cloudflarestorage.com}, región {@code auto},
 * acceso path-style. Para que R2 acepte las subidas se desactivan el
 * "aws-chunked" y los checksums opcionales del SDK.
 *
 * <p>{@link #obtener} descarga a una caché local ({@code domina.archivos.cache})
 * y la reutiliza: las claves son únicas e inmutables (un archivo nuevo = una
 * clave nueva), así que la copia en caché nunca queda vieja.</p>
 */
public class AlmacenR2 extends AlmacenBase implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(AlmacenR2.class);
    static final String META_NOMBRE = "nombre-original";

    private final S3Client s3;
    private final String bucket;
    private final Path cache;

    public AlmacenR2(ConfigR2 config, ReglasArchivos reglas, Path cache, Clock reloj) {
        this(crearCliente(config), config.bucket().trim(), reglas, cache, reloj);
        log.info("Almacén de archivos en Cloudflare R2: {}", config);
    }

    AlmacenR2(S3Client s3, String bucket, ReglasArchivos reglas, Path cache, Clock reloj) {
        super(reglas, reloj);
        this.s3 = s3;
        this.bucket = bucket;
        this.cache = cache.toAbsolutePath().normalize();
    }

    static S3Client crearCliente(ConfigR2 c) {
        if (!c.completa()) {
            throw new IllegalArgumentException("Faltan datos de R2: " + c.faltantes());
        }
        return S3Client.builder()
                .endpointOverride(URI.create(c.endpointEfectivo()))
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(c.accessKeyId().trim(), c.secretAccessKey().trim())))
                .forcePathStyle(true)
                .serviceConfiguration(S3Configuration.builder().chunkedEncodingEnabled(false).build())
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .httpClient(UrlConnectionHttpClient.builder()
                        .connectionTimeout(Duration.ofSeconds(10))
                        .socketTimeout(Duration.ofSeconds(60))
                        .build())
                .build();
    }

    @Override
    public String nombre() {
        return "r2";
    }

    @Override
    protected void escribir(Path origen, String clave, TipoArchivo tipo, String nombreOriginal) throws IOException {
        try {
            s3.putObject(PutObjectRequest.builder().bucket(bucket).key(clave).contentType(tipo.mime())
                            .metadata(Map.of(META_NOMBRE, URLEncoder.encode(nombreOriginal, StandardCharsets.UTF_8)))
                            .build(),
                    RequestBody.fromFile(origen));
            log.debug("Archivo subido a R2: {}", clave);
        } catch (SdkException e) {
            throw new AlmacenNoDisponibleException("No se pudo subir el archivo a la nube: " + resumen(e), e);
        }
        // Ya lo tenemos: se deja en caché para verlo sin volver a descargarlo.
        try {
            Path enCache = enCache(clave);
            Files.createDirectories(enCache.getParent());
            Files.copy(origen, enCache, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.debug("No se pudo dejar {} en caché: {}", clave, e.getMessage());
        }
    }

    @Override
    protected Path carpetaTemporal() throws IOException {
        return Files.createDirectories(cache.resolve(".tmp"));
    }

    @Override
    public Path obtener(String clave) {
        Path destino = enCache(clave);
        if (Files.isRegularFile(destino)) {
            return destino;
        }
        Path parcial = null;
        try {
            Files.createDirectories(destino.getParent());
            parcial = carpetaTemporal().resolve("descarga-" + UUID.randomUUID());
            s3.getObject(GetObjectRequest.builder().bucket(bucket).key(clave).build(), ResponseTransformer.toFile(parcial));
            Files.move(parcial, destino, StandardCopyOption.REPLACE_EXISTING);
            return destino;
        } catch (NoSuchKeyException e) {
            throw new ArchivoNoEncontradoException(clave);
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                throw new ArchivoNoEncontradoException(clave);
            }
            throw new AlmacenNoDisponibleException("No se pudo descargar el archivo: " + resumen(e), e);
        } catch (SdkException | IOException e) {
            throw new AlmacenNoDisponibleException("No se pudo descargar el archivo: " + e.getMessage(), e);
        } finally {
            borrarSilencioso(parcial);
        }
    }

    @Override
    public void eliminar(String clave) {
        ClavesArchivos.validar(clave);
        try {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(clave).build());
        } catch (SdkException e) {
            throw new AlmacenNoDisponibleException("No se pudo eliminar el archivo de la nube: " + resumen(e), e);
        }
        borrarSilencioso(enCache(clave));
    }

    @Override
    public boolean disponible() {
        try {
            s3.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            return true;
        } catch (SdkException e) {
            log.warn("Bucket R2 '{}' no disponible: {}", bucket, resumen(e));
            return false;
        }
    }

    @Override
    public void close() {
        s3.close();
    }

    Path enCache(String clave) {
        ClavesArchivos.validar(clave);
        Path p = cache.resolve(clave).normalize();
        if (!p.startsWith(cache)) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.CLAVE_INVALIDA, "Clave de archivo inválida.");
        }
        return p;
    }

    /** Mensaje corto del error (sin cabeceras ni firmas). */
    private static String resumen(SdkException e) {
        if (e instanceof S3Exception s && s.awsErrorDetails() != null) {
            return s.statusCode() + " " + s.awsErrorDetails().errorCode();
        }
        return e.getClass().getSimpleName();
    }
}
