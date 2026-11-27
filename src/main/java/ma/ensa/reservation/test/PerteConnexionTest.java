package ma.ensa.reservation.test;

import ma.ensa.reservation.client.ConnectionLostException;
import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.server.ReservationServer;

public final class PerteConnexionTest {

    private PerteConnexionTest() {
    }

    public static void executer(int port) {
        TestSupport.titre("Test 5 : perte de connexion avec le serveur");
        ReservationServer serveurTemporaire = new ReservationServer(port);
        ReservationClient client = new ReservationClient("localhost", port);
        try {
            serveurTemporaire.demarrer();
            client.connecter();
            client.login(TestSupport.utilisateurEmail(), TestSupport.utilisateurMotDePasse());
            TestSupport.verifier("Client connecte au serveur temporaire", client.isConnecte());

            serveurTemporaire.arreter();
            Thread.sleep(300);

            boolean perte = false;
            try {
                client.listerSalles();
            } catch (ConnectionLostException e) {
                perte = true;
            }
            TestSupport.verifier("Le client detecte la perte de connexion (ConnectionLostException)", perte);
            TestSupport.verifier("Le client est marque deconnecte", !client.isConnecte());

            boolean encoreRefuse = false;
            try {
                client.listerReservations();
            } catch (ConnectionLostException e) {
                encoreRefuse = true;
            }
            TestSupport.verifier("Les appels suivants echouent proprement sans blocage", encoreRefuse);

            boolean reconnexionImpossible = false;
            try {
                client.connecter();
            } catch (ConnectionLostException e) {
                reconnexionImpossible = true;
            }
            TestSupport.verifier("La reconnexion echoue tant que le serveur est arrete", reconnexionImpossible);
        } catch (Exception e) {
            TestSupport.erreur("Perte de connexion", e);
        } finally {
            serveurTemporaire.arreter();
            client.close();
        }
    }
}
