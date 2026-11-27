package ma.ensa.reservation.test;

import ma.ensa.reservation.client.ConnectionLostException;
import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.client.ServiceException;
import ma.ensa.reservation.dao.ConflitReservationException;
import ma.ensa.reservation.dao.ReservationDAO;
import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.model.Salle;
import ma.ensa.reservation.model.Utilisateur;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public final class ReservationsConcurrentesTest {

    private ReservationsConcurrentesTest() {
    }

    public static void executer(int port) {
        TestSupport.titre("Test 3 : reservations concurrentes");
        try (ReservationClient principal = TestSupport.clientConnecte(port, TestSupport.utilisateurEmail(),
                TestSupport.utilisateurMotDePasse())) {
            Salle salle = TestSupport.premiereSalleDisponible(principal);
            testerViaReseau(port, salle);
            testerAuNiveauBase(salle, principal);
        } catch (Exception e) {
            TestSupport.erreur("Reservations concurrentes", e);
        }
    }

    private static void testerViaReseau(int port, Salle salle) throws InterruptedException {
        int nombre = 5;
        LocalDate date = TestSupport.dateUnique();
        AtomicInteger succes = new AtomicInteger();
        AtomicInteger indisponibles = new AtomicInteger();
        List<Integer> idCrees = new ArrayList<>();
        CountDownLatch depart = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < nombre; i++) {
            final int decalage = i;
            Thread t = new Thread(() -> {
                try (ReservationClient client = TestSupport.clientConnecte(port, TestSupport.utilisateurEmail(),
                        TestSupport.utilisateurMotDePasse())) {
                    Reservation r = new Reservation();
                    r.setIdSalle(salle.getId());
                    r.setDate(date);
                    r.setHeureDebut(LocalTime.of(10, 0).plusMinutes(decalage * 15L));
                    r.setHeureFin(LocalTime.of(12, 0).plusMinutes(decalage * 15L));
                    r.setMotif("Concurrence reseau " + decalage);
                    depart.await();
                    try {
                        Reservation creee = client.ajouterReservation(r);
                        succes.incrementAndGet();
                        synchronized (idCrees) {
                            idCrees.add(creee.getId());
                        }
                    } catch (ServiceException e) {
                        if (e.getMessage().toLowerCase().contains("indisponible")) {
                            indisponibles.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    TestSupport.erreur("Client concurrent", e);
                }
            });
            threads.add(t);
            t.start();
        }
        Thread.sleep(500);
        depart.countDown();
        for (Thread t : threads) {
            t.join();
        }
        TestSupport.verifier("Un seul client obtient la reservation (reseau)", succes.get() == 1);
        TestSupport.verifier("Les autres clients recoivent un message d'indisponibilite",
                indisponibles.get() == nombre - 1);
        nettoyer(port, idCrees);
    }

    private static void testerAuNiveauBase(Salle salle, ReservationClient principal) throws Exception {
        Utilisateur u = principal.login(TestSupport.utilisateurEmail(), TestSupport.utilisateurMotDePasse());
        int nombre = 6;
        LocalDate date = TestSupport.dateUnique().plusDays(1);
        AtomicInteger succes = new AtomicInteger();
        AtomicInteger conflits = new AtomicInteger();
        List<Integer> idCrees = new ArrayList<>();
        CountDownLatch depart = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        ReservationDAO dao = new ReservationDAO();
        for (int i = 0; i < nombre; i++) {
            final int decalage = i;
            Thread t = new Thread(() -> {
                Reservation r = new Reservation();
                r.setIdUtilisateur(u.getId());
                r.setIdSalle(salle.getId());
                r.setDate(date);
                r.setHeureDebut(LocalTime.of(14, 0).plusMinutes(decalage * 10L));
                r.setHeureFin(LocalTime.of(16, 0).plusMinutes(decalage * 10L));
                r.setMotif("Concurrence base " + decalage);
                try {
                    depart.await();
                    int id = dao.insert(r);
                    succes.incrementAndGet();
                    synchronized (idCrees) {
                        idCrees.add(id);
                    }
                } catch (ConflitReservationException e) {
                    conflits.incrementAndGet();
                } catch (Exception e) {
                    TestSupport.erreur("Insertion directe concurrente", e);
                }
            });
            threads.add(t);
            t.start();
        }
        Thread.sleep(300);
        depart.countDown();
        for (Thread t : threads) {
            t.join();
        }
        TestSupport.verifier("Garantie au niveau base : une seule insertion sans verrou serveur", succes.get() == 1);
        TestSupport.verifier("Garantie au niveau base : les autres insertions sont rejetees",
                conflits.get() == nombre - 1);
        for (Integer id : idCrees) {
            try {
                dao.delete(id);
            } catch (Exception e) {
                TestSupport.erreur("Nettoyage", e);
            }
        }
    }

    private static void nettoyer(int port, List<Integer> ids) {
        try (ReservationClient client = TestSupport.clientConnecte(port, TestSupport.utilisateurEmail(),
                TestSupport.utilisateurMotDePasse())) {
            for (Integer id : ids) {
                client.supprimerReservation(id);
            }
        } catch (ConnectionLostException | ServiceException e) {
            TestSupport.erreur("Nettoyage", e);
        } catch (Exception e) {
            TestSupport.erreur("Nettoyage", e);
        }
    }
}
