package ma.ensa.reservation.utils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public final class Config {

    private static Properties properties;

    private Config() {
    }

    private static synchronized Properties load() {
        if (properties == null) {
            Properties p = new Properties();
            Path path = Paths.get(System.getProperty("app.config", "config.properties"));
            try {
                if (Files.exists(path)) {
                    try (InputStream in = Files.newInputStream(path)) {
                        p.load(in);
                    }
                } else {
                    try (InputStream in = Config.class.getClassLoader().getResourceAsStream("config.properties")) {
                        if (in == null) {
                            throw new IllegalStateException("Fichier config.properties introuvable (voir help.txt)");
                        }
                        p.load(in);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("Lecture de config.properties impossible : " + e.getMessage(), e);
            }
            properties = p;
        }
        return properties;
    }

    public static String get(String key) {
        String value = load().getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Cle de configuration manquante : " + key);
        }
        return value.trim();
    }

    public static String get(String key, String defaut) {
        String value = load().getProperty(key);
        return value == null ? defaut : value.trim();
    }

    public static int getInt(String key, int defaut) {
        String value = load().getProperty(key);
        if (value == null || value.isBlank()) {
            return defaut;
        }
        return Integer.parseInt(value.trim());
    }
}
