package kz.shapshan.shared;

public class ApiFailure extends RuntimeException {
    private final int status;
    private final String publicMessage;
    private final long retryAfter;

    public ApiFailure(int status, String message) {
        this(status, message, 0);
    }

    public ApiFailure(int status, String message, long retryAfter) {
        super(message);
        this.status = status;
        this.publicMessage = message;
        this.retryAfter = retryAfter;
    }

    public int status() {
        return status;
    }

    public String publicMessage() {
        return publicMessage;
    }

    public long retryAfter() {
        return retryAfter;
    }
}
