package ma.ensa.reservation.dao;

import ma.ensa.reservation.model.Salle;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SalleDAO {

    private Salle mapper(ResultSet rs) throws SQLException {
        return new Salle(rs.getInt("id"), rs.getString("nom"), rs.getString("type"), rs.getInt("capacite"),
                rs.getBoolean("disponible"));
    }

    public List<Salle> findAll() throws SQLException {
        String sql = "SELECT id, nom, type, capacite, disponible FROM Salle ORDER BY nom";
        List<Salle> salles = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                salles.add(mapper(rs));
            }
        }
        return salles;
    }

    public Salle findById(int id) throws SQLException {
        String sql = "SELECT id, nom, type, capacite, disponible FROM Salle WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public int insert(Salle salle) throws SQLException {
        String sql = "INSERT INTO Salle (nom, type, capacite, disponible) VALUES (?, ?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, salle.getNom());
            ps.setString(2, salle.getType());
            ps.setInt(3, salle.getCapacite());
            ps.setBoolean(4, salle.isDisponible());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public boolean update(Salle salle) throws SQLException {
        String sql = "UPDATE Salle SET nom = ?, type = ?, capacite = ?, disponible = ? WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, salle.getNom());
            ps.setString(2, salle.getType());
            ps.setInt(3, salle.getCapacite());
            ps.setBoolean(4, salle.isDisponible());
            ps.setInt(5, salle.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM Salle WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
