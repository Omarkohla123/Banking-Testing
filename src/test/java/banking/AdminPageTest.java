package banking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Member 5 — Admin page tests (Selenium).
 * Uses the same localStorage store as dashboard.html, so a Suspend
 * on this page is immediately visible on the dashboard.
 */
class AdminPageTest {
    private WebDriver driver;

    @BeforeEach
    void open() {
        driver = new ChromeDriver();
        driver.get(new File("web/admin.html").toURI().toString());
    }

    @AfterEach
    void close() {
        driver.quit();
    }

    private WebElement button(String accountNumber, String action) {
        return driver.findElement(
                By.cssSelector("[data-account='" + accountNumber + "'][data-action='" + action + "']"));
    }

    private String statusOf(String accountNumber) {
        return driver.findElement(
                By.cssSelector("tr[data-account='" + accountNumber + "'] .status")).getText();
    }

    private String storedStatus(String accountNumber) {
        String json = (String) ((JavascriptExecutor) driver)
                .executeScript("return localStorage.getItem('banking_accounts');");
        // Find the account object by its number and read its status field.
        int i = json.indexOf(accountNumber);
        int s = json.indexOf("\"status\"", i);
        int colon = json.indexOf(':', s);
        int q1 = json.indexOf('"', colon);
        int q2 = json.indexOf('"', q1 + 1);
        return json.substring(q1 + 1, q2);
    }

    // ---------- Allowed transitions ----------

    @Test
    void suspendVerifiedChangesStatusAndLogs() {
        assertEquals("Verified", statusOf("ACC-1001"));
        button("ACC-1001", "suspend").click();
        assertEquals("Suspended", statusOf("ACC-1001"));
        assertTrue(driver.findElement(By.id("auditLog")).getText()
                .contains("ACC-1001: Verified -> Suspended (suspend)"));
    }

    @Test
    void closeVerifiedChangesStatus() {
        button("ACC-1001", "close").click();
        assertEquals("Closed", statusOf("ACC-1001"));
    }

    @Test
    void appealSuspendedReturnsVerified() {
        assertEquals("Suspended", statusOf("ACC-1002"));
        button("ACC-1002", "appeal").click();
        assertEquals("Verified", statusOf("ACC-1002"));
    }

    @Test
    void verifySuspendedReturnsVerified() {
        button("ACC-1002", "verify").click();
        assertEquals("Verified", statusOf("ACC-1002"));
    }

    // ---------- Illegal transitions are blocked ----------

    @Test
    void appealOnClosedIsDisabled() {
        assertFalse(button("ACC-1003", "appeal").isEnabled());
        assertFalse(button("ACC-1003", "verify").isEnabled());
        assertFalse(button("ACC-1003", "suspend").isEnabled());
        assertFalse(button("ACC-1003", "close").isEnabled());
        assertEquals("Closed", statusOf("ACC-1003"));
    }

    @Test
    void suspendOnSuspendedIsDisabled() {
        assertFalse(button("ACC-1002", "suspend").isEnabled());
        assertEquals("Suspended", statusOf("ACC-1002"));
    }

    @Test
    void verifyOnVerifiedIsDisabled() {
        assertFalse(button("ACC-1001", "verify").isEnabled());
        assertEquals("Verified", statusOf("ACC-1001"));
    }

    // ---------- Shared storage with the dashboard ----------

    @Test
    void suspendIsSavedToSharedStorage() {
        button("ACC-1001", "suspend").click();
        assertEquals("Suspended", storedStatus("ACC-1001"));
    }

    // ---------- Audit log ----------

    @Test
    void auditLogRecordsEachAction() {
        button("ACC-2001", "suspend").click();
        WebElement log = driver.findElement(By.id("auditLog"));
        assertTrue(log.getText().contains("ACC-2001"));
        assertTrue(log.getText().contains("Suspended"));
    }
}
