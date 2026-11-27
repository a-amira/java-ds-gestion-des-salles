package ma.ensa.reservation.server;

import ma.ensa.reservation.utils.Config;
import ma.ensa.reservation.utils.FileLogger;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class ReservationServer {

    public static final int PORT_PAR_DEFAUT = 5000;

    private final int port;
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private final AtomicInteger compteur = new AtomicInteger();
    private ServerSocket serverSocket;
    private Thread threadAcceptation;
    private volatile boolean actif;

    public ReservationServer() {
        this(PORT_PAR_DEFAUT);
    }

    public ReservationServer(int port) {
        this.port = port;
    }

    public synchronized void demarrer() throws IOException {
        if (actif) {
            return;
        }
        serverSocket = new ServerSocket(port);
        actif = true;
        threadAcceptation = new Thread(this::boucleAcceptation, "serveur-acceptation-" + port);
        threadAcceptation.start();
        FileLogger.log("SERVEUR", "DEMARRAGE", "Ecoute sur le port " + port);
    }

    private void boucleAcceptation() {
        while (actif) {
            try {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket, this);
                clients.add(handler);
                Thread thread = new Thread(handler, "client-" + compteur.incrementAndGet());
                thread.start();
            } catch (IOException e) {
                if (actif) {
                    FileLogger.log("SERVEUR", "ACCEPT", "Erreur : " + e.getMessage());
                }
            }
        }
    }

    public synchronized void arreter() {
        actif = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            actif = false;
        }
        for (ClientHandler handler : clients) {
            handler.fermer();
        }
        clients.clear();
        FileLogger.log("SERVEUR", "ARRET", "Port " + port);
    }

    void retirer(ClientHandler handler) {
        clients.remove(handler);
    }

    public int getNombreClients() {
        return clients.size();
    }

    public int getPort() {
        return port;
    }

    public boolean isActif() {
        return actif;
    }

    public static void main(String[] args) throws IOException {
        int port = Config.getInt("server.port", PORT_PAR_DEFAUT);
        ReservationServer serveur = new ReservationServer(port);
        serveur.demarrer();
        Runtime.getRuntime().addShutdownHook(new Thread(serveur::arreter));
        System.out.println("Serveur de reservations demarre sur le port " + port);
    }
}
