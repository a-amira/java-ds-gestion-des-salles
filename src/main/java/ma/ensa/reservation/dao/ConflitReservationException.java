package ma.ensa.reservation.dao;

public class ConflitReservationException extends Exception {

    private static final long serialVersionUID = 1L;

    public ConflitReservationException(String message) {
        super(message);
    }
}
