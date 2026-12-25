package banking;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.function.ToIntFunction;
import java.util.Locale;
import java.util.Objects;

/**
 * Controller class coordinating user actions (GUI requests) with services.
 * Enforces the strict $1,000.00 per-transaction and cumulative per-day transfer limit.
 */
public class ClientController {
    public static final double DAILY_TRANSFER_LIMIT = 1000.0;
    private static final BigDecimal DAILY_LIMIT_BD = BigDecimal.valueOf(DAILY_TRANSFER_LIMIT);

    private final AccountService accountService;
    private final Clock clock;
    private final ToIntFunction<String> scores;
    private final CreditScoreService credit = new CreditScoreService();

    public ClientController(AccountService accountService) {
        this(accountService, Clock.systemDefaultZone());
    }

    public ClientController(AccountService accountService, Clock clock) {
        this(accountService, clock, id -> 700);
    }

    public ClientController(AccountService accountService, Clock clock, ToIntFunction<String> scores) {
        this.scores = Objects.requireNonNull(scores);
        this.accountService = Objects.requireNonNull(accountService, "AccountService cannot be null");
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
    }

    private String dailyKey(String accountNumber) {
        return LocalDate.now(clock) + "|" + accountNumber;
    }

    public double getDailyTransferred(String accountNumber) {
        if (accountNumber == null) {
            return 0.0;
        }
        return accountService.transferred(dailyKey(accountNumber)).doubleValue();
    }

    public double getRemainingDailyTransferLimit(String accountNumber) {
        if (accountNumber == null) {
            return DAILY_TRANSFER_LIMIT;
        }
        BigDecimal used = accountService.transferred(dailyKey(accountNumber));
        BigDecimal remaining = DAILY_LIMIT_BD.subtract(used);
        return remaining.compareTo(BigDecimal.ZERO) > 0 ? remaining.doubleValue() : 0.0;
    }

    public String handleDeposit(String accountNumber, double amount) {
        boolean success = accountService.processDeposit(accountNumber, amount);
        if (success) {
            return "Deposit successful";
        }
        return "Deposit failed: Invalid amount, unverified/suspended/closed account, or account not found";
    }

    public String handleWithdrawal(String accountNumber, double amount) {
        if (amount > 500 && Account.isMoney(amount)) {
            Account source = accountService.findAccount(accountNumber);
            if (source != null && Account.STATUS_VERIFIED.equals(source.getStatus())) {
                String reason = denial(source, amount);
                if (!reason.isEmpty()) return reason;
            }
        }
        boolean success = accountService.processWithdrawal(accountNumber, amount);
        if (success) {
            return "Withdrawal successful";
        }
        return "Withdrawal failed: Insufficient funds, unverified/suspended/closed account, or invalid amount";
    }

    public String handleTransfer(String sourceAccNo, String targetAccNo, double amount) {
        Account source = accountService.findAccount(sourceAccNo);
        Account target = accountService.findAccount(targetAccNo);

        if (source == null || target == null) {
            return "Transfer failed: Account not found";
        }

        synchronized (accountService) {
            String key = dailyKey(sourceAccNo);
            BigDecimal used = accountService.transferred(key);
            double remaining = DAILY_LIMIT_BD.subtract(used).doubleValue();
            if (amount > 500 && amount <= remaining && amount <= source.getBalance()
                    && Account.isMoney(amount) && Account.STATUS_VERIFIED.equals(source.getStatus())) {
                String reason = denial(source, amount);
                if (!reason.isEmpty()) return reason;
            }
            if (source.transfer(target, amount, remaining)) {
                accountService.recordTransfer(key, BigDecimal.valueOf(amount));
                return "Transfer successful";
            }
        }
        return String.format(
                Locale.US,
                "Transfer failed: Check status, balance, or transfer limit ($%,.2f)",
                DAILY_TRANSFER_LIMIT
        );
    }

    private String denial(Account source, double amount) {
        int score = scores.applyAsInt(source.getAccountNumber());
        if (credit.check(score, amount, source.getStatus())) return "";
        return credit.denialMessage(score, amount, source.getStatus());
    }

    public String requestLoan(String id, double amount) {
        Account account = accountService.findAccount(id);
        if (account == null || !Account.STATUS_VERIFIED.equals(account.getStatus())
                || !Account.isMoney(amount) || amount <= 0) return "Loan request rejected";
        String reason = denial(account, amount);
        return reason.isEmpty() ? "Loan eligible" : reason;
    }
}
