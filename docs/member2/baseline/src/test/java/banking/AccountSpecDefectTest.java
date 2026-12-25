package banking;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * These tests follow the Guidelines (specification). Some are EXPECTED TO FAIL
 * on the provided code: each failure is a defect to report.
 * Do NOT give this class to Member 3 for the mutation runs.
 */
class AccountSpecDefectTest {

    // Guidelines: Unverified accounts cannot deposit or withdraw. The code allows both.
    @Test void depositToUnverifiedShouldFail() {
        Account a = new Account("ACC-1004", 1000.0, "Unverified");
        assertFalse(a.deposit(100));
    }

    @Test void withdrawFromUnverifiedShouldFail() {
        Account a = new Account("ACC-1004", 1000.0, "Unverified");
        assertFalse(a.withdraw(100));
    }
}
