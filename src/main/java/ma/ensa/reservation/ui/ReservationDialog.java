package ma.ensa.reservation.ui;

import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.model.Salle;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

public class ReservationDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JComboBox<Salle> comboSalle = new JComboBox<>();
    private final JTextField champDate = new JTextField(12);
    private final JTextField champDebut = new JTextField(8);
    private final JTextField champFin = new JTextField(8);
    private final JTextField champMotif = new JTextField(22);
    private final Reservation existante;
    private Reservation resultat;

    public ReservationDialog(Window parent, List<Salle> salles, Reservation existante) {
        super(parent, existante == null ? "Nouvelle reservation" : "Modifier la reservation",
                ModalityType.APPLICATION_MODAL);
        this.existante = existante;
        for (Salle s : salles) {
            if (s.isDisponible() || (existante != null && s.getId() == existante.getIdSalle())) {
                comboSalle.addItem(s);
            }
        }
        if (existante != null) {
            for (int i = 0; i < comboSalle.getItemCount(); i++) {
                if (comboSalle.getItemAt(i).getId() == existante.getIdSalle()) {
                    comboSalle.setSelectedIndex(i);
                }
            }
            champDate.setText(String.valueOf(existante.getDate()));
            champDebut.setText(String.valueOf(existante.getHeureDebut()));
            champFin.setText(String.valueOf(existante.getHeureFin()));
            champMotif.setText(existante.getMotif());
        } else {
            champDate.setText(String.valueOf(LocalDate.now().plusDays(1)));
            champDebut.setText("09:00");
            champFin.setText("10:00");
        }

        JPanel contenu = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 8, 5, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        ajouterLigne(contenu, g, 0, "Salle :", comboSalle);
        ajouterLigne(contenu, g, 1, "Date (aaaa-mm-jj) :", champDate);
        ajouterLigne(contenu, g, 2, "Heure de debut (hh:mm) :", champDebut);
        ajouterLigne(contenu, g, 3, "Heure de fin (hh:mm) :", champFin);
        ajouterLigne(contenu, g, 4, "Motif :", champMotif);

        JButton valider = new JButton("Valider");
        JButton annuler = new JButton("Annuler");
        valider.addActionListener(e -> valider());
        annuler.addActionListener(e -> dispose());
        JPanel boutons = new JPanel();
        boutons.add(valider);
        boutons.add(annuler);
        g.gridx = 0;
        g.gridy = 5;
        g.gridwidth = 2;
        contenu.add(boutons, g);

        setContentPane(contenu);
        getRootPane().setDefaultButton(valider);
        pack();
        setLocationRelativeTo(parent);
    }

    private void ajouterLigne(JPanel panneau, GridBagConstraints g, int ligne, String libelle,
                              java.awt.Component champ) {
        g.gridwidth = 1;
        g.gridy = ligne;
        g.gridx = 0;
        panneau.add(new JLabel(libelle), g);
        g.gridx = 1;
        panneau.add(champ, g);
    }

    private void valider() {
        try {
            Salle salle = (Salle) comboSalle.getSelectedItem();
            if (salle == null) {
                throw new IllegalArgumentException("Aucune salle disponible");
            }
            Reservation r = new Reservation();
            if (existante != null) {
                r.setId(existante.getId());
                r.setIdUtilisateur(existante.getIdUtilisateur());
                r.setStatut(existante.getStatut());
            }
            r.setIdSalle(salle.getId());
            r.setNomSalle(salle.getNom());
            r.setDate(LocalDate.parse(champDate.getText().trim()));
            r.setHeureDebut(LocalTime.parse(champDebut.getText().trim()));
            r.setHeureFin(LocalTime.parse(champFin.getText().trim()));
            r.setMotif(champMotif.getText().trim());
            if (!r.getHeureDebut().isBefore(r.getHeureFin())) {
                throw new IllegalArgumentException("L'heure de debut doit etre anterieure a l'heure de fin");
            }
            if (r.getMotif().isEmpty()) {
                throw new IllegalArgumentException("Le motif est obligatoire");
            }
            resultat = r;
            dispose();
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Format invalide : date aaaa-mm-jj, heures hh:mm", "Saisie",
                    JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Saisie", JOptionPane.WARNING_MESSAGE);
        }
    }

    public Reservation afficher() {
        setVisible(true);
        return resultat;
    }
}
