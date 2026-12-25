package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Integration Testing.
 * Tests real ClientController -> AccountService -> Account flows (including
 * cumulative daily transfer limits via an injectable Clock) and Mockito-isolated
 * controller delegation.
 */
class ClientControllerIntegrationTest {
    private static final double EPS = 0.0001;
    private static final String EXACT_TRANSFER_ERROR =
            "Transfer failed: Check status, balance, or transfer limit ($1,000.00)";

    private MutableClock clock;
    private AccountService service;
    private ClientController controller;
    private Account verified;
    private Account suspended;
    private Account closed;
    private Account unverified;
    private Account target;

    /** Simple controllable Clock for deterministic daily-limit rollover tests. */
    private static class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;

        MutableClock(Instant instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        void advanceDays(long days) {
            this.instant = this.instant.plusSeconds(days * 86_400L);
        }

        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId zone) { return new MutableClock(instant, zone); }
        @Override public Instant instant() { return instant; }
    }

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC);
        service = new AccountService();
        controller = new ClientController(service, clock);

        verified   = new Account("ACC-1001", 2500.0, Account.STATUS_VERIFIED);
        suspended  = new Account("ACC-1002", 1000.0, Account.STATUS_SUSPENDED);
        closed     = new Account("ACC-1003", 1000.0, Account.STATUS_CLOSED);
        unverified = new Account("ACC-1004", 1000.0, Account.STATUS_UNVERIFIED);
        target     = new Account("ACC-2001", 200.0,  Account.STATUS_VERIFIED);

        service.addAccount(verified);
        service.addAccount(suspended);
        service.addAccount(closed);
        service.addAccount(unverified);
        service.addAccount(target);
    }

    // ---------- Real Flow: Deposit ----------
    @Test
    @DisplayName("IT01 | Deposit on Verified succeeds and updates balance")
    void depositSuccessUpdatesBalance() {
        assertEquals("Deposit successful", controller.handleDeposit("ACC-1001", 250.0));
        assertEquals(2750.0, verified.getBalance(), EPS);
    }

    @Test
    @DisplayName("IT02 | Deposit fails on Closed, Unverified, invalid amount, or unknown account")
    void depositFailurePaths() {
        assertTrue(controller.handleDeposit("ACC-1003", 100.0).startsWith("Deposit failed"));
        assertTrue(controller.handleDeposit("ACC-1004", 100.0).startsWith("Deposit failed"));
        assertTrue(controller.handleDeposit("ACC-1001", 0.0).startsWith("Deposit failed"));
        assertTrue(controller.handleDeposit("ACC-1001", -50.0).startsWith("Deposit failed"));
        assertTrue(controller.handleDeposit("ACC-9999", 50.0).startsWith("Deposit failed"));
        assertEquals(1000.0, closed.getBalance(), EPS);
        assertEquals(1000.0, unverified.getBalance(), EPS);
        assertEquals(2500.0, verified.getBalance(), EPS);
    }

    // ---------- Real Flow: Withdrawal ----------
    @Test
    @DisplayName("IT03 | Withdrawal on Verified succeeds and updates balance")
    void withdrawalSuccessUpdatesBalance() {
        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 500.0));
        assertEquals(2000.0, verified.getBalance(), EPS);
    }

    @Test
    @DisplayName("IT04 | Withdrawal fails on Suspended, Closed, Unverified, overdraft, invalid amount, or unknown")
    void withdrawalFailurePaths() {
        assertTrue(controller.handleWithdrawal("ACC-1002", 50.0).startsWith("Withdrawal failed"));
        assertTrue(controller.handleWithdrawal("ACC-1003", 50.0).startsWith("Withdrawal failed"));
        assertTrue(controller.handleWithdrawal("ACC-1004", 50.0).startsWith("Withdrawal failed"));
        assertTrue(controller.handleWithdrawal("ACC-1001", 5000.0).startsWith("Withdrawal failed"));
        assertTrue(controller.handleWithdrawal("ACC-1001", 0.0).startsWith("Withdrawal failed"));
        assertTrue(controller.handleWithdrawal("ACC-1001", -10.0).startsWith("Withdrawal failed"));
        assertTrue(controller.handleWithdrawal("ACC-9999", 10.0).startsWith("Withdrawal failed"));
        assertEquals(2500.0, verified.getBalance(), EPS);
    }

    // ---------- Real Flow: Transfer & Guidelines §4 Message ----------
    @Test
    @DisplayName("IT05 | Transfer at exact $1,000.00 limit succeeds")
    void transferAtExactLimitSucceeds() {
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-2001", 1000.0));
        assertEquals(1500.0, verified.getBalance(), EPS);
        assertEquals(1200.0, target.getBalance(), EPS);
        assertEquals(1000.0, controller.getDailyTransferred("ACC-1001"), EPS);
        assertEquals(0.0, controller.getRemainingDailyTransferLimit("ACC-1001"), EPS);
    }

    @Test
    @DisplayName("IT06 | Transfer at $1,000.01 fails with exact Guidelines §4 error message")
    void transferOverLimitReturnsExactMessage() {
        String msg = controller.handleTransfer("ACC-1001", "ACC-2001", 1000.01);
        assertEquals(EXACT_TRANSFER_ERROR, msg);
        assertEquals(2500.0, verified.getBalance(), EPS);
        assertEquals(200.0, target.getBalance(), EPS);
        assertEquals(0.0, controller.getDailyTransferred("ACC-1001"), EPS);
    }

    @Test
    @DisplayName("IT07 | Transfer failure cases return exact messages and preserve balances")
    void transferFailurePaths() {
        assertEquals("Transfer failed: Account not found",
                controller.handleTransfer("ACC-9999", "ACC-2001", 50.0));
        assertEquals("Transfer failed: Account not found",
                controller.handleTransfer("ACC-1001", "ACC-9999", 50.0));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1002", "ACC-2001", 50.0));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1003", "ACC-2001", 50.0));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1004", "ACC-2001", 50.0));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1001", "ACC-1003", 50.0));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1001", "ACC-1004", 50.0));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1001", "ACC-1001", 50.0));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1001", "ACC-2001", 0.0));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1001", "ACC-2001", -20.0));

        Account lowBalance = new Account("ACC-1005", 100.0, Account.STATUS_VERIFIED);
        service.addAccount(lowBalance);
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1005", "ACC-2001", 100.01));

        assertEquals(2500.0, verified.getBalance(), EPS);
        assertEquals(200.0, target.getBalance(), EPS);
    }

    // ---------- Cumulative Daily Transfer Limit ----------
    @Test
    @DisplayName("IT08 | Cumulative daily limit enforces $1,000.00 across multiple transfers and resets next day")
    void cumulativeDailyLimitAndNextDayReset() {
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-2001", 600.0));
        assertEquals(400.0, controller.getRemainingDailyTransferLimit("ACC-1001"), EPS);

        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-2001", 400.0));
        assertEquals(0.0, controller.getRemainingDailyTransferLimit("ACC-1001"), EPS);

        // Exceeding daily total on same day must fail
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1001", "ACC-2001", 0.01));
        assertEquals(1500.0, verified.getBalance(), EPS);
        assertEquals(1200.0, target.getBalance(), EPS);

        // Advance clock to next day — limit resets
        clock.advanceDays(1);
        assertEquals(1000.0, controller.getRemainingDailyTransferLimit("ACC-1001"), EPS);
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-2001", 250.0));
        assertEquals(1250.0, verified.getBalance(), EPS);
        assertEquals(1450.0, target.getBalance(), EPS);
    }

    @Test
    @DisplayName("IT09 | Decimal daily totals ($333.33 + $333.33 + $333.34) sum accurately to $1,000.00")
    void decimalDailyTransferPrecision() {
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-2001", 333.33));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-2001", 333.33));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-2001", 333.34));
        assertEquals(0.0, controller.getRemainingDailyTransferLimit("ACC-1001"), EPS);
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1001", "ACC-2001", 0.01));
    }

    @Test
    @DisplayName("IT10 | State transitions immediately affect controller operations")
    void stateTransitionPropagatesThroughController() {
        assertTrue(controller.handleDeposit("ACC-1004", 100.0).startsWith("Deposit failed"));
        unverified.updateStatus("AdminVerify");
        assertEquals("Deposit successful", controller.handleDeposit("ACC-1004", 100.0));

        verified.updateStatus("Violation");
        assertTrue(controller.handleWithdrawal("ACC-1001", 50.0).startsWith("Withdrawal failed"));
        assertEquals(EXACT_TRANSFER_ERROR, controller.handleTransfer("ACC-1001", "ACC-2001", 50.0));

        verified.updateStatus("Appeal");
        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 50.0));
    }

    // ---------- AccountService Contract ----------
    @Test
    @DisplayName("IT11 | AccountService guards null inputs and exposes unmodifiable account list")
    void accountServiceGuardsAndUnmodifiableList() {
        assertThrows(IllegalArgumentException.class, () -> service.addAccount(null));
        assertNull(service.findAccount(null));
        assertEquals(0.0, controller.getDailyTransferred(null), EPS);
        assertEquals(1000.0, controller.getRemainingDailyTransferLimit(null), EPS);
        List<Account> snapshot = service.getAccounts();
        assertEquals(5, snapshot.size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(verified));
    }

    // ---------- Mockito-Isolated Controller Delegation ----------
    @Test
    @DisplayName("IT12 | Mockito verifies handleDeposit delegates to AccountService")
    void mockitoHandleDepositDelegation() {
        AccountService mockService = mock(AccountService.class);
        when(mockService.processDeposit("ACC-1001", 200.0)).thenReturn(true);
        when(mockService.processDeposit("ACC-1003", 200.0)).thenReturn(false);

        ClientController mockController = new ClientController(mockService);
        assertEquals("Deposit successful", mockController.handleDeposit("ACC-1001", 200.0));
        assertTrue(mockController.handleDeposit("ACC-1003", 200.0).startsWith("Deposit failed"));

        verify(mockService).processDeposit("ACC-1001", 200.0);
        verify(mockService).processDeposit("ACC-1003", 200.0);
        verifyNoMoreInteractions(mockService);
    }

    @Test
    @DisplayName("IT13 | Mockito verifies handleWithdrawal delegates to AccountService")
    void mockitoHandleWithdrawalDelegation() {
        AccountService mockService = mock(AccountService.class);
        when(mockService.processWithdrawal("ACC-1001", 50.0)).thenReturn(true);
        when(mockService.processWithdrawal("ACC-1002", 50.0)).thenReturn(false);

        ClientController mockController = new ClientController(mockService);
        assertEquals("Withdrawal successful", mockController.handleWithdrawal("ACC-1001", 50.0));
        assertTrue(mockController.handleWithdrawal("ACC-1002", 50.0).startsWith("Withdrawal failed"));

        verify(mockService).processWithdrawal("ACC-1001", 50.0);
        verify(mockService).processWithdrawal("ACC-1002", 50.0);
        verifyNoMoreInteractions(mockService);
    }

    @Test
    @DisplayName("IT14 | Mockito verifies handleTransfer checks both accounts and rejects null constructor args")
    void mockitoHandleTransferAndConstructorGuards() {
        AccountService mockService = mock(AccountService.class);
        when(mockService.transferred(anyString())).thenReturn(java.math.BigDecimal.ZERO);
        when(mockService.findAccount("ACC-1001")).thenReturn(new Account("ACC-1001", 1000.0, "Verified"));
        when(mockService.findAccount("ACC-2001")).thenReturn(new Account("ACC-2001", 100.0, "Verified"));
        when(mockService.findAccount("ACC-MISSING")).thenReturn(null);

        ClientController mockController = new ClientController(mockService, clock);
        assertEquals("Transfer successful", mockController.handleTransfer("ACC-1001", "ACC-2001", 300.0));
        assertEquals("Transfer failed: Account not found", mockController.handleTransfer("ACC-1001", "ACC-MISSING", 50.0));

        verify(mockService, times(2)).findAccount("ACC-1001");
        verify(mockService).findAccount("ACC-2001");
        verify(mockService).findAccount("ACC-MISSING");

        assertThrows(NullPointerException.class, () -> new ClientController(null));
        assertThrows(NullPointerException.class, () -> new ClientController(mockService, null));
    }
}
