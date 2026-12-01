package exception;

/** Bad input or a broken business rule (blank note, frozen account, unknown account...). */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) { super(message); }
}
