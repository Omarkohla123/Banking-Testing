package banking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.Select;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class DashboardPageTest {
    private WebDriver driver;
    private String dashboardUrl;

    @BeforeEach
    void open() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--disable-gpu");
        driver = new ChromeDriver(options);
        dashboardUrl = new File("web/dashboard.html").toURI().toString();

    }

    @AfterEach
    void close() {
        driver.quit();
    }

    private void selectAccount(String accountNumber) {
        BrowserFixture.login(driver,accountNumber);
    }

    // ---------- Status Label & Colours ----------
    @Test void verifiedStatusIsGreenAndAllButtonsEnabled() {
        selectAccount("ACC-1001");
        WebElement status = driver.findElement(By.id("statusLabel"));
        assertEquals("Verified", status.getText());
        assertEquals("rgba(0, 128, 0, 1)", status.getCssValue("background-color"));
        assertTrue(driver.findElement(By.id("depositBtn")).isEnabled());
        assertTrue(driver.findElement(By.id("withdrawBtn")).isEnabled());
        assertTrue(driver.findElement(By.id("transferBtn")).isEnabled());
    }

    @Test void suspendedStatusIsOrangeAndWithdrawTransferDisabled() {
        selectAccount("ACC-1002");
        WebElement status = driver.findElement(By.id("statusLabel"));
        assertEquals("Suspended", status.getText());
        assertEquals("rgba(255, 165, 0, 1)", status.getCssValue("background-color"));
        assertFalse(driver.findElement(By.id("depositBtn")).isEnabled());
        assertFalse(driver.findElement(By.id("withdrawBtn")).isEnabled());
        assertFalse(driver.findElement(By.id("transferBtn")).isEnabled());
    }

    @Test void closedStatusIsRedAndAllButtonsDisabled() {
        selectAccount("ACC-1003");
        WebElement status = driver.findElement(By.id("statusLabel"));
        assertEquals("Closed", status.getText());
        assertEquals("rgba(255, 0, 0, 1)", status.getCssValue("background-color"));
        assertFalse(driver.findElement(By.id("depositBtn")).isEnabled());
        assertFalse(driver.findElement(By.id("withdrawBtn")).isEnabled());
        assertFalse(driver.findElement(By.id("transferBtn")).isEnabled());
    }

    @Test void unverifiedStatusIsDistinctAndAllButtonsDisabled() {
        selectAccount("ACC-1004");
        WebElement status = driver.findElement(By.id("statusLabel"));
        assertEquals("Unverified", status.getText());
        assertNotEquals("rgba(255, 0, 0, 1)", status.getCssValue("background-color"));
        assertFalse(driver.findElement(By.id("depositBtn")).isEnabled());
        assertFalse(driver.findElement(By.id("withdrawBtn")).isEnabled());
        assertFalse(driver.findElement(By.id("transferBtn")).isEnabled());
    }

    // ---------- Input Validation ----------
    @Test void negativeAmountShowsErrorAndBlocksDeposit() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("-50");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));
        assertEquals("Amount must be greater than zero.", driver.findElement(By.id("errorMsg")).getText());
        assertEquals("", driver.findElement(By.id("notification")).getText());
        assertEquals("$1000.00", driver.findElement(By.id("balance")).getText());
    }

    @Test void zeroAmountShowsErrorAndBlocksWithdraw() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("0");
        BrowserFixture.submit(driver, driver.findElement(By.id("withdrawBtn")));
        assertEquals("Amount must be greater than zero.", driver.findElement(By.id("errorMsg")).getText());
        assertEquals("$1000.00", driver.findElement(By.id("balance")).getText());
    }

    @Test void nonNumericAmountShowsError() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("abc");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));
        assertEquals("Invalid amount. Please enter a valid positive number.", driver.findElement(By.id("errorMsg")).getText());
        assertEquals("$1000.00", driver.findElement(By.id("balance")).getText());
    }

    @Test void moreThanTwoDecimalPlacesIsRejected() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("0.001");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));
        assertEquals("Amount cannot have more than 2 decimal places.", driver.findElement(By.id("errorMsg")).getText());
        assertEquals("$1000.00", driver.findElement(By.id("balance")).getText());
    }

    // ---------- Balance Refresh, Statement & Notifications ----------
    @Test void validDepositUpdatesBalanceAndShowsNotification() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("200");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));
        assertEquals("$1200.00", driver.findElement(By.id("balance")).getText());
        assertTrue(driver.findElement(By.id("notification")).getText().contains("Deposit successful"));
    }

    @Test void validWithdrawUpdatesBalanceAndShowsNotification() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("250");
        BrowserFixture.submit(driver, driver.findElement(By.id("withdrawBtn")));
        assertEquals("$750.00", driver.findElement(By.id("balance")).getText());
        assertTrue(driver.findElement(By.id("notification")).getText().contains("Withdrawal successful"));
    }

    @Test void validTransferUpdatesBalanceAndShowsNotification() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("100");
        driver.findElement(By.id("targetAccount")).sendKeys("ACC-2001");
        BrowserFixture.submit(driver, driver.findElement(By.id("transferBtn")));
        assertEquals("$900.00", driver.findElement(By.id("balance")).getText());
        assertEquals("$900.00", driver.findElement(By.id("remainingLimit")).getText());
        assertTrue(driver.findElement(By.id("notification")).getText().contains("Transfer successful"));
    }

    @Test void transferEnforcesDailyLimitAndShowsExactSpecMessage() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("600");
        driver.findElement(By.id("targetAccount")).sendKeys("ACC-2001");
        BrowserFixture.submit(driver, driver.findElement(By.id("transferBtn")));
        assertEquals("$400.00", driver.findElement(By.id("balance")).getText());
        assertEquals("$400.00", driver.findElement(By.id("remainingLimit")).getText());

        // Deposit funds back so balance isn't the blocking reason; only daily limit blocks
        driver.findElement(By.id("amount")).clear();
        driver.findElement(By.id("amount")).sendKeys("1000");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));

        driver.findElement(By.id("amount")).clear();
        driver.findElement(By.id("amount")).sendKeys("400.01");
        BrowserFixture.submit(driver, driver.findElement(By.id("transferBtn")));
        assertEquals(
                "Transfer failed: Check status, balance, or transfer limit ($1,000.00)",
                driver.findElement(By.id("errorMsg")).getText()
        );
    }

    @Test void invalidQueryAccountDoesNotPoisonActiveAccount() {
        selectAccount("ACC-1001");
        driver.get(dashboardUrl + "?account=ACC-9999");
        assertEquals("ACC-1001", driver.findElement(By.id("accountNumber")).getText());
        driver.findElement(By.id("amount")).sendKeys("50");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));
        assertEquals("$1050.00", driver.findElement(By.id("balance")).getText());
    }

    @Test void viewStatementShowsRecentTransactions() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("125");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));
        driver.findElement(By.id("viewStatementBtn")).click();
        String tableText = driver.findElement(By.id("statementBody")).getText();
        assertTrue(tableText.contains("Deposit"));
        assertTrue(tableText.contains("$125.00"));
        assertTrue(tableText.contains("$1125.00"));
    }

    @Test void adminSuspensionLocksOpenDashboard() {
        selectAccount("ACC-1001");
        String client = driver.getWindowHandle();
        driver.switchTo().newWindow(org.openqa.selenium.WindowType.TAB);
        BrowserFixture.login(driver,"ACC-9000");
        BrowserFixture.submit(driver, driver.findElement(By.cssSelector("button[data-account='ACC-1001'][data-action='suspend']")));
        driver.switchTo().window(client);
        new org.openqa.selenium.support.ui.WebDriverWait(driver,java.time.Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("statusLabel")).getText().equals("Suspended"));
        for(String id : new String[]{"depositBtn","withdrawBtn","transferBtn","loanBtn"})
            assertFalse(driver.findElement(By.id(id)).isEnabled());
        assertEquals(false,((JavascriptExecutor)driver).executeAsyncScript(
            "const done=arguments[0];Promise.all([BankStore.withdraw('ACC-1001',1),BankStore.transfer('ACC-1001','ACC-2001',1)]).then(r=>done(r.some(x=>x.ok)))"));
    }

    @Test void receiverHistoryAndCreditDenial() throws Exception {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("100");
        driver.findElement(By.id("targetAccount")).sendKeys("ACC-2001");
        BrowserFixture.submit(driver, driver.findElement(By.id("transferBtn")));
        assertEquals("$900.00",driver.findElement(By.id("balance")).getText());
        selectAccount("ACC-2001");
        driver.findElement(By.id("viewStatementBtn")).click();
        String row = driver.findElement(By.id("statementBody")).getText();
        assertTrue(row.contains("ACC-1001") && row.contains("$600.00") && !row.contains("$900.00"));
        driver.findElement(By.id("amount")).sendKeys("500.01");
        driver.findElement(By.id("targetAccount")).sendKeys("ACC-1001");
        for(String id : new String[]{"withdrawBtn","transferBtn","loanBtn"}) {
            BrowserFixture.submit(driver, driver.findElement(By.id(id)));
            assertEquals("Transaction denied: Credit score below 600 threshold for high-value requests.",
                driver.findElement(By.id("errorMsg")).getText());
            assertEquals("$600.00",driver.findElement(By.id("balance")).getText());
        }
        driver.manage().window().setSize(new org.openqa.selenium.Dimension(1150,1250));
        BrowserFixture.screenshot(driver,"statement");
    }

    @Test void hugeValueAndZeroTransferAreRejected() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("1000000000001");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));
        assertTrue(driver.findElement(By.id("errorMsg")).getText().contains("range"));
        driver.findElement(By.id("amount")).clear();
        driver.findElement(By.id("amount")).sendKeys("0");
        BrowserFixture.submit(driver, driver.findElement(By.id("transferBtn")));
        assertEquals("Transfer failed: Check status, balance, or transfer limit ($1,000.00)",driver.findElement(By.id("errorMsg")).getText());
        assertEquals("$1000.00",driver.findElement(By.id("balance")).getText());
    }

    @Test void simulatedClickThroughControllerMatchesBrowser() {
        selectAccount("ACC-1001");
        Account account = new Account("ACC-1001",1000,"Verified");
        AccountService service = new AccountService();
        service.addAccount(account);
        ClientController controller = new ClientController(service);
        ((JavascriptExecutor)driver).executeScript(
            "depositBtn.addEventListener('click',()=>window.depositEvent=[accountNumber.textContent,amount.value])");
        driver.findElement(By.id("amount")).sendKeys("25.25");
        BrowserFixture.submit(driver, driver.findElement(By.id("depositBtn")));
        java.util.List<?> event = (java.util.List<?>)((JavascriptExecutor)driver).executeScript("return window.depositEvent");
        String response = controller.handleDeposit(event.get(0).toString(),Double.parseDouble(event.get(1).toString()));
        assertEquals("Deposit successful",response);
        assertTrue(driver.findElement(By.id("notification")).getText().startsWith(response));
        assertEquals(1025.25,account.getBalance());
        assertEquals("$1025.25",driver.findElement(By.id("balance")).getText());
    }

    @Test void twoClientsHaveIndependentSessions() {
        selectAccount("ACC-1001");
        String first = driver.getWindowHandle();
        driver.switchTo().newWindow(org.openqa.selenium.WindowType.TAB);
        selectAccount("ACC-2001");
        assertEquals("ACC-2001",driver.findElement(By.id("accountNumber")).getText());
        driver.switchTo().window(first);
        driver.navigate().refresh();
        assertEquals("ACC-1001",driver.findElement(By.id("accountNumber")).getText());
        assertEquals("$1000.00",driver.findElement(By.id("balance")).getText());
    }

    @Test void malformedSnapshotIsPreservedAndReported() {
        selectAccount("ACC-1001");
        var js = (JavascriptExecutor)driver;
        for (String raw : new String[]{"{","{\"accounts\":[]}"}) {
            js.executeScript("localStorage.setItem('banking_demo_v2',arguments[0])",raw);
            driver.navigate().refresh();
            assertTrue(driver.findElement(By.id("errorMsg")).getText().contains("Cannot load"));
            assertEquals(raw,js.executeScript("return localStorage.getItem('banking_demo_v2')"));
        }
    }
}
