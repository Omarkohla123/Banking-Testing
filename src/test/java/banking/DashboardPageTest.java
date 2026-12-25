package banking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.Select;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class DashboardPageTest {
    private WebDriver driver;

    @BeforeEach
    void open() {
        driver = new ChromeDriver();
        driver.get(new File("web/dashboard.html").toURI().toString());
    }

    @AfterEach
    void close() {
        driver.quit();
    }

    private void selectAccount(String accountNumber) {
        new Select(driver.findElement(By.id("accountSelect"))).selectByValue(accountNumber);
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
        assertTrue(driver.findElement(By.id("depositBtn")).isEnabled());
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

    // ---------- Input Validation ----------
    @Test void negativeAmountShowsErrorAndBlocksDeposit() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("-50");
        driver.findElement(By.id("depositBtn")).click();
        assertEquals("Amount must be greater than zero.", driver.findElement(By.id("errorMsg")).getText());
        assertEquals("$1000.00", driver.findElement(By.id("balance")).getText());
    }

    @Test void zeroAmountShowsErrorAndBlocksWithdraw() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("0");
        driver.findElement(By.id("withdrawBtn")).click();
        assertEquals("Amount must be greater than zero.", driver.findElement(By.id("errorMsg")).getText());
        assertEquals("$1000.00", driver.findElement(By.id("balance")).getText());
    }

    @Test void nonNumericAmountShowsError() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("abc");
        driver.findElement(By.id("depositBtn")).click();
        assertEquals("Invalid amount. Please enter a valid positive number.", driver.findElement(By.id("errorMsg")).getText());
        assertEquals("$1000.00", driver.findElement(By.id("balance")).getText());
    }

    // ---------- Balance Refresh & Notifications ----------
    @Test void validDepositUpdatesBalanceAndShowsNotification() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("200");
        driver.findElement(By.id("depositBtn")).click();
        assertEquals("$1200.00", driver.findElement(By.id("balance")).getText());
        assertTrue(driver.findElement(By.id("notification")).getText().contains("Deposit successful"));
    }

    @Test void validWithdrawUpdatesBalanceAndShowsNotification() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("250");
        driver.findElement(By.id("withdrawBtn")).click();
        assertEquals("$750.00", driver.findElement(By.id("balance")).getText());
        assertTrue(driver.findElement(By.id("notification")).getText().contains("Withdrawal successful"));
    }

    @Test void validTransferUpdatesBalanceAndShowsNotification() {
        selectAccount("ACC-1001");
        driver.findElement(By.id("amount")).sendKeys("100");
        driver.findElement(By.id("targetAccount")).sendKeys("ACC-2001");
        driver.findElement(By.id("transferBtn")).click();
        assertEquals("$900.00", driver.findElement(By.id("balance")).getText());
        assertTrue(driver.findElement(By.id("notification")).getText().contains("Transfer successful"));
    }
}
