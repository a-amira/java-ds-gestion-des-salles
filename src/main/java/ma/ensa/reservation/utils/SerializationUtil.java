package ma.ensa.reservation.utils;

import ma.ensa.reservation.model.Reservation;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class SerializationUtil {

    private SerializationUtil() {
    }

    public static void sauvegarder(List<Reservation> reservations, Path fichier) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(fichier))) {
            out.writeObject(new ArrayList<>(reservations));
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Reservation> lire(Path fichier) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(fichier))) {
            return (List<Reservation>) in.readObject();
        }
    }
}
