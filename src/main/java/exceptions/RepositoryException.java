package exceptions;

public class RepositoryException extends SocialNetworkException {
    private static final long serialVersionUID = 1L;
    public RepositoryException(String message) {
        super(message);
    }
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}