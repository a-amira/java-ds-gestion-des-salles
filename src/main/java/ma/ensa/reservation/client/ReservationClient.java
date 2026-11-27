package ma.ensa.reservation.client;

import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.model.Salle;
import ma.ensa.reservation.model.Statistiques;
import ma.ensa.reservation.model.Utilisateur;
import ma.ensa.reservation.network.Operation;
import ma.ensa.reservation.network.Request;
import ma.ensa.reservation.network.Response;
import ma.ensa.reservation.utils.Config;

import java.io.Closeable;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

public class ReservationClient implements Closeable {

    private static final int DELAI_CONNEXION_MS = 5000;
    private static final int DELAI_REPONSE_MS = 20000;

    private final String hote;
    private final int port;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private boolean connecte;

    public ReservationClient() {
        this(Config.get("server.host", "localhost"), Config.getInt("server.port", 5000));
    }

    public ReservationClient(String hote, int port) {
        this.hote = hote;
        this.port = port;
    }

    public synchronized void connecter() throws ConnectionLostException {
        fermerSilencieusement();
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(hote, port), DELAI_CONNEXION_MS);
            socket.setSoTimeout(DELAI_REPONSE_MS);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());
            connecte = true;
        } catch (IOException e) {
            fermerSilencieusement();
            throw new ConnectionLostException("Impossible de joindre le serveur " + hote + ":" + port, e);
        }
    }

    public synchronized boolean isConnecte() {
        return connecte && socket != null && !socket.isClosed();
    }

    public synchronized Response envoyer(Request requete) throws ConnectionLostException {
        if (!isConnecte()) {
            throw new ConnectionLostException("Connexion au serveur perdue");
        }
        try {
            out.reset();
            out.writeObject(requete);
            out.flush();
            return (Response) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            fermerSilencieusement();
            throw new ConnectionLostException("Connexion au serveur perdue", e);
        }
    }

    private Serializable appeler(Request requete) throws ConnectionLostException, ServiceException {
        Response reponse = envoyer(requete);
        if (!reponse.isSuccess()) {
            throw new ServiceException(reponse.getMessage());
        }
        return reponse.getPayload();
    }

    public Utilisateur login(String email, String motDePasse) throws ConnectionLostException, ServiceException {
        return (Utilisateur) appeler(new Request(Operation.LOGIN, email, motDePasse, null));
    }

    public void logout() {
        try {
            envoyer(new Request(Operation.LOGOUT));
        } catch (ConnectionLostException ignored) {
            return;
        }
    }

    @SuppressWarnings("unchecked")
    public List<Salle> listerSalles() throws ConnectionLostException, ServiceException {
        return (List<Salle>) appeler(new Request(Operation.LIST_SALLES));
    }

    @SuppressWarnings("unchecked")
    public List<Reservation> listerReservations() throws ConnectionLostException, ServiceException {
        return (List<Reservation>) appeler(new Request(Operation.LIST_RESERVATIONS));
    }

    @SuppressWarnings("unchecked")
    public List<Reservation> rechercherReservations(String critere)
            throws ConnectionLostException, ServiceException {
        return (List<Reservation>) appeler(new Request(Operation.SEARCH_RESERVATIONS, critere));
    }

    public Reservation ajouterReservation(Reservation r) throws ConnectionLostException, ServiceException {
        return (Reservation) appeler(new Request(Operation.ADD_RESERVATION, r));
    }

    public Reservation modifierReservation(Reservation r) throws ConnectionLostException, ServiceException {
        return (Reservation) appeler(new Request(Operation.UPDATE_RESERVATION, r));
    }

    public void annulerReservation(int id) throws ConnectionLostException, ServiceException {
        appeler(new Request(Operation.CANCEL_RESERVATION, id));
    }

    public void supprimerReservation(int id) throws ConnectionLostException, ServiceException {
        appeler(new Request(Operation.DELETE_RESERVATION, id));
    }

    public Statistiques statistiques() throws ConnectionLostException, ServiceException {
        return (Statistiques) appeler(new Request(Operation.STATISTICS));
    }

    public Salle ajouterSalle(Salle s) throws ConnectionLostException, ServiceException {
        return (Salle) appeler(new Request(Operation.ADD_SALLE, s));
    }

    public Salle modifierSalle(Salle s) throws ConnectionLostException, ServiceException {
        return (Salle) appeler(new Request(Operation.UPDATE_SALLE, s));
    }

    public void supprimerSalle(int id) throws ConnectionLostException, ServiceException {
        appeler(new Request(Operation.DELETE_SALLE, id));
    }

    private void fermerSilencieusement() {
        connecte = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
            socket = null;
        }
    }

    @Override
    public synchronized void close() {
        if (isConnecte()) {
            logout();
        }
        fermerSilencieusement();
    }
}
