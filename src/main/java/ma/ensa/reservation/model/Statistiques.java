package ma.ensa.reservation.model;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

public class Statistiques implements Serializable {

    private static final long serialVersionUID = 1L;

    private int totalReservations;
    private int reservationsConfirmees;
    private int reservationsAnnulees;
    private int reservationsAujourdhui;
    private int totalSalles;
    private int sallesDisponibles;
    private LinkedHashMap<String, Integer> reservationsParSalle = new LinkedHashMap<>();

    public int getTotalReservations() {
        return totalReservations;
    }

    public void setTotalReservations(int totalReservations) {
        this.totalReservations = totalReservations;
    }

    public int getReservationsConfirmees() {
        return reservationsConfirmees;
    }

    public void setReservationsConfirmees(int reservationsConfirmees) {
        this.reservationsConfirmees = reservationsConfirmees;
    }

    public int getReservationsAnnulees() {
        return reservationsAnnulees;
    }

    public void setReservationsAnnulees(int reservationsAnnulees) {
        this.reservationsAnnulees = reservationsAnnulees;
    }

    public int getReservationsAujourdhui() {
        return reservationsAujourdhui;
    }

    public void setReservationsAujourdhui(int reservationsAujourdhui) {
        this.reservationsAujourdhui = reservationsAujourdhui;
    }

    public int getTotalSalles() {
        return totalSalles;
    }

    public void setTotalSalles(int totalSalles) {
        this.totalSalles = totalSalles;
    }

    public int getSallesDisponibles() {
        return sallesDisponibles;
    }

    public void setSallesDisponibles(int sallesDisponibles) {
        this.sallesDisponibles = sallesDisponibles;
    }

    public Map<String, Integer> getReservationsParSalle() {
        return reservationsParSalle;
    }

    public void setReservationsParSalle(Map<String, Integer> reservationsParSalle) {
        this.reservationsParSalle = new LinkedHashMap<>(reservationsParSalle);
    }
}
