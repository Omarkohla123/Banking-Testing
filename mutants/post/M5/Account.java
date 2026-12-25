package banking;

import java.math.BigDecimal;

/**
 * Represents a Bank Account with balance, status, and transaction capabilities.
 * Production lifecycle changes must go through {@link #updateStatus(String)}.
 */
public class Account {
    public static final String STATUS_UNVERIFIED = "Unverified";
    public static final String STATUS_VERIFIED = "Verified";
    public static final String STATUS_SUSPENDED = "Suspended";
    public static final String STATUS_CLOSED = "Closed";

    private final String accountNumber;
    private BigDecimal balance;
    private String status; // "Unverified", "Verified", "Suspended", "Closed"

    public Account(String accountNumber, double initialBalance, String initialStatus) {
        this.accountNumber = accountNumber;
        if (accountNumber == null || !accountNumber.matches("ACC-[0-9]{4}")) {
            throw new IllegalArgumentException("Invalid account number");
        }
        if (!isMoney(initialBalance) || initialBalance < 0) {
            throw new IllegalArgumentException("Invalid opening balance");
        }
        this.balance = BigDecimal.valueOf(initialBalance);
        this.status = initialStatus;
    }

    /**
     * Registers a new account in the initial {@code Unverified} state.
     */
    public static Account register(String accountNumber, double initialBalance) {
        return new Account(accountNumber, initialBalance, STATUS_UNVERIFIED);
    }

    // Bound the public double interface to a range where adjacent cents remain distinct.
    static final double MAX_BALANCE = 1_000_000_000_000.00;

    static boolean isMoney(double amount) {
        return Double.isFinite(amount) && Math.abs(amount) <= MAX_BALANCE
                && BigDecimal.valueOf(amount).stripTrailingZeros().scale() <= 2;
    }

    public boolean deposit(double amount) {
        if (!STATUS_VERIFIED.equals(status)) return false;
        if (!isMoney(amount) || amount <= 0) return false;
        BigDecimal next = balance.add(BigDecimal.valueOf(amount));
        if (next.compareTo(BigDecimal.valueOf(MAX_BALANCE)) > 0) return false;
        balance = next;
        return true;
    }

    public boolean withdraw(double amount) {
        if (!STATUS_VERIFIED.equals(status) && !STATUS_SUSPENDED.equals(status)) return false;
        if (!isMoney(amount) || amount <= 0) return false;
        BigDecimal debit = BigDecimal.valueOf(amount);
        if (debit.compareTo(balance) > 0) return false;
        balance = balance.subtract(debit);
        return true;
    }

    public boolean transfer(Account targetAccount, double amount, double transferLimit) {
        if (!STATUS_VERIFIED.equals(status)) return false;
        if (!isMoney(amount) || amount <= 0) return false;
        if (!Double.isFinite(transferLimit) || amount > transferLimit) return false;
        BigDecimal debit = BigDecimal.valueOf(amount);
        if (debit.compareTo(balance) > 0) return false;
        if (targetAccount == null || accountNumber.equals(targetAccount.getAccountNumber())) return false;
        if (!targetAccount.deposit(amount)) return false;
        balance = balance.subtract(debit);
        return true;
    }

    /**
     * Resolves the next lifecycle state for {@code trigger}, or {@code null} if illegal.
     * Supports the Guidelines §3 matrix triggers ({@code AdminVerify}, {@code AdminReject},
     * {@code Violation}, {@code AdminClose}, {@code Appeal}) and legacy aliases
     * ({@code Verify}, {@code AdminAction}) while keeping {@code Closed} strictly terminal.
     */
    private String resolveTargetStatus(String trigger) {
        if (status == null || trigger == null || STATUS_CLOSED.equals(status)) {
            return null;
        }
        switch (trigger) {
            case "AdminVerify":
            case "Verify":
                return STATUS_UNVERIFIED.equals(status) ? STATUS_VERIFIED : null;
            case "AdminReject":
                return STATUS_UNVERIFIED.equals(status) ? STATUS_CLOSED : null;
            case "Violation":
                return STATUS_VERIFIED.equals(status) ? STATUS_SUSPENDED : null;
            case "AdminClose":
                return (STATUS_VERIFIED.equals(status) || STATUS_SUSPENDED.equals(status))
                        ? STATUS_CLOSED
                        : null;
            case "AdminAction":
                return (STATUS_UNVERIFIED.equals(status)
                        || STATUS_VERIFIED.equals(status)
                        || STATUS_SUSPENDED.equals(status))
                        ? STATUS_CLOSED
                        : null;
            case "Appeal":
                return STATUS_SUSPENDED.equals(status) ? STATUS_VERIFIED : null;
            default:
                return null;
        }
    }

    /**
     * Returns whether {@code trigger} is a legal transition from the current state.
     */
    public boolean canTransition(String trigger) {
        return resolveTargetStatus(trigger) != null;
    }

    public void updateStatus(String trigger) {
        String target = resolveTargetStatus(trigger);
        if (target != null) {
            this.status = target;
        }
    }

    public double getBalance() {
        return balance.doubleValue();
    }

    public String getStatus() {
        return status;
    }

    public String getAccountNumber() {
        return accountNumber;
    }
}
