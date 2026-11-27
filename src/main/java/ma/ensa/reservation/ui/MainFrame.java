package ma.ensa.reservation.ui;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.model.Utilisateur;
import ma.ensa.reservation.utils.CsvExporter;
import ma.ensa.reservation.utils.SerializationUtil;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient ReservationClient client;
    private final Utilisateur utilisateur;
    private final JTabbedPane onglets = new JTabbedPane();

    public MainFrame(ReservationClient client, Utilisateur utilisateur) {
        super("Reservation de salles");
        this.client = client;
        this.utilisateur = utilisateur;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(980, 640);
        setMinimumSize(new Dimension(800, 520));
        setLocationRelativeTo(null);

        JLabel entete = new JLabel("  Connecte : " + utilisateur.getNom() + " - " + utilisateur.getRole());
        entete.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        onglets.addTab("Tableau de bord", new DashboardPanel(client));
        onglets.addTab("Reservations", new ReservationPanel(client));
        if (utilisateur.isAdmin()) {
            onglets.addTab("Administration des salles", new SallePanel(client));
        }
        onglets.addChangeListener(e -> {
            if (onglets.getSelectedComponent() instanceof Refreshable r) {
                r.rafraichir();
            }
        });

        setJMenuBar(creerMenu());
        add(entete, BorderLayout.NORTH);
        add(onglets, BorderLayout.CENTER);

        AsyncTask.definirActionPerteConnexion(this::retourConnexion);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                quitter();
            }
        });
        if (onglets.getSelectedComponent() instanceof Refreshable r) {
            r.rafraichir();
        }
    }

    private JMenuBar creerMenu() {
        JMenuBar barre = new JMenuBar();
        JMenu fichier = new JMenu("Fichier");
        JMenuItem exporter = new JMenuItem("Exporter les reservations (CSV)...");
        JMenuItem sauvegarder = new JMenuItem("Sauvegarder les reservations (binaire)...");
        JMenuItem lire = new JMenuItem("Lire une sauvegarde binaire...");
        JMenuItem deconnexion = new JMenuItem("Deconnexion");
        JMenuItem quitter = new JMenuItem("Quitter");
        exporter.addActionListener(e -> exporterCsv());
        sauvegarder.addActionListener(e -> sauvegarderBinaire());
        lire.addActionListener(e -> lireSauvegarde());
        deconnexion.addActionListener(e -> {
            client.close();
            retourConnexion();
        });
        quitter.addActionListener(e -> quitter());
        fichier.add(exporter);
        fichier.add(sauvegarder);
        fichier.add(lire);
        fichier.addSeparator();
        fichier.add(deconnexion);
        fichier.add(quitter);
        barre.add(fichier);
        return barre;
    }

    private File choisirFichier(String nomParDefaut, boolean ouverture) {
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setSelectedFile(new File(nomParDefaut));
        int choix = ouverture ? chooser.showOpenDialog(this) : chooser.showSaveDialog(this);
        return choix == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile() : null;
    }

    private void exporterCsv() {
        File fichier = choisirFichier("reservations.csv", false);
        if (fichier == null) {
            return;
        }
        AsyncTask.executer(this, () -> {
            List<Reservation> liste = client.listerReservations();
            CsvExporter.exporter(liste, fichier.toPath());
            return liste.size();
        }, n -> JOptionPane.showMessageDialog(this, n + " reservation(s) exportee(s) vers\n" + fichier.getAbsolutePath(),
                "Export CSV", JOptionPane.INFORMATION_MESSAGE));
    }

    private void sauvegarderBinaire() {
        File fichier = choisirFichier("reservations.dat", false);
        if (fichier == null) {
            return;
        }
        AsyncTask.executer(this, () -> {
            List<Reservation> liste = client.listerReservations();
            SerializationUtil.sauvegarder(liste, fichier.toPath());
            return liste.size();
        }, n -> JOptionPane.showMessageDialog(this, n + " reservation(s) sauvegardee(s) dans\n" + fichier.getAbsolutePath(),
                "Sauvegarde binaire", JOptionPane.INFORMATION_MESSAGE));
    }

    private void lireSauvegarde() {
        File fichier = choisirFichier("reservations.dat", true);
        if (fichier == null) {
            return;
        }
        Path chemin = fichier.toPath();
        AsyncTask.executer(this, () -> SerializationUtil.lire(chemin), this::afficherSauvegarde);
    }

    private void afficherSauvegarde(List<Reservation> liste) {
        DefaultTableModel modele = new DefaultTableModel(
                new Object[]{"ID", "Salle", "Utilisateur", "Date", "Debut", "Fin", "Motif", "Statut"}, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Reservation r : liste) {
            modele.addRow(new Object[]{r.getId(), r.getNomSalle(), r.getNomUtilisateur(), r.getDate(),
                    r.getHeureDebut(), r.getHeureFin(), r.getMotif(), r.getStatut()});
        }
        JDialog dialogue = new JDialog(this, "Contenu de la sauvegarde (" + liste.size() + ")", true);
        dialogue.add(new JScrollPane(new JTable(modele)));
        dialogue.setSize(800, 400);
        dialogue.setLocationRelativeTo(this);
        dialogue.setVisible(true);
    }

    private void retourConnexion() {
        AsyncTask.definirActionPerteConnexion(null);
        dispose();
        new LoginFrame().setVisible(true);
    }

    private void quitter() {
        AsyncTask.definirActionPerteConnexion(null);
        client.close();
        dispose();
        System.exit(0);
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }
}
