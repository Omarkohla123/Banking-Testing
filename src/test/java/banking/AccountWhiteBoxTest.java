package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Exercise the actual short-circuit paths with independent account instances.
class AccountWhiteBoxTest {
    private static final double EPSILON = 0.000001;

    private void checkStatus(String initial, String trigger, String expected) {
        Account account = new Account("ACC-1001", 1000, initial);
        account.updateStatus(trigger);
        assertEquals(expected, account.getStatus());
    }

    @Test
    @DisplayName("WB16 | Deposit 25.25 on Verified returns true")
    void positiveDepositCreditsAccount() {
        // WB16 | baseline D3 | FF in evaluation order
        Account account = new Account("ACC-1001", 1000, "Verified");
        assertTrue(account.deposit(25.25));
        assertEquals(1025.25, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB17 | Deposit 0 on Verified returns false")
    void zeroDepositIsRejected() {
        // WB17 | baseline D2 | FT in evaluation order
        Account account = new Account("ACC-1001", 1000, "Verified");
        assertFalse(account.deposit(0));
        assertEquals(1000, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB18 | Deposit -0.01 on Verified returns false")
    void negativeDepositIsRejected() {
        // WB18 | baseline D2 | FT in evaluation order
        Account account = new Account("ACC-1001", 1000, "Verified");
        assertFalse(account.deposit(-0.01));
        assertEquals(1000, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB19 | Deposit 50 on Closed returns false")
    void closedBlocksDeposit() {
        // WB19 | baseline D1 | T in evaluation order
        Account account = new Account("ACC-1001", 1000, "Closed");
        assertFalse(account.deposit(50));
        assertEquals(1000, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB20 | Withdraw 25.25 on Verified returns true")
    void withdrawalDebitsAccount() {
        // WB20 | baseline W5 | FFFF in evaluation order
        Account account = new Account("ACC-1001", 1000, "Verified");
        assertTrue(account.withdraw(25.25));
        assertEquals(974.75, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB21 | Withdraw 0 on Verified returns false")
    void zeroWithdrawalIsRejected() {
        // WB21 | baseline W3 | FFT in evaluation order
        Account account = new Account("ACC-1001", 1000, "Verified");
        assertFalse(account.withdraw(0));
        assertEquals(1000, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB22 | Withdraw -0.01 on Verified returns false")
    void negativeWithdrawalIsRejected() {
        // WB22 | baseline W3 | FFT in evaluation order
        Account account = new Account("ACC-1001", 1000, "Verified");
        assertFalse(account.withdraw(-0.01));
        assertEquals(1000, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB23 | Withdraw 1000 on Verified returns true")
    void fullBalanceCanBeWithdrawn() {
        // WB23 | baseline W5 | FFFF in evaluation order
        Account account = new Account("ACC-1001", 1000, "Verified");
        assertTrue(account.withdraw(1000));
        assertEquals(0, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB24 | Withdraw 1000.01 on Verified returns false")
    void oneCentOverBalanceIsRejected() {
        // WB24 | baseline W4 | FFFT in evaluation order
        Account account = new Account("ACC-1001", 1000, "Verified");
        assertFalse(account.withdraw(1000.01));
        assertEquals(1000, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB25 | Withdraw 50 on Suspended returns false")
    void suspendedBlocksWithdrawal() {
        // WB25 | baseline W2 | FT in evaluation order
        Account account = new Account("ACC-1001", 1000, "Suspended");
        assertFalse(account.withdraw(50));
        assertEquals(1000, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB26 | Withdraw 50 on Closed returns false")
    void closedBlocksWithdrawal() {
        // WB26 | baseline W1 | T in evaluation order
        Account account = new Account("ACC-1001", 1000, "Closed");
        assertFalse(account.withdraw(50));
        assertEquals(1000, account.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB27 | Transfer 1000 from Verified (1500) to Verified returns true")
    void transferAtLimitMovesMoney() {
        // WB27 | baseline T8 | FFFFFFF in evaluation order
        Account source = new Account("ACC-1001", 1500, "Verified");
        Account target = new Account("ACC-2001", 50, "Verified");
        assertTrue(source.transfer(target, 1000, 1000));
        assertEquals(500, source.getBalance(), EPSILON);
        assertEquals(1050, target.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB28 | Transfer 0 from Verified (500) to Verified returns false")
    void zeroTransferIsRejected() {
        // WB28 | baseline T3 | FFT in evaluation order
        Account source = new Account("ACC-1001", 500, "Verified");
        Account target = new Account("ACC-2001", 50, "Verified");
        assertFalse(source.transfer(target, 0, 1000));
        assertEquals(500, source.getBalance(), EPSILON);
        assertEquals(50, target.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB29 | Transfer -1 from Verified (500) to Verified returns false")
    void negativeTransferIsRejected() {
        // WB29 | baseline T3 | FFT in evaluation order
        Account source = new Account("ACC-1001", 500, "Verified");
        Account target = new Account("ACC-2001", 50, "Verified");
        assertFalse(source.transfer(target, -1, 1000));
        assertEquals(500, source.getBalance(), EPSILON);
        assertEquals(50, target.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB30 | Transfer 1000.01 from Verified (1500) to Verified returns false")
    void transferAboveLimitIsRejectedEvenWithFunds() {
        // WB30 | baseline T4 | FFFT in evaluation order
        Account source = new Account("ACC-1001", 1500, "Verified");
        Account target = new Account("ACC-2001", 50, "Verified");
        assertFalse(source.transfer(target, 1000.01, 1000));
        assertEquals(1500, source.getBalance(), EPSILON);
        assertEquals(50, target.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB31 | Transfer 500.01 from Verified (500) to Verified returns false")
    void transferWithinLimitStillNeedsFunds() {
        // WB31 | baseline T5 | FFFFT in evaluation order
        Account source = new Account("ACC-1001", 500, "Verified");
        Account target = new Account("ACC-2001", 50, "Verified");
        assertFalse(source.transfer(target, 500.01, 1000));
        assertEquals(500, source.getBalance(), EPSILON);
        assertEquals(50, target.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB32 | Transfer 100 from Closed (500) to Verified returns false")
    void closedSourceBlocksTransfer() {
        // WB32 | baseline T1 | T in evaluation order
        Account source = new Account("ACC-1001", 500, "Closed");
        Account target = new Account("ACC-2001", 50, "Verified");
        assertFalse(source.transfer(target, 100, 1000));
        assertEquals(500, source.getBalance(), EPSILON);
        assertEquals(50, target.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB33 | Transfer 100 from Suspended (500) to Verified returns false")
    void suspendedSourceBlocksTransfer() {
        // WB33 | baseline T2 | FT in evaluation order
        Account source = new Account("ACC-1001", 500, "Suspended");
        Account target = new Account("ACC-2001", 50, "Verified");
        assertFalse(source.transfer(target, 100, 1000));
        assertEquals(500, source.getBalance(), EPSILON);
        assertEquals(50, target.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB34 | Transfer 100 from Verified (500) to null returns false")
    void missingTargetShortCircuitsStatusLookup() {
        // WB34 | baseline T6 | FFFFFT in evaluation order
        Account source = new Account("ACC-1001", 500, "Verified");
        assertFalse(source.transfer(null, 100, 1000));
        assertEquals(500, source.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB35 | Transfer 100 from Verified (500) to Closed returns false")
    void closedTargetBlocksTransfer() {
        // WB35 | baseline T7 | FFFFFFT in evaluation order
        Account source = new Account("ACC-1001", 500, "Verified");
        Account target = new Account("ACC-2001", 50, "Closed");
        assertFalse(source.transfer(target, 100, 1000));
        assertEquals(500, source.getBalance(), EPSILON);
        assertEquals(50, target.getBalance(), EPSILON);
    }

    @Test
    @DisplayName("WB36 | Verify on Unverified leaves the account Verified")
    void verifyGuardAcceptsUnverified() {
        // WB36 | S1 | Verify T in evaluation order
        checkStatus("Unverified", "Verify", "Verified");
    }

    @Test
    @DisplayName("WB37 | Verify on Closed leaves the account Closed")
    void verifyGuardIgnoresClosed() {
        // WB37 | S2 | Verify F in evaluation order
        checkStatus("Closed", "Verify", "Closed");
    }

    @Test
    @DisplayName("WB38 | Violation on Verified leaves the account Suspended")
    void violationGuardAcceptsVerified() {
        // WB38 | S3 | Violation T in evaluation order
        checkStatus("Verified", "Violation", "Suspended");
    }

    @Test
    @DisplayName("WB39 | Violation on Closed leaves the account Closed")
    void violationGuardIgnoresClosed() {
        // WB39 | S4 | Violation F in evaluation order
        checkStatus("Closed", "Violation", "Closed");
    }

    @Test
    @DisplayName("WB40 | AdminAction on Verified leaves the account Closed")
    void adminActionClosesAccount() {
        // WB40 | S5 | AdminAction in evaluation order
        checkStatus("Verified", "AdminAction", "Closed");
    }

    @Test
    @DisplayName("WB41 | Appeal on Suspended leaves the account Verified")
    void appealGuardAcceptsSuspended() {
        // WB41 | S6 | Appeal T in evaluation order
        checkStatus("Suspended", "Appeal", "Verified");
    }

    @Test
    @DisplayName("WB42 | Appeal on Closed leaves the account Closed")
    void appealGuardIgnoresClosed() {
        // WB42 | S7 | Appeal F in evaluation order
        checkStatus("Closed", "Appeal", "Closed");
    }

    @Test
    @DisplayName("WB43 | Unknown on Verified leaves the account Verified")
    void unknownTriggerTakesDefault() {
        // WB43 | S8 | default in evaluation order
        checkStatus("Verified", "Unknown", "Verified");
    }
}
