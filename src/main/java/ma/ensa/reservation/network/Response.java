package ma.ensa.reservation.network;

import java.io.Serializable;

public class Response implements Serializable {

    private static final long serialVersionUID = 1L;

    private final boolean success;
    private final String message;
    private final Serializable payload;

    public Response(boolean success, String message, Serializable payload) {
        this.success = success;
        this.message = message;
        this.payload = payload;
    }

    public static Response ok(String message, Serializable payload) {
        return new Response(true, message, payload);
    }

    public static Response fail(String message) {
        return new Response(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Serializable getPayload() {
        return payload;
    }
}
