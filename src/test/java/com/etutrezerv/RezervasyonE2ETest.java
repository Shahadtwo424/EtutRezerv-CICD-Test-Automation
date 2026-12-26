package com.etutrezerv;

import com.etutrezerv.repository.RezervasyonRepository;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RezervasyonE2ETest {

    @LocalServerPort
    private int port;

    @Autowired
    private RezervasyonRepository repository;

    private static WebDriver driver;
    private static WebDriverWait wait;

    @BeforeAll
    static void tarayiciyiBaslat() {
        // CI/CD (Linux) ve yerel Windows ortamlarıyla tam uyumlu Headless tarayıcı kurulumu
        try {
            ChromeOptions chromeOptions = new ChromeOptions();
            chromeOptions.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage", "--window-size=1920,1080");
            driver = new ChromeDriver(chromeOptions);
        } catch (Exception e) {
            EdgeOptions edgeOptions = new EdgeOptions();
            edgeOptions.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage", "--window-size=1920,1080");
            driver = new EdgeDriver(edgeOptions);
        }
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterAll
    static void tarayiciyiKapat() {
        if (driver != null) {
            driver.quit();
        }
    }

    @BeforeEach
    void veritabaniniTemizle() {
        repository.deleteAll();
    }

    private String baseUrl() {
        return "http://localhost:" + port + "/";
    }

    // Elementin <select> veya <input> olmasına göre otomatik değer atayan yardımcı metot
    private void alanDoldur(String name, String deger) {
        WebElement element = driver.findElement(By.name(name));
        if ("select".equalsIgnoreCase(element.getTagName())) {
            new Select(element).selectByValue(deger);
        } else {
            element.clear();
            element.sendKeys(deger);
        }
    }

    @Test
    @Order(1)
    @DisplayName("1. E2E: Ana sayfa yüklenmeli ve başlık doğru görünmeli")
    void anaSayfaYuklenmeli() {
        driver.get(baseUrl());
        assertTrue(driver.getTitle().contains("EtütRezerv"));
        assertTrue(driver.getPageSource().contains("EtütRezerv"));
    }

    @Test
    @Order(2)
    @DisplayName("2. E2E: Kullanıcı form üzerinden yeni rezervasyon oluşturabilmeli")
    void arayuzdenRezervasyonOlusturma() {
        driver.get(baseUrl());

        alanDoldur("ogrenciAdi", "Şehid Tuman");
        alanDoldur("odaNo", "Oda-101");
        alanDoldur("tarih", "2026-12-30");
        alanDoldur("baslangicSaati", "10");
        alanDoldur("sureSaat", "2");

        driver.findElement(By.cssSelector("form[action='/rezervasyon-ekle'] button[type='submit']")).click();

        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("table")));
        String sayfaIcerigi = driver.getPageSource();
        assertTrue(sayfaIcerigi.contains("Şehid Tuman"));
        assertTrue(sayfaIcerigi.contains("Oda-101"));
    }

    @Test
    @Order(3)
    @DisplayName("3. E2E: Çakışan saatte rezervasyon yapıldığında uyarı mesajı görünmeli")
    void arayuzdenCakismaUyarisiGorunmeli() {
        driver.get(baseUrl());

        // İlk rezervasyonu oluştur
        alanDoldur("ogrenciAdi", "Ayşe Kaya");
        alanDoldur("odaNo", "Oda-102");
        alanDoldur("tarih", "2026-12-30");
        alanDoldur("baslangicSaati", "14");
        alanDoldur("sureSaat", "2");
        driver.findElement(By.cssSelector("form[action='/rezervasyon-ekle'] button[type='submit']")).click();

        // Aynı oda, tarih ve çakışan saatte ikinci rezervasyonu dene
        alanDoldur("ogrenciAdi", "Mehmet Demir");
        alanDoldur("odaNo", "Oda-102");
        alanDoldur("tarih", "2026-12-30");
        alanDoldur("baslangicSaati", "15");
        alanDoldur("sureSaat", "2");
        driver.findElement(By.cssSelector("form[action='/rezervasyon-ekle'] button[type='submit']")).click();

        assertTrue(driver.getPageSource().contains("doludur"));
    }

    @Test
    @Order(4)
    @DisplayName("4. E2E: Aktif rezervasyon iptal butonuna tıklanarak iptal edilebilmeli")
    void arayuzdenRezervasyonIptalEdilmeli() {
        driver.get(baseUrl());

        // Önce rezervasyon oluştur
        alanDoldur("ogrenciAdi", "Zeynep Yıldız");
        alanDoldur("odaNo", "Oda-103");
        alanDoldur("tarih", "2026-12-30");
        alanDoldur("baslangicSaati", "9");
        alanDoldur("sureSaat", "1");
        driver.findElement(By.cssSelector("form[action='/rezervasyon-ekle'] button[type='submit']")).click();

        // İptal formundaki butona tıkla
        WebElement iptalButonu = wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("form[action*='/rezervasyon-iptal/'] button")
        ));
        iptalButonu.click();

        assertTrue(driver.getPageSource().contains("IPTAL"));
    }
}