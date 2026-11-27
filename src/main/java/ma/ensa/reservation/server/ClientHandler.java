package ma.ensa.reservation.server;

import ma.ensa.reservation.dao.ConflitReservationException;
import ma.ensa.reservation.dao.ReservationDAO;
import ma.ensa.reservation.dao.SalleDAO;
import ma.ensa.reservation.dao.UtilisateurDAO;
import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.model.Salle;
import ma.ensa.reservation.model.Utilisateur;
import ma.ensa.reservation.network.Operation;
import ma.ensa.reservation.network.Request;
import ma.ensa.reservation.network.Response;
import ma.ensa.reservation.utils.FileLogger;
import ma.ensa.reservation.utils.PasswordUtil;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.ArrayList;

public class ClientHandler implements Runnable {

    private static final Object VERROU_RESERVATIONS = new Object();

    private final Socket socket;
    private final ReservationServer serveur;
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final SalleDAO salleDAO = new SalleDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private Utilisateur utilisateur;

    public ClientHandler(Socket socket, ReservationServer serveur) {
        this.socket = socket;
        this.serveur = serveur;
    }

    @Override
    public void run() {
        String origine = String.valueOf(socket.getRemoteSocketAddress());
        FileLogger.log(origine, "CONNEXION", "Client connecte");
        try (Socket s = socket) {
            ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(s.getInputStream());
            boolean continuer = true;
            while (continuer && !s.isClosed()) {
                Request requete = (Request) in.readObject();
                Response reponse = traiter(requete);
                out.reset();
                out.writeObject(reponse);
                out.flush();
                continuer = requete.getOperation() != Operation.LOGOUT;
            }
        } catch (EOFException | SocketException e) {
            FileLogger.log(nomUtilisateur(origine), "DECONNEXION", "Connexion fermee");
        } catch (IOException | ClassNotFoundException e) {
            FileLogger.log(nomUtilisateur(origine), "ERREUR", e.getMessage());
        } finally {
            serveur.retirer(this);
            FileLogger.log(nomUtilisateur(origine), "FIN_SESSION", "Thread client termine");
        }
    }

    public void fermer() {
        try {
            socket.close();
        } catch (IOException ignored) {
            return;
        }
    }

    private String nomUtilisateur(String defaut) {
        return utilisateur != null ? utilisateur.getEmail() : defaut;
    }

    private Response traiter(Request requete) {
        Operation operation = requete.getOperation();
        if (operation == null) {
            return Response.fail("Operation invalide");
        }
        String acteur = nomUtilisateur(requete.getEmail() != null ? requete.getEmail() : "anonyme");
        Response reponse;
        try {
            if (operation != Operation.LOGIN && operation != Operation.LOGOUT && utilisateur == null) {
                reponse = Response.fail("Authentification requise");
            } else {
                reponse = switch (operation) {
                    case LOGIN -> authentifier(requete);
                    case LOGOUT -> Response.ok("Deconnexion effectuee", null);
                    case LIST_SALLES -> Response.ok("Salles chargees", new ArrayList<>(salleDAO.findAll()));
                    case LIST_RESERVATIONS -> Response.ok("Reservations chargees",
                            new ArrayList<>(reservationDAO.findAll(filtreUtilisateur())));
                    case SEARCH_RESERVATIONS -> Response.ok("Recherche effectuee", new ArrayList<>(
                            reservationDAO.rechercher(String.valueOf(requete.getPayload()), filtreUtilisateur())));
                    case ADD_RESERVATION -> ajouterReservation((Reservation) requete.getPayload());
                    case UPDATE_RESERVATION -> modifierReservation((Reservation) requete.getPayload());
                    case CANCEL_RESERVATION -> annulerReservation((Integer) requete.getPayload());
                    case DELETE_RESERVATION -> supprimerReservation((Integer) requete.getPayload());
                    case STATISTICS -> Response.ok("Statistiques chargees",
                            reservationDAO.statistiques(filtreUtilisateur()));
                    case ADD_SALLE -> ajouterSalle((Salle) requete.getPayload());
                    case UPDATE_SALLE -> modifierSalle((Salle) requete.getPayload());
                    case DELETE_SALLE -> supprimerSalle((Integer) requete.getPayload());
                };
            }
        } catch (ConflitReservationException e) {
            reponse = Response.fail(e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            reponse = Response.fail("Operation refusee par la base de donnees (contrainte d'integrite)");
        } catch (SQLException e) {
            reponse = Response.fail("Erreur base de donnees : " + e.getMessage());
        } catch (ClassCastException | NullPointerException e) {
            reponse = Response.fail("Requete invalide");
        }
        FileLogger.log(nomUtilisateur(acteur), operation.name(),
                reponse.isSuccess() ? "SUCCES" : "ECHEC - " + reponse.getMessage());
        return reponse;
    }

    private Integer filtreUtilisateur() {
        return utilisateur.isAdmin() ? null : utilisateur.getId();
    }

    private Response authentifier(Request requete) throws SQLException {
        if (requete.getEmail() == null || requete.getMotDePasse() == null) {
            return Response.fail("Email et mot de passe obligatoires");
        }
        Utilisateur u = utilisateurDAO.authentifier(requete.getEmail().trim(),
                PasswordUtil.hash(requete.getMotDePasse()));
        if (u == null) {
            return Response.fail("Email ou mot de passe incorrect");
        }
        this.utilisateur = u;
        return Response.ok("Authentification reussie", u);
    }

    private String valider(Reservation r) {
        if (r == null || r.getDate() == null || r.getHeureDebut() == null || r.getHeureFin() == null) {
            return "Date et horaires obligatoires";
        }
        if (!r.getHeureDebut().isBefore(r.getHeureFin())) {
            return "L'heure de debut doit etre anterieure a l'heure de fin";
        }
        if (r.getDate().isBefore(LocalDate.now())) {
            return "La date ne peut pas etre dans le passe";
        }
        if (r.getMotif() == null || r.getMotif().isBlank()) {
            return "Le motif est obligatoire";
        }
        return null;
    }

    private Response ajouterReservation(Reservation r) throws SQLException, ConflitReservationException {
        String erreur = valider(r);
        if (erreur != null) {
            return Response.fail(erreur);
        }
        r.setIdUtilisateur(utilisateur.getId());
        int id;
        synchronized (VERROU_RESERVATIONS) {
            id = reservationDAO.insert(r);
        }
        return Response.ok("Reservation ajoutee", reservationDAO.findById(id));
    }

    private Response modifierReservation(Reservation r) throws SQLException, ConflitReservationException {
        String erreur = valider(r);
        if (erreur != null) {
            return Response.fail(erreur);
        }
        Reservation existante = reservationDAO.findById(r.getId());
        Response controle = controler(existante);
        if (controle != null) {
            return controle;
        }
        if (!Reservation.STATUT_CONFIRMEE.equals(existante.getStatut())) {
            return Response.fail("Une reservation annulee ne peut pas etre modifiee");
        }
        synchronized (VERROU_RESERVATIONS) {
            reservationDAO.update(r);
        }
        return Response.ok("Reservation modifiee", reservationDAO.findById(r.getId()));
    }

    private Response annulerReservation(Integer id) throws SQLException {
        Reservation existante = reservationDAO.findById(id);
        Response controle = controler(existante);
        if (controle != null) {
            return controle;
        }
        synchronized (VERROU_RESERVATIONS) {
            reservationDAO.annulerReservation(id);
        }
        return Response.ok("Reservation annulee", null);
    }

    private Response supprimerReservation(Integer id) throws SQLException {
        Reservation existante = reservationDAO.findById(id);
        Response controle = controler(existante);
        if (controle != null) {
            return controle;
        }
        synchronized (VERROU_RESERVATIONS) {
            reservationDAO.delete(id);
        }
        return Response.ok("Reservation supprimee", null);
    }

    private Response controler(Reservation existante) {
        if (existante == null) {
            return Response.fail("Reservation introuvable");
        }
        if (!utilisateur.isAdmin() && existante.getIdUtilisateur() != utilisateur.getId()) {
            return Response.fail("Acces refuse : cette reservation appartient a un autre utilisateur");
        }
        return null;
    }

    private Response exigerAdmin() {
        return utilisateur.isAdmin() ? null : Response.fail("Acces refuse : droits administrateur requis");
    }

    private String validerSalle(Salle s) {
        if (s == null || s.getNom() == null || s.getNom().isBlank() || s.getType() == null
                || s.getType().isBlank()) {
            return "Nom et type de la salle obligatoires";
        }
        if (s.getCapacite() <= 0) {
            return "La capacite doit etre positive";
        }
        return null;
    }

    private Response ajouterSalle(Salle s) throws SQLException {
        Response refus = exigerAdmin();
        if (refus != null) {
            return refus;
        }
        String erreur = validerSalle(s);
        if (erreur != null) {
            return Response.fail(erreur);
        }
        int id = salleDAO.insert(s);
        return Response.ok("Salle ajoutee", salleDAO.findById(id));
    }

    private Response modifierSalle(Salle s) throws SQLException {
        Response refus = exigerAdmin();
        if (refus != null) {
            return refus;
        }
        String erreur = validerSalle(s);
        if (erreur != null) {
            return Response.fail(erreur);
        }
        if (!salleDAO.update(s)) {
            return Response.fail("Salle introuvable");
        }
        return Response.ok("Salle modifiee", salleDAO.findById(s.getId()));
    }

    private Response supprimerSalle(Integer id) throws SQLException {
        Response refus = exigerAdmin();
        if (refus != null) {
            return refus;
        }
        try {
            if (!salleDAO.delete(id)) {
                return Response.fail("Salle introuvable");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            return Response.fail("Suppression impossible : la salle est liee a des reservations");
        }
        return Response.ok("Salle supprimee", null);
    }
}
