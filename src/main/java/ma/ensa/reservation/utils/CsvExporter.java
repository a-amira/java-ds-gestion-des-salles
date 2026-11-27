package ma.ensa.reservation.utils;

import ma.ensa.reservation.model.Reservation;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CsvExporter {

    private static final String SEPARATEUR = ";";

    private CsvExporter() {
    }

    public static void exporter(List<Reservation> reservations, Path fichier) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(fichier, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writer.write("id;utilisateur;salle;date;heureDebut;heureFin;motif;statut");
            writer.newLine();
            for (Reservation r : reservations) {
                writer.write(String.join(SEPARATEUR,
                        String.valueOf(r.getId()),
                        echapper(r.getNomUtilisateur() != null ? r.getNomUtilisateur() : String.valueOf(r.getIdUtilisateur())),
                        echapper(r.getNomSalle() != null ? r.getNomSalle() : String.valueOf(r.getIdSalle())),
                        String.valueOf(r.getDate()),
                        String.valueOf(r.getHeureDebut()),
                        String.valueOf(r.getHeureFin()),
                        echapper(r.getMotif()),
                        echapper(r.getStatut())));
                writer.newLine();
            }
        }
    }

    private static String echapper(String valeur) {
        if (valeur == null) {
            return "";
        }
        if (valeur.contains(SEPARATEUR) || valeur.contains("\"") || valeur.contains("\n") || valeur.contains("\r")) {
            return "\"" + valeur.replace("\"", "\"\"") + "\"";
        }
        return valeur;
    }
}
