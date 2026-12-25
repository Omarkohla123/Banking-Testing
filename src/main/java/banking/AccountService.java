package banking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Service layer handling account business rules and validations.
 */
public class AccountService {
    private final List<Account> accounts = new ArrayList<>();

    public void addAccount(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("Account cannot be null");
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

    public boolean processDeposit(String accountNumber, double amount) {
        Account acc = findAccount(accountNumber);
        if (acc == null) return false;
        return acc.deposit(amount);
    }

    public boolean processWithdrawal(String accountNumber, double amount) {
        Account acc = findAccount(accountNumber);
        if (acc == null) return false;
        return acc.withdraw(amount);
    }
}