package com.cagin.telegram.base;

import java.net.URL;
import java.time.Duration;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

import io.github.cdimascio.dotenv.Dotenv;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;

public class BaseTelegram {

    protected AndroidDriver driver;
    protected WebDriverWait wait;

    @BeforeClass
    public void setUp() throws Exception {
        UiAutomator2Options opts = new UiAutomator2Options();
        Dotenv dotenv=Dotenv.load();
        opts.setPlatformName("Android");
        opts.setAutomationName("UiAutomator2");
        opts.setUdid(dotenv.get("UDID"));
        opts.setAppPackage("org.telegram.messenger");
        opts.setAppActivity("org.telegram.ui.LaunchActivity");
        opts.setNoReset(true);
        opts.setAutoGrantPermissions(true);
        opts.setNewCommandTimeout(Duration.ofSeconds(120));
        opts.setAppWaitActivity("*");
        opts.setCapability("unlockType", "pin");
        opts.setCapability("unlockKey", "123654");
        opts.setCapability("settingsAppStartTimeout", 15000);
        opts.setCapability("disableWindowAnimation", true); // 
        opts.setCapability("skipLogcatCapture", true);      // Logcat toplamayı kapatır (IO yükünü azaltır)

        driver = new AndroidDriver(new URL("http://127.0.0.1:4723"), opts);
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }
}
