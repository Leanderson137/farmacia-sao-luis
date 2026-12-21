package br.com.farmaciasaoluis.config;

import org.springframework.core.env.Environment;

/** Lê uma configuração do .env (ou das variáveis de ambiente), sem aspas em volta e sem espaços. */
public final class Config {

    private Config() {
    }

    public static String get(Environment env, String key) {
        String value = env.getProperty(key);
        if (value == null) return null;
        value = value.trim();
        if (value.length() >= 2 && (value.startsWith("\"") && value.endsWith("\"") || value.startsWith("'") && value.endsWith("'"))) {
            value = value.substring(1, value.length() - 1);
        }
        return value.isEmpty() ? null : value;
    }

    public static String getOr(Environment env, String key, String fallback) {
        String value = get(env, key);
        return value == null ? fallback : value;
    }
}
