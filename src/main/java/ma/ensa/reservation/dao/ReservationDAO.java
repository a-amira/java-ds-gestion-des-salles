package ma.ensa.reservation.dao;

import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.model.Statistiques;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ReservationDAO {

    public static final String MESSAGE_INDISPONIBLE =
            "Salle indisponible : une reservation existe deja sur ce creneau horaire";

    private static final String SELECT_BASE =
            "SELECT r.id, r.idUtilisateur, r.idSalle, r.`date` AS date_res, r.heureDebut, r.heureFin, r.motif, "
                    + "r.statut, s.nom AS nomSalle, u.nom AS nomUtilisateur FROM Reservation r "
                    + "JOIN Salle s ON s.id = r.idSalle JOIN Utilisateur u ON u.id = r.idUtilisateur";

    private Reservation mapper(ResultSet rs) throws SQLException {
        Reservation r = new Reservation(rs.getInt("id"), rs.getInt("idUtilisateur"), rs.getInt("idSalle"),
                rs.getObject("date_res", LocalDate.class), rs.getObject("heureDebut", LocalTime.class),
                rs.getObject("heureFin", LocalTime.class), rs.getString("motif"), rs.getString("statut"));
        r.setNomSalle(rs.getString("nomSalle"));
        r.setNomUtilisateur(rs.getString("nomUtilisateur"));
        return r;
    }

    public List<Reservation> findAll(Integer idUtilisateur) throws SQLException {
        String sql = SELECT_BASE + (idUtilisateur != null ? " WHERE r.idUtilisateur = ?" : "")
                + " ORDER BY r.`date` DESC, r.heureDebut, r.id";
        List<Reservation> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (idUtilisateur != null) {
                ps.setInt(1, idUtilisateur);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public List<Reservation> rechercher(String critere, Integer idUtilisateur) throws SQLException {
        String sql = SELECT_BASE + " WHERE (s.nom LIKE ? OR u.nom LIKE ? OR r.motif LIKE ? OR r.statut LIKE ? "
                + "OR CAST(r.`date` AS CHAR) LIKE ?)" + (idUtilisateur != null ? " AND r.idUtilisateur = ?" : "")
                + " ORDER BY r.`date` DESC, r.heureDebut, r.id";
        String motif = "%" + critere + "%";
        List<Reservation> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                ps.setString(i, motif);
            }
            if (idUtilisateur != null) {
                ps.setInt(6, idUtilisateur);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public Reservation findById(int id) throws SQLException {
        String sql = SELECT_BASE + " WHERE r.id = ?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public int insert(Reservation r) throws SQLException, ConflitReservationException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            try {
                verrouillerSalle(c, r.getIdSalle());
                if (chevauche(c, r, 0)) {
                    throw new ConflitReservationException(MESSAGE_INDISPONIBLE);
                }
                int id = executerInsertion(c, r);
                c.commit();
                return id;
            } catch (SQLException e) {
                annuler(c);
                convertir(e);
                throw e;
            } catch (ConflitReservationException | RuntimeException e) {
                annuler(c);
                throw e;
            }
        }
    }

    public boolean update(Reservation r) throws SQLException, ConflitReservationException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            try {
                verrouillerSalle(c, r.getIdSalle());
                if (chevauche(c, r, r.getId())) {
                    throw new ConflitReservationException(MESSAGE_INDISPONIBLE);
                }
                String sql = "UPDATE Reservation SET idSalle = ?, `date` = ?, heureDebut = ?, heureFin = ?, "
                        + "motif = ? WHERE id = ?";
                boolean modifie;
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, r.getIdSalle());
                    ps.setObject(2, r.getDate());
                    ps.setObject(3, r.getHeureDebut());
                    ps.setObject(4, r.getHeureFin());
                    ps.setString(5, r.getMotif());
                    ps.setInt(6, r.getId());
                    modifie = ps.executeUpdate() > 0;
                }
                c.commit();
                return modifie;
            } catch (SQLException e) {
                annuler(c);
                convertir(e);
                throw e;
            } catch (ConflitReservationException | RuntimeException e) {
                annuler(c);
                throw e;
            }
        }
    }

    public boolean annulerReservation(int id) throws SQLException {
        String sql = "UPDATE Reservation SET statut = 'ANNULEE' WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM Reservation WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Statistiques statistiques(Integer idUtilisateur) throws SQLException {
        Statistiques st = new Statistiques();
        String filtre = idUtilisateur != null ? " AND idUtilisateur = ?" : "";
        try (Connection c = DatabaseConnection.getConnection()) {
            st.setTotalReservations(compter(c, "SELECT COUNT(*) FROM Reservation WHERE 1 = 1" + filtre, idUtilisateur));
            st.setReservationsConfirmees(compter(c,
                    "SELECT COUNT(*) FROM Reservation WHERE statut = 'CONFIRMEE'" + filtre, idUtilisateur));
            st.setReservationsAnnulees(compter(c,
                    "SELECT COUNT(*) FROM Reservation WHERE statut = 'ANNULEE'" + filtre, idUtilisateur));
            st.setReservationsAujourdhui(compter(c,
                    "SELECT COUNT(*) FROM Reservation WHERE `date` = CURDATE() AND statut = 'CONFIRMEE'" + filtre,
                    idUtilisateur));
            st.setTotalSalles(compter(c, "SELECT COUNT(*) FROM Salle", null));
            st.setSallesDisponibles(compter(c, "SELECT COUNT(*) FROM Salle WHERE disponible = 1", null));
            String sql = "SELECT s.nom, COUNT(r.id) AS total FROM Salle s LEFT JOIN Reservation r "
                    + "ON r.idSalle = s.id AND r.statut = 'CONFIRMEE'"
                    + (idUtilisateur != null ? " AND r.idUtilisateur = ?" : "") + " GROUP BY s.id, s.nom ORDER BY s.nom";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                if (idUtilisateur != null) {
                    ps.setInt(1, idUtilisateur);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        st.getReservationsParSalle().put(rs.getString("nom"), rs.getInt("total"));
                    }
                }
            }
        }
        return st;
    }

    private int compter(Connection c, String sql, Integer idUtilisateur) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (idUtilisateur != null && sql.contains("idUtilisateur")) {
                ps.setInt(1, idUtilisateur);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void verrouillerSalle(Connection c, int idSalle) throws SQLException, ConflitReservationException {
        try (PreparedStatement ps = c.prepareStatement("SELECT disponible FROM Salle WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, idSalle);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ConflitReservationException("Salle introuvable");
                }
                if (!rs.getBoolean(1)) {
                    throw new ConflitReservationException("Salle indisponible : elle est hors service");
                }
            }
        }
    }

    private boolean chevauche(Connection c, Reservation r, int idExclu) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Reservation WHERE idSalle = ? AND `date` = ? AND statut = 'CONFIRMEE' "
                + "AND heureDebut < ? AND heureFin > ? AND id <> ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, r.getIdSalle());
            ps.setObject(2, r.getDate());
            ps.setObject(3, r.getHeureFin());
            ps.setObject(4, r.getHeureDebut());
            ps.setInt(5, idExclu);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private int executerInsertion(Connection c, Reservation r) throws SQLException {
        String sql = "INSERT INTO Reservation (idUtilisateur, idSalle, `date`, heureDebut, heureFin, motif, statut) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMEE')";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getIdUtilisateur());
            ps.setInt(2, r.getIdSalle());
            ps.setObject(3, r.getDate());
            ps.setObject(4, r.getHeureDebut());
            ps.setObject(5, r.getHeureFin());
            ps.setString(6, r.getMotif());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    private void annuler(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignored) {
            return;
        }
    }

    private void convertir(SQLException e) throws ConflitReservationException {
        if ("45000".equals(e.getSQLState())) {
            throw new ConflitReservationException(MESSAGE_INDISPONIBLE);
        }
    }
}
