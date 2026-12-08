package exceptions;

public class ServiceException extends SocialNetworkException {
    private static final long serialVersionUID = 1L;
    public ServiceException(String message) {
        super(message);
    }
    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}