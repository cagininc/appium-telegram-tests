package com.cagin.telegram.messaging;

import java.time.Duration;
import java.util.Collections;

import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import static org.testng.Assert.assertTrue;
import org.testng.annotations.Test;

import com.cagin.telegram.base.BaseTelegram;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;

/**
 * Sends a text to Telegram "Saved Messages" chat and verifies it appears on screen.
 * Drawer-first navigation (no search) to reduce flakiness.
 */
public class SavedMessagesSendTest extends BaseTelegram {

    private static final String EXPECTED_PKG = "org.telegram.messenger";

    // From Appium Inspector (absolute XPath to drawer list item)
    private static final By SAVED_MSGS_ABSOLUTE = By.xpath(
        "//android.widget.FrameLayout[@resource-id='android:id/content']" +
        "/android.widget.FrameLayout/android.widget.FrameLayout[2]" +
        "/android.widget.FrameLayout[2]/android.widget.FrameLayout[3]" +
        "/android.widget.FrameLayout/android.widget.FrameLayout[3]" +
        "/androidx.recyclerview.widget.RecyclerView/android.view.ViewGroup[5]"
    );

    // Appium Inspector (Android UIAutomator tab)
    private static final By SAVED_MSGS_UI = AppiumBy.androidUIAutomator(
        "new UiSelector().className(\"android.view.ViewGroup\").instance(4)"
    );

    @Test(groups = {"messaging"}, description = "Send text to Saved Messages and verify it appears")
    public void sendTextToSavedMessages() {
        // 0) Bring Telegram to foreground and wait for package (stability guard)
        try { driver.activateApp(EXPECTED_PKG); } catch (Exception ignore) {}
        new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ignored -> EXPECTED_PKG.equals(driver.getCurrentPackage()));

        // 1) Open "Saved Messages" via drawer
        openSavedMessagesChat();

        // 2) Compose & send a unique message
        String msg = "hi-" + System.currentTimeMillis();
        sendMessageInCurrentChat(msg);

        // 3) Verify the sent text is visible
        boolean seen = waitForMessageTextOnScreen(msg, Duration.ofSeconds(10));
        assertTrue(seen, "The sent message should be visible on screen: " + msg);
    }

    // ---------------- Helpers ----------------

    /**
     * Opens the navigation drawer and taps the Saved Messages item.
     * Try order:
     *  1) absolute XPath from Inspector
     *  2) UiSelector().instance(4) from Inspector
     *  3) text fallbacks (EN/TR)
     */
    private void openSavedMessagesChat() {
        // Ensure app is in foreground
        try { driver.activateApp(EXPECTED_PKG); } catch (Exception ignore) {}

        // Try hamburger a11y ids; if not, do an edge swipe
        boolean opened = clickIfVisible(
                AppiumBy.accessibilityId("Open navigation"),
                AppiumBy.accessibilityId("Open navigation menu"),
                AppiumBy.accessibilityId("Open drawer"),
                AppiumBy.accessibilityId("Navigate up")
        );
        if (!opened) {
            openDrawerByEdgeSwipe();
        }

        // Drawer visible? (RecyclerView present)
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5)).until(
                    ExpectedConditions.presenceOfElementLocated(
                            AppiumBy.className("androidx.recyclerview.widget.RecyclerView"))
            );
        } catch (TimeoutException te) {
            dumpPage("target/pagesource-after-open-drawer.xml");
            throw new RuntimeException("Drawer could not be verified. See target/pagesource-after-open-drawer.xml");
        }

        // 1) Try absolute XPath
        if (clickIfVisible(SAVED_MSGS_ABSOLUTE)) {
                System.out.println("[APP-AUTO] Drawer HIT: SAVED_MSGS_ABSOLUTE");

            verifyChatScreenSoft();
            return;
        }

        // 2) Try UiSelector().instance(4)
        if (clickIfVisible(SAVED_MSGS_UI)) {
                System.out.println("[APP-AUTO] Drawer HIT: SAVED_MSGS_UI");

            verifyChatScreenSoft();
            return;
        }

        // 3) Text fallback candidates (EN/TR)
        if (clickByVisibleText("Saved Messages")
                || clickByVisibleText("Kaydedilen Mesajlar")
                || clickByVisibleText("Mesajlarım")) {

            verifyChatScreenSoft();
            return;
        }

        // Still not found → dump for diagnosis and fail
        dumpPage("target/pagesource-drawer.xml");
        throw new RuntimeException("Drawer’da 'Saved Messages/Kaydedilen Mesajlar' bulunamadı. 'target/pagesource-drawer.xml' dosyasına bak.");
    }

    /** Soft verification after tapping drawer item (don't hard-fail on timeout). */
    private void verifyChatScreenSoft() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(8)).until(d -> {
                String act = driver.currentActivity(); // e.g. org.telegram.ui.ChatActivity
                return (act != null && act.contains("ChatActivity"))
                        || hasTextOnScreen("Saved Messages")
                        || hasTextOnScreen("Kaydedilen Mesajlar");
            });
        } catch (TimeoutException ignore) {
            // We proceed; if not on chat, the next steps will naturally fail and logs + dumps will help.
            dumpPage("target/pagesource-after-tap-saved.xml");
        }
    }

    /**
     * W3C touch edge-swipe from left edge to open the drawer.
     */
    private void openDrawerByEdgeSwipe() {
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence swipe = new Sequence(finger, 1);

        int width  = driver.manage().window().getSize().width;
        int height = driver.manage().window().getSize().height;
        int y      = height / 2;
        int startX = (int)(width * 0.02); // left edge
        int endX   = (int)(width * 0.70); // center-right

        swipe.addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), startX, y));
        swipe.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));
        swipe.addAction(finger.createPointerMove(Duration.ofMillis(500), PointerInput.Origin.viewport(), endX, y));
        swipe.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));

        driver.perform(Collections.singletonList(swipe));
    }

    /**
     * Types into the composer EditText and taps the Send button (EN/TR), or ENTER as fallback.
     */
    private void sendMessageInCurrentChat(String msg) {
        WebDriverWait w = new WebDriverWait(driver, Duration.ofSeconds(10));

        // Find a visible EditText (composer)
        WebElement input = w.until(d -> {
            for (WebElement e : driver.findElements(AppiumBy.className("android.widget.EditText"))) {
                if (e.isDisplayed()) return e;
            }
            return null;
        });
        input.sendKeys(msg);

        // Try Send button via common a11y ids; if not, press ENTER
        boolean clicked = clickIfVisible(
                AppiumBy.accessibilityId("Send"),
                AppiumBy.accessibilityId("Gönder"),
                AppiumBy.accessibilityId("Send message")
        );
        if (!clicked) {
            try { driver.pressKey(new KeyEvent(AndroidKey.ENTER)); } catch (Exception ignore) {}
        }
    }

    /**
     * Waits for an element whose text exactly equals the provided string.
     */
    private boolean waitForMessageTextOnScreen(String text, Duration timeout) {
        By exact = By.xpath("//*[@text='" + text + "']");
        try {
            new WebDriverWait(driver, timeout).until(
                    ExpectedConditions.presenceOfElementLocated(exact));
            return true;
        } catch (TimeoutException te) {
            dumpPage("target/pagesource-wait-msg-timeout.xml");
            return false;
        }
    }

    /**
     * Clicks the first locator that becomes clickable within a short timeout.
     */
    private boolean clickIfVisible(By... locators) {
        for (By by : locators) {
            try {
                WebElement e = new WebDriverWait(driver, Duration.ofSeconds(3))
                        .until(ExpectedConditions.elementToBeClickable(by));
                e.click();
                return true;
            } catch (Exception ignore) {}
        }
        return false;
    }

    /**
     * Clicks an element whose visible text contains the given substring.
     */
    private boolean clickByVisibleText(String text) {
        try {
            WebElement e = new WebDriverWait(driver, Duration.ofSeconds(5))
                    .until(ExpectedConditions.elementToBeClickable(
                            By.xpath("//*[contains(@text,'" + text + "')]")));
            e.click();
            return true;
        } catch (TimeoutException te) {
            return false;
        }
    }

    /**
     * Returns true if at least one element containing the given text is present on screen.
     */
    private boolean hasTextOnScreen(String text) {
        return !driver.findElements(By.xpath("//*[contains(@text,'" + text + "')]")).isEmpty();
    }

    /** Dump current page source to a file for debugging. */
    private void dumpPage(String path) {
        try {
            java.nio.file.Files.createDirectories(java.nio.file.Path.of(path).getParent());
            java.nio.file.Files.writeString(java.nio.file.Path.of(path), driver.getPageSource());
        } catch (Exception ignore) {}
    }
}
