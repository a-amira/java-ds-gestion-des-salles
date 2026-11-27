package ma.ensa.reservation.test;

import ma.ensa.reservation.server.ReservationServer;

public final class AllTests {

    private AllTests() {
    }

    public static void main(String[] args) throws Exception {
        int port = TestSupport.portTest();
        ReservationServer serveur = new ReservationServer(port);
        serveur.demarrer();
        try {
            AuthentificationCrudTest.executer(port);
            MultiClientTest.executer(serveur, port);
            ReservationsConcurrentesTest.executer(port);
            FichiersTest.executer(port);
        } finally {
            serveur.arreter();
        }
        PerteConnexionTest.executer(port + 1);
        int echecs = TestSupport.resumer();
        System.exit(echecs == 0 ? 0 : 1);
    }
}
