package ma.ensa.reservation.dao;

import ma.ensa.reservation.model.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UtilisateurDAO {

    public Utilisateur authentifier(String email, String motDePasseHache) throws SQLException {
        String sql = "SELECT id, nom, email, role FROM Utilisateur WHERE email = ? AND motDePasse = ?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, motDePasseHache);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Utilisateur(rs.getInt("id"), rs.getString("nom"), rs.getString("email"),
                            rs.getString("role"));
                }
                return null;
            }
        }
    }
}
