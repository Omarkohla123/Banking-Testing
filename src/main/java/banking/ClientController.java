package banking;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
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
    private final Map<String, BigDecimal> dailyTransferTotals = new HashMap<>();

    public ClientController(AccountService accountService) {
        this(accountService, Clock.systemDefaultZone());
    }

    public ClientController(AccountService accountService, Clock clock) {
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
        return dailyTransferTotals.getOrDefault(dailyKey(accountNumber), BigDecimal.ZERO).doubleValue();
    }

    public double getRemainingDailyTransferLimit(String accountNumber) {
        if (accountNumber == null) {
            return DAILY_TRANSFER_LIMIT;
        }
        BigDecimal used = dailyTransferTotals.getOrDefault(dailyKey(accountNumber), BigDecimal.ZERO);
        BigDecimal remaining = DAILY_LIMIT_BD.subtract(used);
        return remaining.compareTo(BigDecimal.ZERO) > 0 ? remaining.doubleValue() : 0.0;
    }

    public String handleDeposit(String accountNumber, double amount) {
        boolean success = accountService.processDeposit(accountNumber, amount);
        if (success) {
            return "Deposit successful";
        }
        return "Deposit failed: Invalid amount, unverified/closed account, or account not found";
    }

    public String handleWithdrawal(String accountNumber, double amount) {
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

        double remainingLimit = getRemainingDailyTransferLimit(sourceAccNo);
        boolean success = source.transfer(target, amount, remainingLimit);
        if (success) {
            String key = dailyKey(sourceAccNo);
            BigDecimal updated = dailyTransferTotals
                    .getOrDefault(key, BigDecimal.ZERO)
                    .add(BigDecimal.valueOf(amount));
            dailyTransferTotals.put(key, updated);
            return "Transfer successful";
        }
        return String.format(
                Locale.US,
                "Transfer failed: Check status, balance, or transfer limit ($%,.2f)",
                DAILY_TRANSFER_LIMIT
        );
    }
}