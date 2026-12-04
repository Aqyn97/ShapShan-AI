package kz.shapshan.shared;

public class ApiFailure extends RuntimeException {
    private final int status;
    private final String code;
    private final String publicMessage;
    private final long retryAfter;

    public ApiFailure(int status, String message) {
        this(status, message, 0);
    }

    public ApiFailure(int status, String message, long retryAfter) {
        this(status, message, retryAfter, "REQUEST_FAILED");
    }

    public ApiFailure(int status, String message, long retryAfter, String code) {
        super(message);
        this.code = code;
        this.status = status;
        this.publicMessage = message;
        this.retryAfter = retryAfter;
    }

    public String code() {
        return code;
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
