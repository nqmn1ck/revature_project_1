package exception;

/** The logged-in user is not allowed to perform this action. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) { super(message); }
}
