package ma.ensa.reservation.ui;

import ma.ensa.reservation.client.ConnectionLostException;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class AsyncTask {

    private static Runnable actionPerteConnexion;

    private AsyncTask() {
    }

    public static void definirActionPerteConnexion(Runnable action) {
        actionPerteConnexion = action;
    }

    public static <T> void executer(Component parent, Callable<T> travail, Consumer<T> succes) {
        executer(parent, travail, succes, null);
    }

    public static <T> void executer(Component parent, Callable<T> travail, Consumer<T> succes, Runnable apres) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return travail.call();
            }

            @Override
            protected void done() {
                try {
                    succes.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    traiterErreur(parent, e.getCause());
                } finally {
                    if (apres != null) {
                        apres.run();
                    }
                }
            }
        }.execute();
    }

    private static void traiterErreur(Component parent, Throwable cause) {
        if (cause instanceof ConnectionLostException) {
            JOptionPane.showMessageDialog(parent, cause.getMessage()
                            + "\nVeuillez vous reconnecter lorsque le serveur sera de nouveau disponible.",
                    "Connexion perdue", JOptionPane.ERROR_MESSAGE);
            if (actionPerteConnexion != null) {
                actionPerteConnexion.run();
            }
        } else {
            String message = cause.getMessage() != null ? cause.getMessage() : cause.toString();
            JOptionPane.showMessageDialog(parent, message, "Erreur", JOptionPane.WARNING_MESSAGE);
        }
    }
}
