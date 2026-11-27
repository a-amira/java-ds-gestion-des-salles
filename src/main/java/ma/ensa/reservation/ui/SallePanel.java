package ma.ensa.reservation.ui;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.model.Salle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

public class SallePanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final transient ReservationClient client;
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Type", "Capacite", "Disponible"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private transient List<Salle> donnees = List.of();

    public SallePanel(ReservationClient client) {
        super(new BorderLayout(8, 8));
        this.client = client;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton ajouter = new JButton("Ajouter une salle");
        JButton modifier = new JButton("Modifier");
        JButton supprimer = new JButton("Supprimer");
        JButton actualiser = new JButton("Actualiser");
        ajouter.addActionListener(e -> ajouter());
        modifier.addActionListener(e -> modifier());
        supprimer.addActionListener(e -> supprimer());
        actualiser.addActionListener(e -> rafraichir());
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        bas.add(ajouter);
        bas.add(modifier);
        bas.add(supprimer);
        bas.add(actualiser);
        add(bas, BorderLayout.SOUTH);
    }

    @Override
    public void rafraichir() {
        AsyncTask.executer(this, client::listerSalles, this::afficher);
    }

    private void afficher(List<Salle> salles) {
        donnees = salles;
        modele.setRowCount(0);
        for (Salle s : salles) {
            modele.addRow(new Object[]{s.getId(), s.getNom(), s.getType(), s.getCapacite(),
                    s.isDisponible() ? "Oui" : "Non"});
        }
    }

    private Salle selection() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Selectionnez d'abord une salle", "Information",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int id = (Integer) modele.getValueAt(table.convertRowIndexToModel(ligne), 0);
        return donnees.stream().filter(s -> s.getId() == id).findFirst().orElse(null);
    }

    private void ajouter() {
        Salle s = new SalleDialog(SwingUtilities.getWindowAncestor(this), null).afficher();
        if (s != null) {
            AsyncTask.executer(this, () -> client.ajouterSalle(s), saved -> rafraichir());
        }
    }

    private void modifier() {
        Salle choisie = selection();
        if (choisie == null) {
            return;
        }
        Salle s = new SalleDialog(SwingUtilities.getWindowAncestor(this), choisie).afficher();
        if (s != null) {
            AsyncTask.executer(this, () -> client.modifierSalle(s), saved -> rafraichir());
        }
    }

    private void supprimer() {
        Salle choisie = selection();
        if (choisie == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Supprimer la salle " + choisie.getNom() + " ?", "Confirmation",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            AsyncTask.executer(this, () -> {
                client.supprimerSalle(choisie.getId());
                return Boolean.TRUE;
            }, ok -> rafraichir());
        }
    }
}
