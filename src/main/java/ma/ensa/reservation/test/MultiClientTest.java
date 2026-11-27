package ma.ensa.reservation.test;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.server.ReservationServer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public final class MultiClientTest {

    private MultiClientTest() {
    }

    public static void executer(ReservationServer serveur, int port) {
        TestSupport.titre("Test 2 : connexion simultanee de trois clients");
        int nombre = 3;
        List<ReservationClient> clients = new ArrayList<>();
        AtomicInteger reussis = new AtomicInteger();
        CountDownLatch connectes = new CountDownLatch(nombre);
        CountDownLatch fin = new CountDownLatch(nombre);
        CountDownLatch liberation = new CountDownLatch(1);
        try {
            for (int i = 0; i < nombre; i++) {
                Thread t = new Thread(() -> {
                    ReservationClient client = new ReservationClient("localhost", port);
                    try {
                        client.connecter();
                        client.login(TestSupport.utilisateurEmail(), TestSupport.utilisateurMotDePasse());
                        synchronized (clients) {
                            clients.add(client);
                        }
                        connectes.countDown();
                        liberation.await();
                        if (!client.listerSalles().isEmpty()) {
                            reussis.incrementAndGet();
                        }
                    } catch (Exception e) {
                        TestSupport.erreur("Client simultane", e);
                    } finally {
                        fin.countDown();
                    }
                });
                t.start();
            }
            connectes.await();
            TestSupport.verifier("Au moins 3 clients connectes simultanement au serveur",
                    serveur.getNombreClients() >= nombre);
            liberation.countDown();
            fin.await();
            TestSupport.verifier("Les 3 clients obtiennent une reponse en parallele", reussis.get() == nombre);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            for (ReservationClient c : clients) {
                c.close();
            }
        }
    }
}
