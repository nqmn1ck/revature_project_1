package service;

import java.math.BigDecimal;
import java.util.Set;

/** Stands in for the PostgreSQL side and counts what happened to "money". */
class FakeBankingGateway implements BankingGateway {
    final Set<Integer> accounts = Set.of(1001, 1002);
    int transfers = 0;
    int freezes = 0;
    int unfreezes = 0;

    @Override public boolean accountExists(int id) { return accounts.contains(id); }
    @Override public void freezeAccount(int id) { freezes++; }
    @Override public void unfreezeAccount(int id) { unfreezes++; }
    @Override public int wireTransfer(int from, int to, BigDecimal amount, int employeeId) {
        transfers++;
        return 500 + transfers;
    }
}
