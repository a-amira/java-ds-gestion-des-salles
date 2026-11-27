package ma.ensa.reservation.test;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.model.Salle;
import ma.ensa.reservation.utils.Config;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

public final class TestSupport {

    private static final AtomicInteger REUSSIS = new AtomicInteger();
    private static final AtomicInteger ECHECS = new AtomicInteger();

    private TestSupport() {
    }

    public static void verifier(String libelle, boolean condition) {
        if (condition) {
            REUSSIS.incrementAndGet();
            System.out.println("  [OK]    " + libelle);
        } else {
            ECHECS.incrementAndGet();
            System.out.println("  [ECHEC] " + libelle);
        }
    }

    public static void erreur(String scenario, Throwable t) {
        ECHECS.incrementAndGet();
        System.out.println("  [ECHEC] " + scenario + " : exception " + t);
    }

    public static void titre(String titre) {
        System.out.println();
        System.out.println("== " + titre);
    }

    public static int resumer() {
        System.out.println();
        System.out.println("Resultat : " + REUSSIS.get() + " verification(s) reussie(s), " + ECHECS.get()
                + " echec(s)");
        return ECHECS.get();
    }

    public static int portTest() {
        return Config.getInt("test.port", 5055);
    }

    public static String utilisateurEmail() {
        return Config.get("test.user.email");
    }

    public static String utilisateurMotDePasse() {
        return Config.get("test.user.password");
    }

    public static String adminEmail() {
        return Config.get("test.admin.email");
    }

    public static String adminMotDePasse() {
        return Config.get("test.admin.password");
    }

    public static ReservationClient clientConnecte(int port, String email, String motDePasse) throws Exception {
        ReservationClient client = new ReservationClient("localhost", port);
        client.connecter();
        client.login(email, motDePasse);
        return client;
    }

    public static Salle premiereSalleDisponible(ReservationClient client) throws Exception {
        for (Salle s : client.listerSalles()) {
            if (s.isDisponible()) {
                return s;
            }
        }
        throw new IllegalStateException("Aucune salle disponible dans la base");
    }

    public static LocalDate dateUnique() {
        return LocalDate.now().plusDays(500 + (System.nanoTime() / 1000) % 3000);
    }
}
