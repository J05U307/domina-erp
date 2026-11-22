package com.domina.erp.shared.archivos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Locale;

/**
 * Elige el {@link AlmacenArchivos} con {@code domina.archivos.almacen}:
 * <ul>
 *   <li>{@code local} (por defecto): {@code domina.archivos.carpeta}, que por
 *       defecto es {@code ${domina.datos}/archivos}.</li>
 *   <li>{@code r2}: Cloudflare R2 con {@code R2_ACCOUNT_ID}, {@code R2_ACCESS_KEY_ID},
 *       {@code R2_SECRET_ACCESS_KEY}, {@code R2_BUCKET}.</li>
 * </ul>
 * <b>Decisión:</b> si se pide {@code r2} y faltan credenciales, se registra una
 * advertencia (con los NOMBRES de las variables que faltan) y se usa el almacén
 * local: la app de escritorio sigue funcionando y los adjuntos se pueden subir
 * después. Un valor desconocido también cae a local.
 */
@Configuration
public class AlmacenArchivosConfig {

    private static final Logger log = LoggerFactory.getLogger(AlmacenArchivosConfig.class);

    @Bean
    public AlmacenArchivos almacenArchivos(
            @Value("${domina.archivos.almacen:local}") String tipo,
            @Value("${domina.archivos.carpeta:${domina.datos:${user.home}/.domina-erp}/archivos}") String carpeta,
            @Value("${domina.archivos.cache:${java.io.tmpdir}/domina-erp/archivos}") String cache,
            @Value("${domina.archivos.tamano-maximo:10MB}") DataSize tamanoMaximo,
            @Value("${domina.archivos.r2.account-id:}") String accountId,
            @Value("${domina.archivos.r2.access-key-id:}") String accessKeyId,
            @Value("${domina.archivos.r2.secret-access-key:}") String secretAccessKey,
            @Value("${domina.archivos.r2.bucket:}") String bucket,
            @Value("${domina.archivos.r2.endpoint:}") String endpoint) {
        return crear(tipo, Path.of(carpeta), Path.of(cache), new ReglasArchivos(tamanoMaximo.toBytes()),
                new ConfigR2(accountId, accessKeyId, secretAccessKey, bucket, endpoint), Clock.systemDefaultZone());
    }

    static AlmacenArchivos crear(String tipo, Path carpeta, Path cache, ReglasArchivos reglas, ConfigR2 r2, Clock reloj) {
        String t = tipo == null ? "local" : tipo.trim().toLowerCase(Locale.ROOT);
        if (t.equals("r2")) {
            if (r2.completa()) {
                return new AlmacenR2(r2, reglas, cache, reloj);
            }
            log.warn("domina.archivos.almacen=r2 pero faltan {}; se usa la carpeta local {}", r2.faltantes(), carpeta);
        } else if (!t.equals("local")) {
            log.warn("domina.archivos.almacen='{}' no reconocido (use local o r2); se usa la carpeta local", tipo);
        }
        log.info("Almacén de archivos local: {} (máximo {})", carpeta, ReglasArchivos.tamanoLegible(reglas.tamanoMaximo()));
        return new AlmacenLocal(carpeta, reglas, reloj);
    }
}
