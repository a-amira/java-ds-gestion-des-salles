package ma.ensa.reservation.ui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            System.err.println("Apparence systeme indisponible");
        }
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
