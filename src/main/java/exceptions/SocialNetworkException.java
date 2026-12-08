package exceptions;

public class SocialNetworkException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public SocialNetworkException(String message) {
        super(message);
    }
    public SocialNetworkException(String message, Throwable cause) {
        super(message, cause);
    }
}