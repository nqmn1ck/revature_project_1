package service;

import java.math.BigDecimal;

/**
 * The few PostgreSQL-side operations the employee services need.
 */
public interface BankingGateway {
    boolean accountExists(int accountId);
    void freezeAccount(int accountId);
    void unfreezeAccount(int accountId);
    /** Moves money atomically and returns the new transaction id. */
    int wireTransfer(int fromAccountId, int toAccountId, BigDecimal amount, int employeeId);
}
