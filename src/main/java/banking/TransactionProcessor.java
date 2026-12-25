package banking;

/** Validates a funded request. Loan eligibility has no current-balance constraint. */
public final class TransactionProcessor {
    private TransactionProcessor() {}
    private static final CreditScoreService CREDIT = new CreditScoreService();

    public static boolean validateTransactionMetrics(double amount, double balance, String status, int creditScore) {
        if (!CREDIT.check(creditScore, amount, status)) return false;
        if (!Account.isMoney(amount) || !Account.isMoney(balance)) return false;
        return amount <= balance;
    }
}
