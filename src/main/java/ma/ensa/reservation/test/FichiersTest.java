package ma.ensa.reservation.test;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.utils.CsvExporter;
import ma.ensa.reservation.utils.FileLogger;
import ma.ensa.reservation.utils.SerializationUtil;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class FichiersTest {

    private FichiersTest() {
    }

    public static void executer(int port) {
        TestSupport.titre("Test 4 : generation des fichiers et exportation CSV");
        try (ReservationClient client = TestSupport.clientConnecte(port, TestSupport.adminEmail(),
                TestSupport.adminMotDePasse())) {
            List<Reservation> reservations = client.listerReservations();

            Path journal = FileLogger.getPath();
            TestSupport.verifier("Le fichier logs.txt existe", Files.exists(journal));
            String contenuJournal = Files.readString(journal, StandardCharsets.UTF_8);
            TestSupport.verifier("logs.txt contient la date, l'utilisateur, l'operation et le resultat",
                    contenuJournal.contains("| LOGIN | SUCCES") && contenuJournal.contains(TestSupport.adminEmail()));

            Path csv = Files.createTempFile("reservations-test", ".csv");
            CsvExporter.exporter(reservations, csv);
            List<String> lignes = Files.readAllLines(csv, StandardCharsets.UTF_8);
            TestSupport.verifier("Le CSV contient l'entete et une ligne par reservation",
                    lignes.size() == reservations.size() + 1 && lignes.get(0).contains("heureDebut"));
            Files.deleteIfExists(csv);

            Path binaire = Files.createTempFile("reservations-test", ".dat");
            SerializationUtil.sauvegarder(reservations, binaire);
            List<Reservation> relues = SerializationUtil.lire(binaire);
            boolean identiques = relues.size() == reservations.size();
            for (int i = 0; identiques && i < relues.size(); i++) {
                identiques = relues.get(i).getId() == reservations.get(i).getId()
                        && relues.get(i).getDate().equals(reservations.get(i).getDate());
            }
            TestSupport.verifier("Sauvegarde binaire puis relecture identiques", identiques);
            Files.deleteIfExists(binaire);
        } catch (Exception e) {
            TestSupport.erreur("Fichiers", e);
        }
    }
}
