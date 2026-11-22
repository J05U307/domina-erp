package com.domina.erp.shared.archivos;

/**
 * Datos de conexión a Cloudflare R2. Vienen SOLO de variables de entorno
 * ({@code R2_ACCOUNT_ID}, {@code R2_ACCESS_KEY_ID}, {@code R2_SECRET_ACCESS_KEY},
 * {@code R2_BUCKET}) o de {@code config/local.properties} (no versionado).
 * {@link #toString()} nunca muestra las llaves.
 *
 * @param endpoint opcional; vacío = {@code https://<accountId>.r2.cloudflarestorage.com}
 */
public record ConfigR2(String accountId, String accessKeyId, String secretAccessKey, String bucket, String endpoint) {

    public boolean completa() {
        return lleno(accessKeyId) && lleno(secretAccessKey) && lleno(bucket) && (lleno(accountId) || lleno(endpoint));
    }

    public String endpointEfectivo() {
        return lleno(endpoint) ? endpoint.trim() : "https://" + accountId.trim() + ".r2.cloudflarestorage.com";
    }

    /** Qué variables faltan (nombres, nunca valores). */
    public String faltantes() {
        StringBuilder sb = new StringBuilder();
        if (!lleno(accountId) && !lleno(endpoint)) {
            sb.append("R2_ACCOUNT_ID ");
        }
        if (!lleno(accessKeyId)) {
            sb.append("R2_ACCESS_KEY_ID ");
        }
        if (!lleno(secretAccessKey)) {
            sb.append("R2_SECRET_ACCESS_KEY ");
        }
        if (!lleno(bucket)) {
            sb.append("R2_BUCKET ");
        }
        return sb.toString().trim();
    }

    @Override
    public String toString() {
        return "ConfigR2[endpoint=" + (completa() ? endpointEfectivo() : "?") + ", bucket=" + bucket
                + ", accessKeyId=" + (lleno(accessKeyId) ? "****" : "") + ", secretAccessKey=****]";
    }

    private static boolean lleno(String s) {
        return s != null && !s.isBlank();
    }
}
