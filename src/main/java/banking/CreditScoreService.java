package banking;

public class CreditScoreService {

    private static final int MIN_SCORE = 300;
    private static final int MAX_SCORE = 850;
    private static final int HIGH_VALUE_THRESHOLD = 600;
    private static final double HIGH_VALUE_AMOUNT = 500.00;

    public boolean check(int creditScore, double amount, String accountStatus) {
        // Check 1: account state first
        if (!"Verified".equals(accountStatus)) {
            return false;
        }
        // Check 2: score range
        if (creditScore < MIN_SCORE || creditScore > MAX_SCORE) {
            throw new IllegalArgumentException(
                    "Invalid credit score. Score must be between 300 and 850.");
        }
        if (!Double.isFinite(amount) || amount <= 0) return false;
        // Check 3: threshold (Verified only)
        if (amount <= HIGH_VALUE_AMOUNT) {
            return true;
        }
        return creditScore >= HIGH_VALUE_THRESHOLD;
    }

    public String denialMessage(int creditScore, double amount, String accountStatus) {
        if ("Verified".equals(accountStatus)
                && amount > HIGH_VALUE_AMOUNT
                && creditScore >= MIN_SCORE
                && creditScore < HIGH_VALUE_THRESHOLD) {
            return "Transaction denied: Credit score below 600 threshold for high-value requests.";
        }
        return "";
    }
}
