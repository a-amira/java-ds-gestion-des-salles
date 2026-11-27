package ma.ensa.reservation.ui;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.model.Utilisateur;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final JTextField champEmail = new JTextField(22);
    private final JPasswordField champMotDePasse = new JPasswordField(22);
    private final JButton boutonConnexion = new JButton("Se connecter");
    private final JLabel etat = new JLabel(" ", SwingConstants.CENTER);

    public LoginFrame() {
        super("Reservation de salles - Authentification");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel contenu = new JPanel(new GridBagLayout());
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel titre = new JLabel("Gestion des reservations de salles", SwingConstants.CENTER);
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 17f));
        g.gridx = 0;
        g.gridy = 0;
        g.gridwidth = 2;
        contenu.add(titre, g);

        g.gridwidth = 1;
        g.gridy = 1;
        contenu.add(new JLabel("Email :"), g);
        g.gridx = 1;
        contenu.add(champEmail, g);

        g.gridx = 0;
        g.gridy = 2;
        contenu.add(new JLabel("Mot de passe :"), g);
        g.gridx = 1;
        contenu.add(champMotDePasse, g);

        g.gridx = 0;
        g.gridy = 3;
        g.gridwidth = 2;
        contenu.add(boutonConnexion, g);

        g.gridy = 4;
        contenu.add(etat, g);

        setContentPane(contenu);
        getRootPane().setDefaultButton(boutonConnexion);
        boutonConnexion.addActionListener(e -> connecter());
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }

    private void connecter() {
        String email = champEmail.getText().trim();
        String motDePasse = new String(champMotDePasse.getPassword());
        if (email.isEmpty() || motDePasse.isEmpty()) {
            etat.setText("Saisissez votre email et votre mot de passe");
            return;
        }
        boutonConnexion.setEnabled(false);
        etat.setText("Connexion en cours...");
        ReservationClient client = new ReservationClient();
        AsyncTask.executer(this, () -> {
            try {
                client.connecter();
                return client.login(email, motDePasse);
            } catch (Exception e) {
                client.close();
                throw e;
            }
        }, utilisateur -> ouvrirTableauDeBord(client, utilisateur), () -> {
            if (isDisplayable()) {
                boutonConnexion.setEnabled(true);
                etat.setText(" ");
            }
        });
    }

    private void ouvrirTableauDeBord(ReservationClient client, Utilisateur utilisateur) {
        dispose();
        new MainFrame(client, utilisateur).setVisible(true);
    }
}
