package banking;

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
    private double balance;
    private String status; // "Unverified", "Verified", "Suspended", "Closed"

    public Account(String accountNumber, double initialBalance, String initialStatus) {
        this.accountNumber = accountNumber;
        this.balance = initialBalance;
        this.status = initialStatus;
    }

    /**
     * Registers a new account in the initial {@code Unverified} state.
     */
    public static Account register(String accountNumber, double initialBalance) {
        return new Account(accountNumber, initialBalance, STATUS_UNVERIFIED);
    }

    private boolean isValidPositiveAmount(double amount) {
        return Double.isFinite(amount) && amount > 0;
    }

    public boolean deposit(double amount) {
        if (status == null
                || STATUS_CLOSED.equals(status)
                || STATUS_UNVERIFIED.equals(status)
                || !isValidPositiveAmount(amount)) {
            return false;
        }
        balance += amount;
        return true;
    }

    public boolean withdraw(double amount) {
        if (status == null
                || STATUS_CLOSED.equals(status)
                || STATUS_SUSPENDED.equals(status)
                || STATUS_UNVERIFIED.equals(status)
                || !isValidPositiveAmount(amount)) {
            return false;
        }
        if (amount > balance) {
            return false;
        }
        balance -= amount;
        return true;
    }

    public boolean transfer(Account targetAccount, double amount, double transferLimit) {
        if (status == null
                || STATUS_CLOSED.equals(status)
                || STATUS_SUSPENDED.equals(status)
                || STATUS_UNVERIFIED.equals(status)) {
            return false;
        }
        if (!isValidPositiveAmount(amount)
                || !Double.isFinite(transferLimit)
                || amount > transferLimit
                || amount > balance) {
            return false;
        }
        if (targetAccount == null || targetAccount == this) {
            return false;
        }
        String targetStatus = targetAccount.getStatus();
        if (targetStatus == null
                || STATUS_CLOSED.equals(targetStatus)
                || STATUS_UNVERIFIED.equals(targetStatus)) {
            return false;
        }

        if (!targetAccount.deposit(amount)) {
            return false;
        }
        this.balance -= amount;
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
        return balance;
    }

    public String getStatus() {
        return status;
    }

    /**
     * Direct setter retained for test fixtures. Production code should use
     * {@link #updateStatus(String)} to enforce the state transition matrix.
     */
    public void setStatus(String status) {
        this.status = status;
    }

    public String getAccountNumber() {
        return accountNumber;
    }
}