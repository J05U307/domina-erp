package com.domina.erp;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Los scripts de {@code database/} son copias exactas de la migración V1 de cada motor. */
class EsquemaDatabaseTest {

    private static final Path MIGRACIONES = Path.of("src/main/resources/db/migration");

    @Test
    void esquemaH2CoincideConLaMigracion() throws IOException {
        comparar("h2", "esquema_h2.sql");
    }

    @Test
    void esquemaPostgresqlCoincideConLaMigracion() throws IOException {
        comparar("postgresql", "esquema_postgresql.sql");
    }

    private static void comparar(String motor, String copia) throws IOException {
        String migracion = Files.readString(MIGRACIONES.resolve(motor).resolve("V1__esquema_inicial.sql"));
        assertEquals(migracion, Files.readString(Path.of("database", copia)),
                "database/" + copia + " debe ser una copia exacta de la V1 de " + motor);
    }
}
