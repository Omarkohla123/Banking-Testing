package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Member 4 — Section D: State-Based Testing.
 * Covers the Guidelines §3 State Transition Matrix (legal and illegal cells),
 * legacy trigger aliases, full lifecycle journeys, and state-dependent feature access.
 */
class StateBasedTest {
    private static final double EPS = 0.0001;

    // ---------- Initial State ----------
    @Test
    @DisplayName("ST01 | Register creates account in Unverified state")
    void registerCreatesUnverifiedAccount() {
        Account acc = Account.register("ACC-3001", 500.0);
        assertEquals("ACC-3001", acc.getAccountNumber());
        assertEquals(Account.STATUS_UNVERIFIED, acc.getStatus());
        assertEquals(500.0, acc.getBalance(), EPS);
    }

    // ---------- Legal Spec Transitions (Guidelines §3) ----------
    @ParameterizedTest(name = "ST02-07 | {0} + {1} -> {2}")
    @CsvSource({
            "Unverified, AdminVerify, Verified",
            "Unverified, AdminReject, Closed",
            "Verified,   Violation,   Suspended",
            "Verified,   AdminClose,  Closed",
            "Suspended,  Appeal,      Verified",
            "Suspended,  AdminClose,  Closed"
    })
    void legalSpecTransitionsSucceed(String initial, String trigger, String expected) {
        Account acc = new Account("ACC-1001", 1000.0, initial);
        assertTrue(acc.canTransition(trigger));
        acc.updateStatus(trigger);
        assertEquals(expected, acc.getStatus());
    }

    // ---------- Illegal Spec Transitions (all remaining matrix cells) ----------
    @ParameterizedTest(name = "ST08-21 | Illegal: {0} + {1} stays {0}")
    @CsvSource({
            "Unverified, Violation",
            "Unverified, AdminClose",
            "Unverified, Appeal",
            "Verified,   AdminVerify",
            "Verified,   AdminReject",
            "Verified,   Appeal",
            "Suspended,  AdminVerify",
            "Suspended,  AdminReject",
            "Suspended,  Violation",
            "Closed,     AdminVerify",
            "Closed,     AdminReject",
            "Closed,     Violation",
            "Closed,     AdminClose",
            "Closed,     Appeal"
    })
    void illegalSpecTransitionsAreBlocked(String initial, String trigger) {
        Account acc = new Account("ACC-1001", 1000.0, initial);
        assertFalse(acc.canTransition(trigger));
        acc.updateStatus(trigger);
        assertEquals(initial, acc.getStatus());
    }

    // ---------- Legacy Trigger Aliases (backward compatibility with original code) ----------
    @ParameterizedTest(name = "ST22-25 | Legacy alias: {0} + {1} -> {2}")
    @CsvSource({
            "Unverified, Verify,      Verified",
            "Unverified, AdminAction, Closed",
            "Verified,   AdminAction, Closed",
            "Suspended,  AdminAction, Closed"
    })
    void legacyTriggerAliasesStillWork(String initial, String trigger, String expected) {
        Account acc = new Account("ACC-1001", 1000.0, initial);
        assertTrue(acc.canTransition(trigger));
        acc.updateStatus(trigger);
        assertEquals(expected, acc.getStatus());
    }

    @Test
    @DisplayName("ST26 | Closed blocks legacy triggers Verify, AdminAction, and invalid triggers")
    void closedBlocksLegacyAndInvalidTriggers() {
        Account closed = new Account("ACC-1003", 1000.0, Account.STATUS_CLOSED);
        for (String trigger : new String[]{"Verify", "AdminAction", "Violation", "Appeal", "Unknown", null}) {
            assertFalse(closed.canTransition(trigger));
            closed.updateStatus(trigger);
            assertEquals(Account.STATUS_CLOSED, closed.getStatus());
        }
    }

    @Test
    @DisplayName("ST27 | Null status and null/unknown triggers are handled safely without NPE")
    void nullStatusAndTriggersHandledSafely() {
        Account nullStatus = new Account("ACC-9000", 500.0, null);
        assertFalse(nullStatus.canTransition("AdminVerify"));
        assertDoesNotThrow(() -> nullStatus.updateStatus("AdminVerify"));
        assertNull(nullStatus.getStatus());
        assertFalse(nullStatus.deposit(100.0));
        assertFalse(nullStatus.withdraw(100.0));
        assertFalse(nullStatus.transfer(new Account("ACC-2001", 0.0, "Verified"), 100.0, 1000.0));

        Account verified = new Account("ACC-1001", 500.0, Account.STATUS_VERIFIED);
        assertFalse(verified.canTransition(null));
        assertFalse(verified.canTransition("UnknownTrigger"));
        verified.updateStatus(null);
        verified.updateStatus("UnknownTrigger");
        assertEquals(Account.STATUS_VERIFIED, verified.getStatus());
    }

    // ---------- State-Dependent Operations Matrix ----------
    @Test
    @DisplayName("ST28 | Unverified blocks deposit, withdraw, and transfer (source & target)")
    void unverifiedBlocksAllTransactions() {
        Account unverified = Account.register("ACC-1004", 1000.0);
        Account verified = new Account("ACC-2001", 500.0, Account.STATUS_VERIFIED);

        assertFalse(unverified.deposit(100.0));
        assertFalse(unverified.withdraw(100.0));
        assertFalse(unverified.transfer(verified, 100.0, 1000.0));
        assertFalse(verified.transfer(unverified, 100.0, 1000.0));

        assertEquals(1000.0, unverified.getBalance(), EPS);
        assertEquals(500.0, verified.getBalance(), EPS);
    }

    @Test
    @DisplayName("ST29 | Verified permits deposit, withdraw, and transfer")
    void verifiedPermitsAllTransactions() {
        Account source = new Account("ACC-1001", 1000.0, Account.STATUS_VERIFIED);
        Account target = new Account("ACC-2001", 200.0, Account.STATUS_VERIFIED);

        assertTrue(source.deposit(100.0));
        assertTrue(source.withdraw(50.0));
        assertTrue(source.transfer(target, 250.0, 1000.0));

        assertEquals(800.0, source.getBalance(), EPS);
        assertEquals(450.0, target.getBalance(), EPS);
    }

    @Test
    @DisplayName("ST30 | Suspended blocks withdraw and transfer while deposit follows Guidelines §2")
    void suspendedLocksWithdrawAndTransfer() {
        Account suspended = new Account("ACC-1002", 1000.0, Account.STATUS_SUSPENDED);
        Account verified = new Account("ACC-2001", 200.0, Account.STATUS_VERIFIED);

        assertFalse(suspended.withdraw(50.0));
        assertFalse(suspended.transfer(verified, 50.0, 1000.0));
        assertTrue(suspended.deposit(100.0));

        assertEquals(1100.0, suspended.getBalance(), EPS);
        assertEquals(200.0, verified.getBalance(), EPS);
    }

    @Test
    @DisplayName("ST31 | Closed blocks deposit, withdraw, and transfer (source & target)")
    void closedBlocksAllTransactions() {
        Account closed = new Account("ACC-1003", 1000.0, Account.STATUS_CLOSED);
        Account verified = new Account("ACC-2001", 200.0, Account.STATUS_VERIFIED);

        assertFalse(closed.deposit(100.0));
        assertFalse(closed.withdraw(100.0));
        assertFalse(closed.transfer(verified, 100.0, 1000.0));
        assertFalse(verified.transfer(closed, 100.0, 1000.0));

        assertEquals(1000.0, closed.getBalance(), EPS);
        assertEquals(200.0, verified.getBalance(), EPS);
    }

    @Test
    @DisplayName("ST32 | Transfer blocks self-transfer, NaN, Infinity, and null target status")
    void transferRejectsSelfNonFiniteAndNullTargetStatus() {
        Account source = new Account("ACC-1001", 1000.0, Account.STATUS_VERIFIED);
        Account target = new Account("ACC-2001", 200.0, Account.STATUS_VERIFIED);
        Account nullStatusTarget = new Account("ACC-2002", 200.0, null);

        assertFalse(source.transfer(source, 100.0, 1000.0));
        assertFalse(source.transfer(target, Double.NaN, 1000.0));
        assertFalse(source.transfer(target, Double.POSITIVE_INFINITY, 1000.0));
        assertFalse(source.transfer(target, 100.0, Double.NaN));
        assertFalse(source.transfer(nullStatusTarget, 100.0, 1000.0));
        assertFalse(source.deposit(Double.NaN));
        assertFalse(source.withdraw(Double.POSITIVE_INFINITY));

        assertEquals(1000.0, source.getBalance(), EPS);
        assertEquals(200.0, target.getBalance(), EPS);
    }

    // ---------- End-to-End Lifecycle Journeys ----------
    @Test
    @DisplayName("ST33 | Full lifecycle: Register -> Verify -> Violation -> Appeal -> Close")
    void fullAccountLifecycleJourney() {
        Account acc = Account.register("ACC-4001", 0.0);
        Account peer = new Account("ACC-4002", 0.0, Account.STATUS_VERIFIED);

        // Unverified blocks operations
        assertFalse(acc.deposit(500.0));

        // Verify unlocks operations
        acc.updateStatus("AdminVerify");
        assertEquals(Account.STATUS_VERIFIED, acc.getStatus());
        assertTrue(acc.deposit(500.0));
        assertTrue(acc.withdraw(100.0));

        // Violation locks withdraw & transfer
        acc.updateStatus("Violation");
        assertEquals(Account.STATUS_SUSPENDED, acc.getStatus());
        assertFalse(acc.withdraw(50.0));
        assertFalse(acc.transfer(peer, 50.0, 1000.0));

        // Appeal restores Verified
        acc.updateStatus("Appeal");
        assertEquals(Account.STATUS_VERIFIED, acc.getStatus());
        assertTrue(acc.transfer(peer, 150.0, 1000.0));
        assertEquals(250.0, acc.getBalance(), EPS);
        assertEquals(150.0, peer.getBalance(), EPS);

        // AdminClose permanently locks account
        acc.updateStatus("AdminClose");
        assertEquals(Account.STATUS_CLOSED, acc.getStatus());
        acc.updateStatus("Appeal");
        assertEquals(Account.STATUS_CLOSED, acc.getStatus());
        assertFalse(acc.deposit(100.0));
        assertFalse(acc.withdraw(50.0));
        assertFalse(acc.transfer(peer, 50.0, 1000.0));
    }

    @Test
    @DisplayName("ST34 | Reject lifecycle: Register -> AdminReject -> permanently Closed")
    void rejectedOnboardingLifecycle() {
        Account acc = Account.register("ACC-4003", 0.0);
        acc.updateStatus("AdminReject");
        assertEquals(Account.STATUS_CLOSED, acc.getStatus());
        acc.updateStatus("AdminVerify");
        assertEquals(Account.STATUS_CLOSED, acc.getStatus());
        assertFalse(acc.deposit(100.0));
    }

    @Test
    @DisplayName("ST35 | Ban lifecycle: Verified -> Violation -> AdminClose -> Appeal blocked")
    void unresolvedViolationBanLifecycle() {
        Account acc = new Account("ACC-4004", 300.0, Account.STATUS_VERIFIED);
        acc.updateStatus("Violation");
        assertEquals(Account.STATUS_SUSPENDED, acc.getStatus());
        acc.updateStatus("AdminClose");
        assertEquals(Account.STATUS_CLOSED, acc.getStatus());
        acc.updateStatus("Appeal");
        assertEquals(Account.STATUS_CLOSED, acc.getStatus());
        assertFalse(acc.withdraw(10.0));
    }

    @Test
    @DisplayName("ST36 | Unknown status blocks AdminAction and transfer preserves balance if target deposit fails")
    void unknownStatusAndAtomicTransferFailure() {
        Account unknownState = new Account("ACC-5001", 500.0, "Frozen");
        assertFalse(unknownState.canTransition("AdminAction"));
        unknownState.updateStatus("AdminAction");
        assertEquals("Frozen", unknownState.getStatus());

        Account source = new Account("ACC-5002", 500.0, Account.STATUS_VERIFIED);
        Account rejectingTarget = new Account("ACC-5003", 100.0, Account.STATUS_VERIFIED) {
            @Override
            public boolean deposit(double amount) {
                return false;
            }
        };
        assertFalse(source.transfer(rejectingTarget, 100.0, 1000.0));
        assertEquals(500.0, source.getBalance(), EPS);
        assertEquals(100.0, rejectingTarget.getBalance(), EPS);
    }
}
