package ma.ensa.reservation.test;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.client.ServiceException;
import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.model.Salle;
import ma.ensa.reservation.model.Utilisateur;
import ma.ensa.reservation.network.Operation;
import ma.ensa.reservation.network.Request;
import ma.ensa.reservation.network.Response;

import java.time.LocalTime;

public final class AuthentificationCrudTest {

    private AuthentificationCrudTest() {
    }

    public static void executer(int port) {
        TestSupport.titre("Test 1 : authentification et operations CRUD");
        try (ReservationClient client = new ReservationClient("localhost", port)) {
            client.connecter();

            Response sansAuth = client.envoyer(new Request(Operation.LIST_SALLES));
            TestSupport.verifier("Operation refusee sans authentification", !sansAuth.isSuccess());

            boolean refuse = false;
            try {
                client.login(TestSupport.utilisateurEmail(), "mot-de-passe-incorrect");
            } catch (ServiceException e) {
                refuse = true;
            }
            TestSupport.verifier("Authentification refusee avec un mauvais mot de passe", refuse);

            Utilisateur u = client.login(TestSupport.utilisateurEmail(), TestSupport.utilisateurMotDePasse());
            TestSupport.verifier("Authentification reussie", u != null && u.getId() > 0);
            TestSupport.verifier("Role utilisateur standard", u != null && !u.isAdmin());

            Salle salle = TestSupport.premiereSalleDisponible(client);
            TestSupport.verifier("Consultation des salles", !client.listerSalles().isEmpty());

            Reservation r = new Reservation();
            r.setIdSalle(salle.getId());
            r.setDate(TestSupport.dateUnique());
            r.setHeureDebut(LocalTime.of(8, 0));
            r.setHeureFin(LocalTime.of(9, 30));
            r.setMotif("Test CRUD");
            Reservation creee = client.ajouterReservation(r);
            TestSupport.verifier("Creation d'une reservation", creee != null && creee.getId() > 0);

            boolean presente = client.listerReservations().stream().anyMatch(x -> x.getId() == creee.getId());
            TestSupport.verifier("Lecture de la reservation creee", presente);

            creee.setMotif("Test CRUD modifie");
            Reservation modifiee = client.modifierReservation(creee);
            TestSupport.verifier("Modification de la reservation", "Test CRUD modifie".equals(modifiee.getMotif()));

            TestSupport.verifier("Recherche de reservations",
                    client.rechercherReservations("CRUD modifie").stream().anyMatch(x -> x.getId() == creee.getId()));

            client.annulerReservation(creee.getId());
            Reservation annulee = client.listerReservations().stream().filter(x -> x.getId() == creee.getId())
                    .findFirst().orElse(null);
            TestSupport.verifier("Annulation de la reservation",
                    annulee != null && Reservation.STATUT_ANNULEE.equals(annulee.getStatut()));

            client.supprimerReservation(creee.getId());
            boolean supprimee = client.listerReservations().stream().noneMatch(x -> x.getId() == creee.getId());
            TestSupport.verifier("Suppression de la reservation", supprimee);

            Response interdit = client.envoyer(new Request(Operation.DELETE_SALLE, salle.getId()));
            TestSupport.verifier("Suppression de salle refusee a un utilisateur standard", !interdit.isSuccess());
        } catch (Exception e) {
            TestSupport.erreur("Authentification et CRUD", e);
        }
    }
}
