package ma.ensa.reservation.ui;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.model.Salle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

public class ReservationPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final transient ReservationClient client;
    private final JTextField champRecherche = new JTextField(24);
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Salle", "Utilisateur", "Date", "Debut", "Fin", "Motif", "Statut"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private transient List<Reservation> donnees = List.of();

    public ReservationPanel(ReservationClient client) {
        super(new BorderLayout(8, 8));
        this.client = client;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JButton rechercher = new JButton("Rechercher");
        JButton tout = new JButton("Tout afficher");
        rechercher.addActionListener(e -> charger(champRecherche.getText().trim()));
        champRecherche.addActionListener(e -> charger(champRecherche.getText().trim()));
        tout.addActionListener(e -> {
            champRecherche.setText("");
            charger("");
        });
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.add(new JLabel("Recherche :"));
        haut.add(champRecherche);
        haut.add(rechercher);
        haut.add(tout);
        add(haut, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton ajouter = new JButton("Ajouter");
        JButton modifier = new JButton("Modifier");
        JButton annuler = new JButton("Annuler la reservation");
        JButton supprimer = new JButton("Supprimer");
        JButton actualiser = new JButton("Actualiser");
        ajouter.addActionListener(e -> ajouter());
        modifier.addActionListener(e -> modifier());
        annuler.addActionListener(e -> annulerReservation());
        supprimer.addActionListener(e -> supprimer());
        actualiser.addActionListener(e -> rafraichir());
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        bas.add(ajouter);
        bas.add(modifier);
        bas.add(annuler);
        bas.add(supprimer);
        bas.add(actualiser);
        add(bas, BorderLayout.SOUTH);
    }

    @Override
    public void rafraichir() {
        charger(champRecherche.getText().trim());
    }

    private void charger(String critere) {
        AsyncTask.executer(this,
                () -> critere.isEmpty() ? client.listerReservations() : client.rechercherReservations(critere),
                this::afficher);
    }

    private void afficher(List<Reservation> liste) {
        donnees = liste;
        modele.setRowCount(0);
        for (Reservation r : liste) {
            modele.addRow(new Object[]{r.getId(), r.getNomSalle(), r.getNomUtilisateur(), r.getDate(),
                    r.getHeureDebut(), r.getHeureFin(), r.getMotif(), r.getStatut()});
        }
    }

    private Reservation selection() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Selectionnez d'abord une reservation", "Information",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int id = (Integer) modele.getValueAt(table.convertRowIndexToModel(ligne), 0);
        return donnees.stream().filter(r -> r.getId() == id).findFirst().orElse(null);
    }

    private void ajouter() {
        AsyncTask.executer(this, client::listerSalles, salles -> {
            Reservation r = new ReservationDialog(SwingUtilities.getWindowAncestor(this), salles, null).afficher();
            if (r != null) {
                AsyncTask.executer(this, () -> client.ajouterReservation(r), saved -> {
                    JOptionPane.showMessageDialog(this, "Reservation ajoutee avec succes", "Reservation",
                            JOptionPane.INFORMATION_MESSAGE);
                    rafraichir();
                });
            }
        });
    }

    private void modifier() {
        Reservation choisie = selection();
        if (choisie == null) {
            return;
        }
        if (!Reservation.STATUT_CONFIRMEE.equals(choisie.getStatut())) {
            JOptionPane.showMessageDialog(this, "Une reservation annulee ne peut pas etre modifiee", "Information",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        AsyncTask.executer(this, client::listerSalles, salles -> {
            Reservation r = new ReservationDialog(SwingUtilities.getWindowAncestor(this), salles, choisie).afficher();
            if (r != null) {
                AsyncTask.executer(this, () -> client.modifierReservation(r), saved -> {
                    JOptionPane.showMessageDialog(this, "Reservation modifiee avec succes", "Reservation",
                            JOptionPane.INFORMATION_MESSAGE);
                    rafraichir();
                });
            }
        });
    }

    private void annulerReservation() {
        Reservation choisie = selection();
        if (choisie == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Annuler la reservation " + choisie.getId() + " ?", "Confirmation",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            AsyncTask.executer(this, () -> {
                client.annulerReservation(choisie.getId());
                return Boolean.TRUE;
            }, ok -> rafraichir());
        }
    }

    private void supprimer() {
        Reservation choisie = selection();
        if (choisie == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Supprimer definitivement la reservation " + choisie.getId() + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            AsyncTask.executer(this, () -> {
                client.supprimerReservation(choisie.getId());
                return Boolean.TRUE;
            }, ok -> rafraichir());
        }
    }
}
