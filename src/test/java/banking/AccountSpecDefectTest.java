package banking;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Both checks failed on the original account and now run as regression tests. */
class AccountSpecDefectTest {

    // Guidelines: Unverified accounts cannot deposit or withdraw. The starter allowed both.
    @Test void depositToUnverifiedShouldFail() {
        Account a = new Account("ACC-1004", 1000.0, "Unverified");
        assertFalse(a.deposit(100));
    }

    @Test void withdrawFromUnverifiedShouldFail() {
        Account a = new Account("ACC-1004", 1000.0, "Unverified");
        assertFalse(a.withdraw(100));
    }
}
