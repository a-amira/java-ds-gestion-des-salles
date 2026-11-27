package ma.ensa.reservation.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class FileLogger {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Object LOCK = new Object();

    private FileLogger() {
    }

    public static Path getPath() {
        return Paths.get(Config.get("log.file", "logs.txt"));
    }

    public static void log(String utilisateur, String operation, String resultat) {
        String ligne = LocalDateTime.now().format(FORMAT) + " | " + clean(utilisateur) + " | " + clean(operation)
                + " | " + clean(resultat) + System.lineSeparator();
        synchronized (LOCK) {
            try {
                Files.writeString(getPath(), ligne, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            } catch (IOException e) {
                System.err.println("Ecriture du journal impossible : " + e.getMessage());
            }
        }
    }

    private static String clean(String value) {
        if (value == null) {
            return "-";
        }
        return value.replace('\r', ' ').replace('\n', ' ');
    }
}
