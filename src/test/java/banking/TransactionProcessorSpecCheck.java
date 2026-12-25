package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Included in the standard run as regression checks for Guidelines section 7.
class TransactionProcessorSpecCheck {
    private static final String RANGE_MESSAGE =
            "Invalid credit score. Score must be between 300 and 850.";

    @Test
    @DisplayName("WB44 | Section E expects false for Suspended, amount 100, score 850")
    void sectionERejectsSuspendedEvenAt100() {
        // WB44 | baseline P4 | FFTFF in evaluation order
        assertFalse(TransactionProcessor.validateTransactionMetrics(100, 1000, "Suspended", 850));
    }

    @Test
    @DisplayName("WB45 | Section E expects IllegalArgumentException for Verified, amount 100, score 299")
    void sectionERequiresExceptionBelow300() {
        // WB45 | baseline P7 | FFFTF in evaluation order
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> TransactionProcessor.validateTransactionMetrics(100, 1000, "Verified", 299));
        assertEquals(RANGE_MESSAGE, error.getMessage());
    }

    @Test
    @DisplayName("WB46 | Section E expects IllegalArgumentException for Verified, amount 100, score 851")
    void sectionERequiresExceptionAbove850() {
        // WB46 | baseline P8 | FFFF in evaluation order
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> TransactionProcessor.validateTransactionMetrics(100, 1000, "Verified", 851));
        assertEquals(RANGE_MESSAGE, error.getMessage());
    }
}
