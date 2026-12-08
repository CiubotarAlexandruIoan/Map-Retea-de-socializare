package exceptions;

public class ValidationException extends SocialNetworkException {
    private static final long serialVersionUID = 1L;
    public ValidationException(String message) {
        super(message);
    }
    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}