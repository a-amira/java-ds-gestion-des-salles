package ma.ensa.reservation.ui;

import ma.ensa.reservation.model.Salle;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

public class SalleDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JTextField champNom = new JTextField(20);
    private final JComboBox<String> comboType = new JComboBox<>(new String[]{"COURS", "AMPHI", "LABO", "REUNION"});
    private final JSpinner champCapacite = new JSpinner(new SpinnerNumberModel(30, 1, 1000, 1));
    private final JCheckBox caseDisponible = new JCheckBox("Disponible", true);
    private final Salle existante;
    private Salle resultat;

    public SalleDialog(Window parent, Salle existante) {
        super(parent, existante == null ? "Nouvelle salle" : "Modifier la salle", ModalityType.APPLICATION_MODAL);
        this.existante = existante;
        comboType.setEditable(true);
        if (existante != null) {
            champNom.setText(existante.getNom());
            comboType.setSelectedItem(existante.getType());
            champCapacite.setValue(existante.getCapacite());
            caseDisponible.setSelected(existante.isDisponible());
        }

        JPanel contenu = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 8, 5, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        ajouterLigne(contenu, g, 0, "Nom :", champNom);
        ajouterLigne(contenu, g, 1, "Type :", comboType);
        ajouterLigne(contenu, g, 2, "Capacite :", champCapacite);
        ajouterLigne(contenu, g, 3, "", caseDisponible);

        JButton valider = new JButton("Valider");
        JButton annuler = new JButton("Annuler");
        valider.addActionListener(e -> valider());
        annuler.addActionListener(e -> dispose());
        JPanel boutons = new JPanel();
        boutons.add(valider);
        boutons.add(annuler);
        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 2;
        contenu.add(boutons, g);

        setContentPane(contenu);
        getRootPane().setDefaultButton(valider);
        pack();
        setLocationRelativeTo(parent);
    }

    private void ajouterLigne(JPanel panneau, GridBagConstraints g, int ligne, String libelle, Component champ) {
        g.gridwidth = 1;
        g.gridy = ligne;
        g.gridx = 0;
        panneau.add(new JLabel(libelle), g);
        g.gridx = 1;
        panneau.add(champ, g);
    }

    private void valider() {
        String nom = champNom.getText().trim();
        Object type = comboType.getSelectedItem();
        if (nom.isEmpty() || type == null || type.toString().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nom et type obligatoires", "Saisie", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Salle s = new Salle();
        if (existante != null) {
            s.setId(existante.getId());
        }
        s.setNom(nom);
        s.setType(type.toString().trim().toUpperCase());
        s.setCapacite((Integer) champCapacite.getValue());
        s.setDisponible(caseDisponible.isSelected());
        resultat = s;
        dispose();
    }

    public Salle afficher() {
        setVisible(true);
        return resultat;
    }
}
