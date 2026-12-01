package br.org.edu.ifrn.lojacarro.selenium;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
    private String scheduledVehicleModel;
    private String scheduledDateTime;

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
        pauseForVisualInspection();
    }

    @Test
    void logsInAndSchedulesThenCancelsTestDrive() {
        loginAsTestUser();
        driver.findElement(By.cssSelector("nav a[href='/veiculos']")).click();
        WebElement vehiclesHeading = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main h1")));
        assertTrue(vehiclesHeading.getText().contains("Veículos disponíveis"));
        wait.until(currentDriver -> currentDriver.findElements(By.cssSelector("main .loading")).isEmpty());
        pauseForVisualInspection();
        String vehicleId = prepareVehicleForNewBooking();
        driver.get(applicationBaseUrl() + "/test-drive/" + vehicleId);

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main form input[type='date']")));
        String vehicleModel = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main p b"))).getText();
        String selectedDate = selectNextDateWithAvailability();
        assertFalse(selectedDate.isBlank(), "Nenhum horário disponível nos próximos 14 dias.");
        pauseForVisualInspection();

        WebElement slot = wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("fieldset.slot-picker button.slot")));
        slot.click();
        wait.until(ExpectedConditions.attributeToBe(
                By.cssSelector("fieldset.slot-picker button.slot"), "aria-pressed", "true"));
        pauseForVisualInspection();

        scheduledObservation = "selenium-e2e-" + UUID.randomUUID();
        driver.findElement(By.cssSelector("textarea")).sendKeys(scheduledObservation);
        pauseForVisualInspection();
        driver.findElement(By.cssSelector("main form button[type='submit']")).click();

        WebElement successMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main .message.success")));
        assertTrue(successMessage.getText().contains("Test drive agendado com sucesso."));
        pauseForVisualInspection();

        driver.findElement(By.cssSelector("nav a[href='/meus-agendamentos']")).click();
        By scheduledRow = scheduledAppointmentRows();
        WebElement row = wait.until(ExpectedConditions.visibilityOfElementLocated(scheduledRow));
        assertTrue(row.getText().contains(vehicleModel));
        assertTrue(row.getText().contains("CONFIRMADO"));
        pauseForVisualInspection();

        row.findElement(By.cssSelector("button.danger")).click();
        WebElement cancellationMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main .message.success")));
        assertTrue(cancellationMessage.getText().contains("Agendamento cancelado."));
        wait.until(currentDriver -> currentDriver.findElement(scheduledRow)
                .getText().contains("CANCELADO"));
        pauseForVisualInspection();
        scheduledObservation = null;
    }

    @Test
    void blocksSecondActiveAppointmentThenCancelsBooking() {
        loginAsTestUser();
        driver.findElement(By.cssSelector("nav a[href='/veiculos']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main h1")));
        wait.until(currentDriver -> currentDriver.findElements(By.cssSelector("main .loading")).isEmpty());

        List<?> existingAppointment = firstCancelableActiveAppointment();
        boolean usingExistingAppointment = !existingAppointment.isEmpty();
        String vehicleId;
        if (usingExistingAppointment) {
            vehicleId = appointmentField(existingAppointment, 0);
            scheduledVehicleModel = appointmentField(existingAppointment, 1);
            scheduledDateTime = formatAppointmentDateTime(appointmentField(existingAppointment, 2));
        } else {
            vehicleId = firstAvailableVehicleIdWithoutActiveAppointment();
            if (vehicleId.startsWith("ERROR:")) {
                throw new IllegalStateException(vehicleId.substring("ERROR:".length()));
            }
            assertFalse(vehicleId.isBlank(),
                    "Nenhum veículo disponível para criar o agendamento de teste.");
        }
        driver.get(applicationBaseUrl() + "/test-drive/" + vehicleId);

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main form input[type='date']")));
        String selectedDate = selectNextDateWithAvailability();
        assertFalse(selectedDate.isBlank(), "Nenhum horário disponível nos próximos 14 dias.");
        WebElement firstSlot = wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("fieldset.slot-picker button.slot")));
        String firstSlotLabel = firstSlot.getText().trim();
        firstSlot.click();
        wait.until(ExpectedConditions.attributeToBe(
                By.cssSelector("fieldset.slot-picker button.slot"), "aria-pressed", "true"));

        String duplicateObservation = "selenium-duplicate-" + UUID.randomUUID();
        driver.findElement(By.cssSelector("textarea")).sendKeys(duplicateObservation);
        if (!usingExistingAppointment) {
            scheduledObservation = duplicateObservation;
            driver.findElement(By.cssSelector("main form button[type='submit']")).click();
            WebElement firstBookingMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.cssSelector("main .message.success")));
            assertTrue(firstBookingMessage.getText().contains("Test drive agendado com sucesso."));
            pauseForVisualInspection();

            wait.until(currentDriver -> {
                String pickerText = currentDriver.findElement(
                        By.cssSelector("fieldset.slot-picker")).getText();
                List<WebElement> availableSlots = currentDriver.findElements(
                        By.cssSelector("fieldset.slot-picker button.slot"));
                return !pickerText.contains("Consultando horários...")
                        && availableSlots.stream()
                        .anyMatch(item -> !item.getText().trim().equals(firstSlotLabel));
            });
            WebElement secondSlot = driver.findElements(
                            By.cssSelector("fieldset.slot-picker button.slot")).stream()
                    .filter(item -> !item.getText().trim().equals(firstSlotLabel))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Não há outro horário livre para testar o bloqueio."));
            secondSlot.click();
            wait.until(ExpectedConditions.attributeToBe(
                    By.cssSelector("fieldset.slot-picker button.slot"), "aria-pressed", "true"));
        }

        pauseForVisualInspection();
        driver.findElement(By.cssSelector("main form button[type='submit']")).click();
        WebElement errorMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main .message.error")));
        assertTrue(errorMessage.getText().contains(
                "Você já possui um agendamento ativo para este veículo."),
                "O segundo agendamento ativo do mesmo veículo deveria ser bloqueado.");
        pauseForVisualInspection();

        cancelSelectedAppointment();
    }

    @Test
    void keepsUserOnLoginPageWhenCredentialsAreInvalid() {
        driver.get(applicationBaseUrl() + "/login");
        driver.findElement(By.cssSelector("input[type='email']"))
                .sendKeys("selenium-invalid@example.test");
        driver.findElement(By.cssSelector("input[type='password']")).sendKeys("invalid-password");
        pauseForVisualInspection();
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("button[type='submit']"))).click();

        WebElement errorMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".message.error")));
        assertFalse(errorMessage.getText().isBlank());
        assertTrue(driver.getCurrentUrl().endsWith("/login"));
        pauseForVisualInspection();
    }

    private void loginAsTestUser() {
        driver.get(applicationBaseUrl() + "/login");
        wait.until(currentDriver -> (Boolean) ((JavascriptExecutor) currentDriver).executeScript(
                "return performance.getEntriesByType('resource').some(entry => entry.name.includes('/usuario/logado'))"));
        pauseForVisualInspection();
        driver.findElement(By.cssSelector("input[type='email']"))
                .sendKeys(requiredEnvironmentVariable("SELENIUM_TEST_EMAIL"));
        driver.findElement(By.cssSelector("input[type='password']"))
                .sendKeys(requiredEnvironmentVariable("SELENIUM_TEST_PASSWORD"));
        pauseForVisualInspection();
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("button[type='submit']"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("nav .user-name")));
        pauseForVisualInspection();
    }

    private void pauseForVisualInspection() {
        if (Boolean.parseBoolean(System.getProperty("selenium.headless", "false"))) {
            return;
        }
        long delaySeconds = Long.getLong("selenium.stepDelaySeconds", 4L);
        if (delaySeconds <= 0) {
            return;
        }
        try {
            Thread.sleep(Duration.ofSeconds(delaySeconds).toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while pausing for visual inspection.", exception);
        }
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

    private String firstAvailableVehicleId() {
        return (String) ((JavascriptExecutor) driver).executeAsyncScript(
                "const done = arguments[arguments.length - 1];" +
                        "fetch('/carro/listarCarros').then(response => {" +
                        "if (!response.ok) throw new Error('Falha ao carregar veículos.');" +
                        "return response.json();" +
                        "}).then(carros => {" +
                        "const carro = carros.find(item => item.status === 'DISPONIVEL');" +
                        "done(carro ? String(carro.id) : '');" +
                        "}).catch(error => done('ERROR:' + error.message));");
    }

    private String firstAvailableVehicleIdWithoutActiveAppointment() {
        return (String) ((JavascriptExecutor) driver).executeAsyncScript(
                "const done = arguments[arguments.length - 1];" +
                        "fetch('/carro/listarCarros').then(response => {" +
                        "if (!response.ok) throw new Error('Falha ao carregar veículos.');" +
                        "return response.json();" +
                        "}).then(async carros => {" +
                        "const response = await fetch('/agendamento/meus');" +
                        "if (!response.ok) throw new Error('Falha ao consultar agendamentos.');" +
                        "const agendamentos = await response.json();" +
                        "const ativos = new Set(agendamentos" +
                        ".filter(item => ['CONFIRMADO', 'PENDENTE'].includes(item.status))" +
                        ".map(item => String(item.carro.id)));" +
                        "const carro = carros.find(item => item.status === 'DISPONIVEL' " +
                        "&& !ativos.has(String(item.id)));" +
                        "done(carro ? String(carro.id) : '');" +
                        "}).catch(error => done('ERROR:' + error.message));");
    }

    private String prepareVehicleForNewBooking() {
        String vehicleId = firstAvailableVehicleIdWithoutActiveAppointment();
        if (vehicleId.startsWith("ERROR:")) {
            throw new IllegalStateException(vehicleId.substring("ERROR:".length()));
        }
        if (!vehicleId.isBlank()) {
            return vehicleId;
        }

        List<?> existingAppointment = firstCancelableActiveAppointment();
        assertFalse(existingAppointment.isEmpty(),
                "A conta descartável não tem veículo livre nem agendamento futuro cancelável.");
        vehicleId = appointmentField(existingAppointment, 0);
        scheduledVehicleModel = appointmentField(existingAppointment, 1);
        scheduledDateTime = formatAppointmentDateTime(appointmentField(existingAppointment, 2));
        cancelSelectedAppointment();
        return vehicleId;
    }

    private List<?> firstCancelableActiveAppointment() {
        Object result = ((JavascriptExecutor) driver).executeAsyncScript(
                "const done = arguments[arguments.length - 1];" +
                        "Promise.all([" +
                        "fetch('/carro/listarCarros').then(response => {" +
                        "if (!response.ok) throw new Error('Falha ao carregar veículos.');" +
                        "return response.json();" +
                        "})," +
                        "fetch('/agendamento/meus').then(response => {" +
                        "if (!response.ok) throw new Error('Falha ao consultar agendamentos.');" +
                        "return response.json();" +
                        "})]).then(([carros, agendamentos]) => {" +
                        "const disponiveis = new Set(carros" +
                        ".filter(item => item.status === 'DISPONIVEL')" +
                        ".map(item => String(item.id)));" +
                        "const agendamento = agendamentos.find(item => " +
                        "['CONFIRMADO', 'PENDENTE'].includes(item.status) " +
                        "&& new Date(item.dataHora).getTime() > Date.now() " +
                        "&& disponiveis.has(String(item.carro.id)));" +
                        "done(agendamento ? [" +
                        "String(agendamento.carro.id), String(agendamento.carro.modelo), " +
                        "String(agendamento.dataHora)] : []);" +
                        "}).catch(error => done('ERROR:' + error.message));");
        if (result instanceof String error && error.startsWith("ERROR:")) {
            throw new IllegalStateException(error.substring("ERROR:".length()));
        }
        if (result instanceof List<?> appointment) {
            return appointment;
        }
        throw new IllegalStateException("Resposta inválida ao consultar agendamentos futuros.");
    }

    private String appointmentField(List<?> appointment, int index) {
        Object value = appointment.get(index);
        if (value instanceof String text) {
            return text;
        }
        throw new IllegalStateException("Resposta inválida ao identificar o agendamento de teste.");
    }

    private String formatAppointmentDateTime(String dateTime) {
        return LocalDateTime.parse(dateTime)
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT));
    }

    private void cancelSelectedAppointment() {
        driver.findElement(By.cssSelector("nav a[href='/meus-agendamentos']")).click();
        By scheduledRow = scheduledAppointmentRows();
        WebElement appointment = wait.until(ExpectedConditions.visibilityOfElementLocated(scheduledRow));
        assertFalse(appointment.getText().contains("CANCELADO"));
        pauseForVisualInspection();

        appointment.findElement(By.cssSelector("button.danger")).click();
        WebElement cancellationMessage = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main .message.success")));
        assertTrue(cancellationMessage.getText().contains("Agendamento cancelado."));
        wait.until(currentDriver -> currentDriver.findElement(scheduledRow)
                .getText().contains("CANCELADO"));
        pauseForVisualInspection();
        clearScheduledAppointmentSelector();
    }

    private void cleanupScheduledAppointment() {
        if (driver == null || !hasScheduledAppointmentSelector()) {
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

        By scheduledRows = scheduledAppointmentRows();
        while (true) {
            WebElement row = driver.findElements(scheduledRows).stream()
                    .filter(item -> !item.getText().contains("CANCELADO"))
                    .findFirst()
                    .orElse(null);
            if (row == null) {
                break;
            }
            row.findElement(By.cssSelector("button.danger")).click();
            wait.until(currentDriver -> currentDriver.findElements(scheduledRows).stream()
                    .noneMatch(item -> !item.getText().contains("CANCELADO")));
        }
        clearScheduledAppointmentSelector();
    }

    private By scheduledAppointmentRows() {
        if (scheduledObservation != null && !scheduledObservation.isBlank()) {
            return By.xpath("//main//tbody/tr[.//td[contains(., '" + scheduledObservation + "')]]");
        }
        return By.xpath("//main//tbody/tr[.//td[contains(., '" + scheduledVehicleModel + "')]"
                + " and .//td[contains(., '" + scheduledDateTime + "')]]");
    }

    private boolean hasScheduledAppointmentSelector() {
        return (scheduledObservation != null && !scheduledObservation.isBlank())
                || (scheduledVehicleModel != null && scheduledDateTime != null);
    }

    private void clearScheduledAppointmentSelector() {
        scheduledObservation = null;
        scheduledVehicleModel = null;
        scheduledDateTime = null;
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
