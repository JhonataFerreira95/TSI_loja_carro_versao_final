package br.org.edu.ifrn.lojacarro.selenium;

import java.time.Duration;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAndVehiclesE2ETest {
    private static final Duration WAIT_TIMEOUT = Duration.ofSeconds(15);

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeEach
    void startBrowser() {
        String browser = System.getProperty("selenium.browser", "edge").toLowerCase(Locale.ROOT);
        boolean headless = Boolean.parseBoolean(System.getProperty("selenium.headless", "false"));

        driver = switch (browser) {
            case "edge" -> new EdgeDriver(edgeOptions(headless));
            case "chrome" -> new ChromeDriver(chromeOptions(headless));
            default -> throw new IllegalArgumentException(
                    "Unsupported browser '%s'. Choose 'edge' or 'chrome'.".formatted(browser));
        };
        wait = new WebDriverWait(driver, WAIT_TIMEOUT);
    }

    @AfterEach
    void stopBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void logsInAndOpensAvailableVehicles() {
        String email = requiredEnvironmentVariable("SELENIUM_TEST_EMAIL");
        String password = requiredEnvironmentVariable("SELENIUM_TEST_PASSWORD");
        String baseUrl = System.getProperty("app.baseUrl", "http://localhost:8080")
                .replaceAll("/+$", "");

        driver.get(baseUrl + "/login");
        wait.until(currentDriver -> (Boolean) ((JavascriptExecutor) currentDriver).executeScript(
                "return performance.getEntriesByType('resource').some(entry => entry.name.includes('/usuario/logado'))"));
        driver.findElement(By.cssSelector("input[type='email']")).sendKeys(email);
        driver.findElement(By.cssSelector("input[type='password']")).sendKeys(password);
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("button[type='submit']"))).click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("nav .user-name")));
        driver.findElement(By.cssSelector("nav a[href='/veiculos']")).click();

        WebElement heading = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main h1")));
        assertTrue(heading.getText().contains("Veículos disponíveis"));
        assertTrue(driver.getCurrentUrl().endsWith("/veiculos"));
    }

    @Test
    void keepsUserOnLoginPageWhenCredentialsAreInvalid() {
        String baseUrl = System.getProperty("app.baseUrl", "http://localhost:8080")
                .replaceAll("/+$", "");

        driver.get(baseUrl + "/login");
        driver.findElement(By.cssSelector("input[type='email']"))
                .sendKeys("selenium-invalid@example.test");
        driver.findElement(By.cssSelector("input[type='password']")).sendKeys("invalid-password");
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("button[type='submit']"))).click();

        WebElement errorMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".message.error")));
        assertFalse(errorMessage.getText().isBlank());
        assertTrue(driver.getCurrentUrl().endsWith("/login"));
    }

    private static EdgeOptions edgeOptions(boolean headless) {
        EdgeOptions options = new EdgeOptions();
        options.addArguments("--window-size=1366,900");
        if (headless) {
            options.addArguments("--headless=new");
        }
        return options;
    }

    private static ChromeOptions chromeOptions(boolean headless) {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1366,900");
        if (headless) {
            options.addArguments("--headless=new");
        }
        return options;
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Set the " + name + " environment variable to a disposable test account.");
        }
        return value;
    }
}
