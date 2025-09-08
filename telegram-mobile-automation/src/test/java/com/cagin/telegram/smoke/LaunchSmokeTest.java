package com.cagin.telegram.smoke;

import com.cagin.telegram.base.BaseTelegram;
import org.testng.annotations.Test;
import static org.testng.Assert.assertTrue;

import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;

public class LaunchSmokeTest extends BaseTelegram {

    private static final String EXPECTED_PKG = "org.telegram.messenger";

    @Test(groups = {"smoke"}, description = "TC00: Telegram doğru paket ve activity ile açılıyor mu?", timeOut = 120_000)
    public void launchSmoke() {
        // 1) Uygulamayı öne al
        try { driver.activateApp(EXPECTED_PKG); } catch (Exception ignore) {}

        // 2) İlk değerleri logla
        System.out.println("[DEBUG] initial pkg=" + driver.getCurrentPackage()
                + " act=" + driver.currentActivity());

        // 3) Paketi bekle (lambda parametresini KULLANMADAN, direkt AndroidDriver 'driver'ı kullan)
        new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ignored -> EXPECTED_PKG.equals(driver.getCurrentPackage()));

        // 4) Son değerleri al ve assert et
        String pkg = driver.getCurrentPackage();
        String act = driver.currentActivity();
        System.out.println("[DEBUG] final   pkg=" + pkg + " act=" + act);

        assertTrue(EXPECTED_PKG.equals(pkg),
                "Paket " + EXPECTED_PKG + " olmalı. Gerçek: " + pkg);

        boolean looksOk = act != null && (
                act.contains("LaunchActivity") ||
                act.contains("DefaultIcon")   ||
                act.contains("Intro")
        );
        assertTrue(looksOk, "Activity Launch/DefaultIcon/Intro içermeli. Gerçek: " + act);
    }
}
