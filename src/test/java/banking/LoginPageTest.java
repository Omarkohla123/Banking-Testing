package banking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.Select;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class LoginPageTest {
    private WebDriver driver;

    @BeforeEach
    void open() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--disable-gpu");
        driver = new ChromeDriver(options);
        driver.get(new File("web/login.html").toURI().toString());
    }

    @AfterEach
    void close() {
        driver.quit();
    }

    private void fill(String id, String pw, String role) {
        driver.findElement(By.id("clientId")).sendKeys(id);
        driver.findElement(By.id("password")).sendKeys(pw);
        if (!role.isEmpty()) {
            new Select(driver.findElement(By.id("role"))).selectByValue(role);
        }
        driver.findElement(By.id("loginBtn")).click();
    }

    @ParameterizedTest
    @CsvSource({
            "'', abcd, client, Client ID cannot be blank.",
            "'   ', abcd, client, Client ID cannot be blank.",
            "ACC-123, abcd, client, Invalid format. Expected format: ACC-XXXX.",
            "ACC-12345, abcd, client, Invalid format. Expected format: ACC-XXXX.",
            "acc-1001, abcd, client, Invalid format. Expected format: ACC-XXXX.",
            "ACC-1001, ab1, client, Password must be at least 4 characters long.",
            "ACC-1001, abcdefghi, client, Password cannot exceed 8 characters.",
            "ACC-1001, ab!d, client, Password must contain alphanumeric characters only.",
            "ACC-1001, abcd, '', Please select a user role."
    })
    void showsExpectedError(String id, String pw, String role, String expected) {
        fill(id, pw, role);
        assertEquals(expected, driver.findElement(By.id("error")).getText());
    }

    @Test void passwordOfFourCharactersIsAccepted() {
        fill("ACC-1001", "ab12", "client");
        assertTrue(driver.getCurrentUrl().endsWith("dashboard.html"));
    }

    @Test void passwordOfEightCharactersIsAccepted() {
        fill("ACC-1002", "Pass9999", "client");
        assertTrue(driver.getCurrentUrl().endsWith("dashboard.html"));
    }

    @Test void clientRoutesToDashboardAndSelectsLoggedInAccount() {
        fill("ACC-1002", "Pass9999", "client");
        assertTrue(driver.getCurrentUrl().endsWith("dashboard.html"));
        assertEquals("ACC-1002", driver.findElement(By.id("accountNumber")).getText());
    }

    @Test void adminRoutesToAdminPage() {
        fill("ACC-9000", "Admin123", "admin");
        assertTrue(driver.getCurrentUrl().endsWith("admin.html"));
    }

    @Test void rejectsUnknownPasswordRoleMismatchAndUnknownId() throws Exception {
        for (String[] row : new String[][]{{"ACC-1001","xxxx","client"},{"ACC-1001","ab12","admin"},{"ACC-9999","abcd","client"}}) {
            driver.navigate().refresh();
            fill(row[0],row[1],row[2]);
            assertEquals("Invalid demo credentials or role.",driver.findElement(By.id("error")).getText());
            assertTrue(driver.getCurrentUrl().endsWith("login.html"));
        }
        BrowserFixture.screenshot(driver,"login");
        driver.get(new File("web/admin.html").toURI().toString());
        new org.openqa.selenium.support.ui.WebDriverWait(driver,java.time.Duration.ofSeconds(4))
            .until(d -> d.getCurrentUrl().endsWith("login.html"));
    }
    @Test void rejectsNondigitsAndPaddedIds() {
        for(String id : new String[]{"ACC-ABCD"," ACC-1001 "}) {
            driver.navigate().refresh();
            fill(id,"ab12","client");
            assertEquals("Invalid format. Expected format: ACC-XXXX.",driver.findElement(By.id("error")).getText());
        }
    }
}
