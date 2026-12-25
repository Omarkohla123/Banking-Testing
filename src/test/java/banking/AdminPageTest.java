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
 * Admin page tests (Selenium).
 * Uses the same localStorage store as dashboard.html, so a Suspend
 * on this page is immediately visible on the dashboard.
 */
class AdminPageTest {
    private WebDriver driver;

    @BeforeEach
    void open() {
        driver = new ChromeDriver(new org.openqa.selenium.chrome.ChromeOptions().addArguments("--headless=new","--window-size=1300,1000"));
        BrowserFixture.login(driver,"ACC-9000");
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
        return (String)((JavascriptExecutor)driver).executeScript(
                "return BankStore.loadAccounts().find(a=>a.accountNumber===arguments[0]).status",accountNumber);
    }

    // ---------- Allowed transitions ----------

    @Test
    void suspendVerifiedChangesStatusAndLogs() {
        assertEquals("Verified", statusOf("ACC-1001"));
        BrowserFixture.submit(driver, button("ACC-1001", "suspend"));
        assertEquals("Suspended", statusOf("ACC-1001"));
        assertTrue(driver.findElement(By.id("auditLog")).getText()
                .contains("ACC-1001: Verified -> Suspended (Violation)"));
    }

    @Test
    void closeVerifiedChangesStatus() {
        BrowserFixture.submit(driver, button("ACC-1001", "close"));
        assertEquals("Closed", statusOf("ACC-1001"));
    }

    @Test
    void appealSuspendedReturnsVerified() {
        assertEquals("Suspended", statusOf("ACC-1002"));
        BrowserFixture.submit(driver, button("ACC-1002", "appeal"));
        assertEquals("Verified", statusOf("ACC-1002"));
    }

    @Test
    void verifySuspendedIsBlocked() {
        assertFalse(button("ACC-1002", "verify").isEnabled());
        assertEquals("Suspended", statusOf("ACC-1002"));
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
        BrowserFixture.submit(driver, button("ACC-1001", "suspend"));
        assertEquals("Suspended", storedStatus("ACC-1001"));
    }

    // ---------- Audit log ----------

    @Test
    void auditLogRecordsEachAction() {
        BrowserFixture.submit(driver, button("ACC-2001", "suspend"));
        WebElement log = driver.findElement(By.id("auditLog"));
        assertTrue(log.getText().contains("ACC-2001"));
        assertTrue(log.getText().contains("Suspended"));
    }

    @Test void allTwentyStateCellsAndRejection() throws Exception {
        String[] ids = {"ACC-1004","ACC-1001","ACC-1002","ACC-1003"};
        String[] expected = {"verify reject","suspend close","appeal close",""};
        for(int i=0;i<ids.length;i++) {
            for(String action : new String[]{"verify","reject","suspend","close","appeal"})
                assertEquals(expected[i].contains(action),button(ids[i],action).isEnabled(),ids[i]+action);
        }
        BrowserFixture.screenshot(driver,"admin");
        BrowserFixture.submit(driver, button("ACC-1004","reject"));
        driver.navigate().refresh();
        assertEquals("Closed",statusOf("ACC-1004"));
        assertTrue(driver.findElement(By.id("auditLog")).getText().contains("AdminReject"));
    }

    @Test void pendingCanBeVerified() {
        BrowserFixture.submit(driver, button("ACC-1004","verify"));
        assertEquals("Verified",statusOf("ACC-1004"));
    }
}
