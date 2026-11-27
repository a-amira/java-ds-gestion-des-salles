package ma.ensa.reservation.network;

import java.io.Serializable;

public class Request implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Operation operation;
    private final String email;
    private final String motDePasse;
    private final Serializable payload;

    public Request(Operation operation) {
        this(operation, null, null, null);
    }

    public Request(Operation operation, Serializable payload) {
        this(operation, null, null, payload);
    }

    public Request(Operation operation, String email, String motDePasse, Serializable payload) {
        this.operation = operation;
        this.email = email;
        this.motDePasse = motDePasse;
        this.payload = payload;
    }

    public Operation getOperation() {
        return operation;
    }

    public String getEmail() {
        return email;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public Serializable getPayload() {
        return payload;
    }
}
