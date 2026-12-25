package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Characterize the existing four-argument validator, including its missing range check.
class TransactionProcessorTest {

    @Test
    @DisplayName("WB01 | Current result is false for Closed, amount 100, score 750")
    void closedStopsValidation() {
        // WB01 | P1 | T in evaluation order
        assertFalse(TransactionProcessor.validateTransactionMetrics(100, 1000, "Closed", 750));
    }

    @Test
    @DisplayName("WB02 | Current result is false for Verified, amount 0, score 700")
    void zeroIsRejected() {
        // WB02 | P2 | FT in evaluation order
        assertFalse(TransactionProcessor.validateTransactionMetrics(0, 1000, "Verified", 700));
    }

    @Test
    @DisplayName("WB03 | Current result is false for Verified, amount -1, score 700")
    void negativeIsRejected() {
        // WB03 | P2 | FT in evaluation order
        assertFalse(TransactionProcessor.validateTransactionMetrics(-1, 1000, "Verified", 700));
    }

    @Test
    @DisplayName("WB04 | Current result is true for Suspended, amount 100, score 850")
    void suspendedAt100PassesCurrentGuard() {
        // WB04 | P4 | FFTFF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(100, 1000, "Suspended", 850));
    }

    @Test
    @DisplayName("WB05 | Current result is false for Suspended, amount 100.01, score 850")
    void suspendedAbove100IsRejected() {
        // WB05 | P3 | FFTT in evaluation order
        assertFalse(TransactionProcessor.validateTransactionMetrics(100.01, 1000, "Suspended", 850));
    }

    @Test
    @DisplayName("WB06 | Current result is true for Verified, amount 500, score 599")
    void score599At500IsAccepted() {
        // WB06 | P7 | FFFTF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(500, 1000, "Verified", 599));
    }

    @Test
    @DisplayName("WB07 | Current result is false for Verified, amount 500.01, score 599")
    void score599Above500IsRejected() {
        // WB07 | P6 | FFFTT in evaluation order
        assertFalse(TransactionProcessor.validateTransactionMetrics(500.01, 1000, "Verified", 599));
    }

    @Test
    @DisplayName("WB08 | Current result is true for Verified, amount 500, score 600")
    void score600At500IsAccepted() {
        // WB08 | P8 | FFFF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(500, 1000, "Verified", 600));
    }

    @Test
    @DisplayName("WB09 | Current result is true for Verified, amount 500.01, score 600")
    void score600Above500IsAccepted() {
        // WB09 | P8 | FFFF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(500.01, 1000, "Verified", 600));
    }

    @Test
    @DisplayName("WB10 | Current result is true for Verified, amount 75, score 720")
    void ordinaryTransactionIsAccepted() {
        // WB10 | P8 | FFFF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(75, 1000, "Verified", 720));
    }

    @Test
    @DisplayName("WB11 | Current result is true for Verified, amount 100, score 299")
    void score299CurrentlyPassesAt100() {
        // WB11 | P7 | FFFTF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(100, 1000, "Verified", 299));
    }

    @Test
    @DisplayName("WB12 | Current result is true for Verified, amount 100, score 300")
    void lowerEndpointIsAccepted() {
        // WB12 | P7 | FFFTF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(100, 1000, "Verified", 300));
    }

    @Test
    @DisplayName("WB13 | Current result is true for Verified, amount 100, score 850")
    void upperEndpointIsAccepted() {
        // WB13 | P8 | FFFF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(100, 1000, "Verified", 850));
    }

    @Test
    @DisplayName("WB14 | Current result is true for Verified, amount 100, score 851")
    void score851CurrentlyPassesAt100() {
        // WB14 | P8 | FFFF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(100, 1000, "Verified", 851));
    }

    @Test
    @DisplayName("WB15 | Current result is true for Suspended, amount 100, score 599")
    void suspendedAt100AlsoReachesLowScoreCheck() {
        // WB15 | P5 | FFTFTF in evaluation order
        assertTrue(TransactionProcessor.validateTransactionMetrics(100, 1000, "Suspended", 599));
    }
}
