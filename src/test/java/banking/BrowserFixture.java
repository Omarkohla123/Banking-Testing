package banking;

import java.io.File;
import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

final class BrowserFixture {
    static void login(WebDriver d, String id) {
        d.get(new File("web/login.html").toURI().toString());
        boolean admin = id.equals("ACC-9000");
        String password = switch (id) {
            case "ACC-9000" -> "Admin123";
            case "ACC-1001" -> "ab12";
            case "ACC-1002" -> "Pass9999";
            default -> "1234";
        };
        d.findElement(By.id("clientId")).sendKeys(id);
        d.findElement(By.id("password")).sendKeys(password);
        new Select(d.findElement(By.id("role"))).selectByValue(admin ? "admin" : "client");
        d.findElement(By.id("loginBtn")).click();
        new WebDriverWait(d,Duration.ofSeconds(5)).until(ExpectedConditions.urlContains(admin ? "admin.html" : "dashboard.html"));
    }

    static void submit(WebDriver driver, WebElement button) {
        boolean admin = button.getDomAttribute("data-action") != null;
        button.click();
        var wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        if (admin) {
            wait.until(ExpectedConditions.stalenessOf(button));
        } else {
            wait.until(d -> !d.findElement(By.id("errorMsg")).getText().isBlank()
                         || !d.findElement(By.id("notification")).getText().isBlank());
        }
    }

    static void screenshot(WebDriver driver, String name) throws Exception {
        var dir = java.nio.file.Path.of("target","ui-evidence");
        java.nio.file.Files.createDirectories(dir);
        java.nio.file.Files.write(dir.resolve(name+".png"), ((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
    }
}
