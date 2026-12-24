package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AccountTest {
    private Account verified, suspended, closed, target;

    @BeforeEach
    void setUp() {
        verified  = new Account("ACC-1001", 1000.0, "Verified");
        suspended = new Account("ACC-1002", 1000.0, "Suspended");
        closed    = new Account("ACC-1003", 1000.0, "Closed");
        target    = new Account("ACC-2001", 0.0, "Verified");
    }

    // ---------- Deposit ----------
    @Test void validDeposit() {
        assertTrue(verified.deposit(200));
        assertEquals(1200.0, verified.getBalance());
    }
    @Test void zeroDeposit() {
        assertFalse(verified.deposit(0));
        assertEquals(1000.0, verified.getBalance());
    }
    @Test void negativeDeposit() {
        assertFalse(verified.deposit(-100));
        assertEquals(1000.0, verified.getBalance());
    }
    @Test void smallestPositiveDeposit() {
        assertTrue(verified.deposit(0.01));
        assertEquals(1000.01, verified.getBalance(), 0.0001);
    }
    @Test void depositToClosed() {
        assertFalse(closed.deposit(100));
        assertEquals(1000.0, closed.getBalance());
    }
    @Test void depositToSuspendedIsAllowedByCode() {
        assertTrue(suspended.deposit(100));
        assertEquals(1100.0, suspended.getBalance());
    }

    // ---------- Withdraw ----------
    @Test void validWithdraw() {
        assertTrue(verified.withdraw(300));
        assertEquals(700.0, verified.getBalance());
    }
    @Test void withdrawGreaterThanBalance() {
        assertFalse(verified.withdraw(1500));
        assertEquals(1000.0, verified.getBalance());
    }
    @Test void withdrawEqualToBalance() {
        assertTrue(verified.withdraw(1000));
        assertEquals(0.0, verified.getBalance());
    }
    @Test void withdrawJustOverBalance() {
        assertFalse(verified.withdraw(1000.01));
        assertEquals(1000.0, verified.getBalance());
    }
    @Test void withdrawJustUnderBalance() {
        assertTrue(verified.withdraw(999.99));
        assertEquals(0.01, verified.getBalance(), 0.0001);
    }
    @Test void withdrawFromSuspended() {
        assertFalse(suspended.withdraw(100));
        assertEquals(1000.0, suspended.getBalance());
    }
    @Test void withdrawFromClosed() {
        assertFalse(closed.withdraw(100));
        assertEquals(1000.0, closed.getBalance());
    }
    @Test void withdrawZero() {
        assertFalse(verified.withdraw(0));
        assertEquals(1000.0, verified.getBalance());
    }
    @Test void withdrawNegative() {
        assertFalse(verified.withdraw(-50));
        assertEquals(1000.0, verified.getBalance());
    }

    // ---------- Transfer boundary (limit = 1000.00) ----------
    @Test void transferJustUnderLimit() {
        assertTrue(verified.transfer(target, 999.99, 1000.0));
        assertEquals(0.01, verified.getBalance(), 0.0001);
        assertEquals(999.99, target.getBalance(), 0.0001);
    }
    @Test void transferEqualToLimit() {
        assertTrue(verified.transfer(target, 1000.0, 1000.0));
        assertEquals(0.0, verified.getBalance());
        assertEquals(1000.0, target.getBalance());
    }
    @Test void transferJustOverLimit() {
        Account rich = new Account("ACC-3001", 5000.0, "Verified");
        assertFalse(rich.transfer(target, 1000.01, 1000.0));
        assertEquals(5000.0, rich.getBalance());
        assertEquals(0.0, target.getBalance());
    }
}