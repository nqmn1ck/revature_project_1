package exception;

/** Application-level wrapper for any database failure (Mongo or SQL). */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) { super(message, cause); }
    public DataAccessException(String message) { super(message); }
}
