package ma.ensa.reservation.ui;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.model.Statistiques;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Map;

public class DashboardPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final transient ReservationClient client;
    private final JLabel total = creerValeur();
    private final JLabel confirmees = creerValeur();
    private final JLabel annulees = creerValeur();
    private final JLabel aujourdhui = creerValeur();
    private final JLabel salles = creerValeur();
    private final JLabel disponibles = creerValeur();
    private final DefaultTableModel modeleSalles = new DefaultTableModel(
            new Object[]{"Salle", "Reservations confirmees"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public DashboardPanel(ReservationClient client) {
        super(new BorderLayout(10, 10));
        this.client = client;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel cartes = new JPanel(new GridLayout(2, 3, 12, 12));
        cartes.add(creerCarte("Reservations (total)", total));
        cartes.add(creerCarte("Reservations confirmees", confirmees));
        cartes.add(creerCarte("Reservations annulees", annulees));
        cartes.add(creerCarte("Reservations aujourd'hui", aujourdhui));
        cartes.add(creerCarte("Salles (total)", salles));
        cartes.add(creerCarte("Salles disponibles", disponibles));
        add(cartes, BorderLayout.NORTH);

        JScrollPane defilement = new JScrollPane(new JTable(modeleSalles));
        defilement.setBorder(BorderFactory.createTitledBorder("Reservations confirmees par salle"));
        add(defilement, BorderLayout.CENTER);

        JButton actualiser = new JButton("Actualiser");
        actualiser.addActionListener(e -> rafraichir());
        JPanel bas = new JPanel();
        bas.add(actualiser);
        add(bas, BorderLayout.SOUTH);
    }

    private static JLabel creerValeur() {
        JLabel label = new JLabel("-", SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 28f));
        return label;
    }

    private static JPanel creerCarte(String titre, JLabel valeur) {
        JPanel carte = new JPanel(new BorderLayout());
        carte.setBorder(BorderFactory.createTitledBorder(titre));
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    @Override
    public void rafraichir() {
        AsyncTask.executer(this, client::statistiques, this::afficher);
    }

    private void afficher(Statistiques st) {
        total.setText(String.valueOf(st.getTotalReservations()));
        confirmees.setText(String.valueOf(st.getReservationsConfirmees()));
        annulees.setText(String.valueOf(st.getReservationsAnnulees()));
        aujourdhui.setText(String.valueOf(st.getReservationsAujourdhui()));
        salles.setText(String.valueOf(st.getTotalSalles()));
        disponibles.setText(String.valueOf(st.getSallesDisponibles()));
        modeleSalles.setRowCount(0);
        for (Map.Entry<String, Integer> e : st.getReservationsParSalle().entrySet()) {
            modeleSalles.addRow(new Object[]{e.getKey(), e.getValue()});
        }
    }
}
