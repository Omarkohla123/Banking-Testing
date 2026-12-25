package banking;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Service layer handling account business rules and validations.
 */
public class AccountService {
    private final List<Account> accounts = new ArrayList<>();

    private final Map<String, BigDecimal> dailyTotals = new HashMap<>();

    synchronized BigDecimal transferred(String key) {
        return dailyTotals.getOrDefault(key, BigDecimal.ZERO);
    }

    synchronized void recordTransfer(String key, BigDecimal amount) {
        dailyTotals.merge(key, amount, BigDecimal::add);
    }

    public synchronized void addAccount(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("Account cannot be null");
        }
        if (findAccount(account.getAccountNumber()) != null) {
            throw new IllegalArgumentException("Duplicate account number");
        }
        accounts.add(account);
    }

    public Account findAccount(String accountNumber) {
        if (accountNumber == null) {
            return null;
        }
        for (Account acc : accounts) {
            if (accountNumber.equals(acc.getAccountNumber())) {
                return acc;
            }
        }
        return null;
    }

    public List<Account> getAccounts() {
        return Collections.unmodifiableList(accounts);
    }

    public synchronized boolean processDeposit(String accountNumber, double amount) {
        Account acc = findAccount(accountNumber);
        if (acc == null) return false;
        return acc.deposit(amount);
    }

    public synchronized boolean processWithdrawal(String accountNumber, double amount) {
        Account acc = findAccount(accountNumber);
        if (acc == null) return false;
        return acc.withdraw(amount);
    }
}
