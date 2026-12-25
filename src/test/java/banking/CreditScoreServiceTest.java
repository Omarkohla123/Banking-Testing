package banking;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class CreditScoreServiceTest {

    private final CreditScoreService service = new CreditScoreService();

    // Closed account -> false (state check first)
    @Test
    void ClosedReturnsFalse() {
        assertFalse(service.check(750, 100.00, "Closed"));
    }

    // Suspended account -> false, even with best valid score
    @Test
    void SuspendedReturnsFalse() {
        assertFalse(service.check(850, 100.00, "Suspended"));
    }

    // score 299 is below valid range -> IllegalArgumentException
    @Test
    void ScoreBelowRangeThrows() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.check(299, 100.00, "Verified"));
        assertEquals("Invalid credit score. Score must be between 300 and 850.", ex.getMessage());
    }

    // score 851 is above valid range -> IllegalArgumentException
    @Test
    void ScoreAboveRangeThrows() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.check(851, 100.00, "Verified"));
        assertEquals("Invalid credit score. Score must be between 300 and 850.", ex.getMessage());
    }

    // lower boundary 300 is valid
    @Test
    void LowerBoundaryValid() {
        assertTrue(service.check(300, 100.00, "Verified"));
    }

    // upper boundary 850 is valid
    @Test
    void UpperBoundaryValid() {
        assertTrue(service.check(850, 100.00, "Verified"));
    }

    // 500.00 is not high-value
    @Test
    void Amount500NotHighValue() {
        assertTrue(service.check(300, 500.00, "Verified"));
    }

    // high-value with score 599 -> false + denial message
    @Test
    void HighValueLowScoreDenied() {
        assertFalse(service.check(599, 500.01, "Verified"));
        assertEquals("Transaction denied: Credit score below 600 threshold for high-value requests.",
                service.denialMessage(599, 500.01, "Verified"));
    }

    // high-value with score 600 -> true
    @Test
    void HighValueScore600Allowed() {
        assertTrue(service.check(600, 500.01, "Verified"));
    }

    // boundary, 500.00 with score 599 -> true (not high-value)
    @Test
    void Amount500LowScoreAllowed() {
        assertTrue(service.check(599, 500.00, "Verified"));
    }

    // Closed + invalid score 900 -> false, no exception (state check precedes range check)
    @Test
    void ClosedInvalidScoreReturnsFalseWithoutException() {
        assertFalse(service.check(900, 100.00, "Closed"));
    }
}
