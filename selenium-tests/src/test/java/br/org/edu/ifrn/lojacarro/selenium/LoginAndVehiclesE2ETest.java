package br.org.edu.ifrn.lojacarro.selenium;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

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
    private String scheduledObservation;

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
        try {
            cleanupScheduledAppointment();
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    @Test
    void logsInAndOpensAvailableVehicles() {
        loginAsTestUser();
        driver.findElement(By.cssSelector("nav a[href='/veiculos']")).click();

        WebElement heading = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main h1")));
        assertTrue(heading.getText().contains("Veículos disponíveis"));
        assertTrue(driver.getCurrentUrl().endsWith("/veiculos"));
    }

    @Test
    void logsInAndSchedulesThenCancelsTestDrive() {
        loginAsTestUser();
        driver.findElement(By.cssSelector("nav a[href='/veiculos']")).click();
        WebElement vehiclesHeading = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main h1")));
        assertTrue(vehiclesHeading.getText().contains("Veículos disponíveis"));
        wait.until(currentDriver -> currentDriver.findElements(By.cssSelector("main .loading")).isEmpty());
        List<WebElement> vehicleLinks = driver.findElements(
                By.cssSelector("main article.card a"));
        assertFalse(vehicleLinks.isEmpty(), "Nenhum veículo foi renderizado: "
                + driver.findElement(By.cssSelector("main")).getText());

        String vehicleModel = "";
        boolean testDriveOpened = false;
        for (int index = 0; index < vehicleLinks.size(); index++) {
            List<WebElement> currentLinks = driver.findElements(
                    By.cssSelector("main article.card a"));
            WebElement vehicleLink = currentLinks.get(index);
            System.out.println("Vehicle detail link: "
                    + vehicleLink.getAttribute("outerHTML"));
            vehicleLink.click();
            System.out.println("After clicking vehicle, URL: " + driver.getCurrentUrl());
            System.out.println("After clicking vehicle, page: "
                    + driver.findElement(By.cssSelector("main")).getText());

            WebElement vehicleHeading = wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.cssSelector("main article.detail h1")));
            List<WebElement> scheduleLinks = driver.findElements(
                    By.cssSelector("main article.detail a.button"));
            if (!scheduleLinks.isEmpty()) {
                vehicleModel = vehicleHeading.getText();
                scheduleLinks.get(0).click();
                testDriveOpened = true;
                break;
            }

            driver.navigate().back();
            wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.cssSelector("main article.card a")));
        }
        assertTrue(testDriveOpened, "Nenhum veículo disponível para test drive foi encontrado.");

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main form input[type='date']")));
        String selectedDate = selectNextDateWithAvailability();
        assertFalse(selectedDate.isBlank(), "Nenhum horário disponível nos próximos 14 dias.");

        WebElement slot = wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("fieldset.slot-picker button.slot")));
        slot.click();
        wait.until(ExpectedConditions.attributeToBe(
                By.cssSelector("fieldset.slot-picker button.slot"), "aria-pressed", "true"));

        scheduledObservation = "selenium-e2e-" + UUID.randomUUID();
        driver.findElement(By.cssSelector("textarea")).sendKeys(scheduledObservation);
        driver.findElement(By.cssSelector("main form button[type='submit']")).click();

        WebElement successMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main .message.success")));
        assertTrue(successMessage.getText().contains("Test drive agendado com sucesso."));

        driver.findElement(By.cssSelector("nav a[href='/meus-agendamentos']")).click();
        By scheduledRow = scheduledAppointmentRow();
        WebElement row = wait.until(ExpectedConditions.visibilityOfElementLocated(scheduledRow));
        assertTrue(row.getText().contains(vehicleModel));
        assertTrue(row.getText().contains("CONFIRMADO"));

        row.findElement(By.cssSelector("button.danger")).click();
        WebElement cancellationMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main .message.success")));
        assertTrue(cancellationMessage.getText().contains("Agendamento cancelado."));
        wait.until(currentDriver -> currentDriver.findElement(scheduledRow)
                .getText().contains("CANCELADO"));
        scheduledObservation = null;
    }

    @Test
    void keepsUserOnLoginPageWhenCredentialsAreInvalid() {
        driver.get(applicationBaseUrl() + "/login");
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

    private void loginAsTestUser() {
        driver.get(applicationBaseUrl() + "/login");
        wait.until(currentDriver -> (Boolean) ((JavascriptExecutor) currentDriver).executeScript(
                "return performance.getEntriesByType('resource').some(entry => entry.name.includes('/usuario/logado'))"));
        driver.findElement(By.cssSelector("input[type='email']"))
                .sendKeys(requiredEnvironmentVariable("SELENIUM_TEST_EMAIL"));
        driver.findElement(By.cssSelector("input[type='password']"))
                .sendKeys(requiredEnvironmentVariable("SELENIUM_TEST_PASSWORD"));
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("button[type='submit']"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("nav .user-name")));
    }

    private String selectNextDateWithAvailability() {
        for (int daysAhead = 1; daysAhead <= 14; daysAhead++) {
            String date = LocalDate.now().plusDays(daysAhead).toString();
            WebElement dateInput = driver.findElement(By.cssSelector("input[type='date']"));
            ((JavascriptExecutor) driver).executeScript(
                    "const input = arguments[0];" +
                            "const setValue = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;" +
                            "setValue.call(input, arguments[1]);" +
                            "input.dispatchEvent(new Event('input', { bubbles: true }));" +
                            "input.dispatchEvent(new Event('change', { bubbles: true }));",
                    dateInput, date);

            wait.until(currentDriver -> !currentDriver.findElement(
                    By.cssSelector("fieldset.slot-picker")).getText().contains("Consultando horários..."));
            if (!driver.findElements(By.cssSelector("fieldset.slot-picker button.slot")).isEmpty()) {
                return date;
            }
        }
        return "";
    }

    private void cleanupScheduledAppointment() {
        if (driver == null || scheduledObservation == null) {
            return;
        }

        driver.get(applicationBaseUrl() + "/meus-agendamentos");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("main h1")));
        wait.until(currentDriver -> {
            String mainText = currentDriver.findElement(By.cssSelector("main")).getText();
            boolean loading = currentDriver.findElements(By.cssSelector("main .loading"))
                    .stream().anyMatch(WebElement::isDisplayed);
            return !loading && (mainText.contains("Nenhum agendamento encontrado.")
                    || !currentDriver.findElements(By.cssSelector("main tbody tr")).isEmpty());
        });

        List<WebElement> rows = driver.findElements(By.cssSelector("main tbody tr"));
        for (WebElement row : rows) {
            if (!row.getText().contains(scheduledObservation)
                    || row.getText().contains("CANCELADO")) {
                continue;
            }
            row.findElement(By.cssSelector("button.danger")).click();
            wait.until(currentDriver -> currentDriver.findElement(scheduledAppointmentRow())
                    .getText().contains("CANCELADO"));
            break;
        }
        scheduledObservation = null;
    }

    private By scheduledAppointmentRow() {
        return By.xpath("//main//tbody/tr[.//td[contains(., '" + scheduledObservation + "')]]");
    }

    private String applicationBaseUrl() {
        return System.getProperty("app.baseUrl", "http://localhost:8080").replaceAll("/+$", "");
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
