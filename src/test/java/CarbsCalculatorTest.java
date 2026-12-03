import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.safari.SafariDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

class CarbsCalculatorTest {

    private static final String URL = "https://www.calculator.net/carbohydrate-calculator.html";

    // TC-01: required input, US Units.
    @Test
    void requiredInputShowsErrors_TC01() {
        SafariDriver browser = new SafariDriver();
        try {
            browser.get(URL);
            browser.findElement(By.linkText("US Units")).click();

            // No age (height and weight valid) -> age error.
            fillUsProfile(browser, "", "5", "7", "143");
            browser.findElement(By.xpath("//input[@value='Calculate']")).click();
            assertErrorShown(browser, "Please provide an age between 18 and 80.");

            // No height (age and weight valid) -> height error.
            fillUsProfile(browser, "34", "", "", "143");
            browser.findElement(By.xpath("//input[@value='Calculate']")).click();
            assertErrorShown(browser, "Please provide positive height value.");

            // No weight (age and height valid) -> weight error.
            fillUsProfile(browser, "34", "5", "7", "");
            browser.findElement(By.xpath("//input[@value='Calculate']")).click();
            assertErrorShown(browser, "Please provide positive weight value.");
        } finally {
            browser.quit();
        }
    }

    // TC-14: worked example, Metric Units. Expected values observed live Dec 2.
    @Test
    void metricWorkedExample_TC14() {
        SafariDriver browser = new SafariDriver();
        try {
            browser.get(URL);
            browser.findElement(By.linkText("Metric Units")).click();

            setField(browser, "cage", "34");
            selectGender(browser, "f");
            setField(browser, "cheightmeter", "170");
            setField(browser, "ckg", "65");

            selectActivity(browser, "active");

            browser.findElement(By.xpath("//input[@value='Calculate']")).click();

            List<WebElement> row = maintenanceRow(browser);
            assertTrue(row.get(1).getText().contains("2,141"));
            assertTrue(row.get(2).getText().contains("228"));
            assertTrue(row.get(3).getText().contains("314"));
            assertTrue(row.get(4).getText().contains("371"));
            assertTrue(row.get(5).getText().contains("428"));
        } finally {
            browser.quit();
        }
    }

    // TC-15: worked example, US Units. Expected values observed live Dec 2.
    @Test
    void usWorkedExample_TC15() {
        SafariDriver browser = new SafariDriver();
        try {
            browser.get(URL);
            browser.findElement(By.linkText("US Units")).click();

            selectGender(browser, "m");
            fillUsProfile(browser, "42", "5", "9", "165");
            selectActivity(browser, "moderate");

            browser.findElement(By.xpath("//input[@value='Calculate']")).click();

            List<WebElement> row = maintenanceRow(browser);
            assertTrue(row.get(1).getText().contains("2,401"));
            assertTrue(row.get(2).getText().contains("256"));
            assertTrue(row.get(3).getText().contains("352"));
            assertTrue(row.get(4).getText().contains("416"));
            assertTrue(row.get(5).getText().contains("480"));
        } finally {
            browser.quit();
        }
    }

    //#region Helper methods

    private void setField(SafariDriver browser, String name, String value) {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                WebElement field = new WebDriverWait(browser, Duration.ofSeconds(10))
                        .until(ExpectedConditions.elementToBeClickable(By.name(name)));
                field.click();
                field.clear();
                field.sendKeys(value);
                if (value.equals(field.getAttribute("value"))) {
                    return;
                }
            
            } catch (StaleElementReferenceException | ElementNotInteractableException e) {
                if (attempt == 2) {
                    throw e;
                }
            }
        }
        throw new IllegalStateException("Could not set field '" + name + "' to '" + value + "'");
    }

    private void fillUsProfile(SafariDriver browser, String age, String feet, String inches, String pounds) {
        setField(browser, "cage", age);
        setField(browser, "cheightfeet", feet);
        setField(browser, "cheightinch", inches);
        setField(browser, "cpound", pounds);
    }

    private void assertErrorShown(SafariDriver browser, String message) {
        WebElement error = new WebDriverWait(browser, Duration.ofSeconds(10))
                .until(ExpectedConditions.presenceOfElementLocated(
                        By.xpath("//*[contains(text(), '" + message + "')]")));
        assertTrue(error.isDisplayed(), "Expected error: " + message);
    }

    private void selectGender(SafariDriver browser, String value) {
        WebElement radio = browser.findElement(By.cssSelector("input[name='csex'][value='" + value + "']"));
        ((JavascriptExecutor) browser).executeScript("arguments[0].click();", radio);
    }

    // Cells of the Weight Maintenance row: [Goal, Calories, 40%, 55%, 65%, 75%]. This can be extended to check full results.
    private List<WebElement> maintenanceRow(SafariDriver browser) {
        WebElement row = new WebDriverWait(browser, Duration.ofSeconds(10))
                .until(ExpectedConditions.presenceOfElementLocated(
                        By.xpath("//td[normalize-space()='Weight Maintenance']/parent::tr")));
        return row.findElements(By.tagName("td"));
    }

    private void selectActivity(SafariDriver browser, String level) {
        WebElement dropdown = new WebDriverWait(browser, Duration.ofSeconds(10))
            .until(ExpectedConditions.elementToBeClickable(By.name("cactivity")));
        new Select(dropdown).selectByValue(activityFactor(level));
    }

    private String activityFactor(String level) {
        switch (level.toLowerCase()) {
            case "sedentary": return "1.2";
            case "light": return "1.375";
            case "moderate": return "1.465";
            case "active": return "1.55";
            case "very active": return "1.725";
            case "extreme active": return "1.9";
            default: throw new IllegalArgumentException("Unknown activity level: " + level);
        }
    }

    //#endregion
}