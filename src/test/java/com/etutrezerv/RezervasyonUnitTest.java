package com.etutrezerv;

import com.etutrezerv.model.Rezervasyon;
import com.etutrezerv.service.RezervasyonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RezervasyonUnitTest {

    private RezervasyonService service;

    @BeforeEach
    void setUp() {
        // Veritabanı bağımlılığı olmadan izole iş mantığı testi
        service = new RezervasyonService(null);
    }

    // --- 1. Geçerli Değerler ve Sınır Değer Testleri (Valid & Boundary Cases) ---

    @Test
    @DisplayName("1. Geçerli rezervasyon kuralları hata fırlatmamalı")
    void gecerliKurallarBasariliOlmali() {
        assertDoesNotThrow(() ->
                service.kurallariDogrula("Şehid Tuman", "Oda-101", "2026-12-25", 10, 2)
        );
    }

    @Test
    @DisplayName("2. Sınır değerleri (08:00 ve 21:00 başlangıç, 1 ve 4 saat) kabul edilmeli")
    void sinirDegerleriKabulEdilmeli() {
        assertDoesNotThrow(() ->
                service.kurallariDogrula("Şehid Tuman", "Oda-101", "2026-12-25", 8, 4)
        );
        assertDoesNotThrow(() ->
                service.kurallariDogrula("Şehid Tuman", "Oda-101", "2026-12-25", 21, 1)
        );
    }

    // --- 2. Boş ve Geçersiz Giriş Testleri (Null / Empty Validation) ---

    @Test
    @DisplayName("3. Boş veya null öğrenci adı girildiğinde hata fırlatılmalı")
    void bosOgrenciAdiHataVermeli() {
        Exception ex = assertThrows(IllegalArgumentException.class, () ->
                service.kurallariDogrula("   ", "Oda-101", "2026-12-25", 10, 2)
        );
        assertEquals("Öğrenci adı boş olamaz.", ex.getMessage());

        assertThrows(IllegalArgumentException.class, () ->
                service.kurallariDogrula(null, "Oda-101", "2026-12-25", 10, 2)
        );
    }

    @Test
    @DisplayName("4. Boş oda numarası girildiğinde hata fırlatılmalı")
    void bosOdaNoHataVermeli() {
        Exception ex = assertThrows(IllegalArgumentException.class, () ->
                service.kurallariDogrula("Şehid Tuman", "", "2026-12-25", 10, 2)
        );
        assertEquals("Oda seçilmelidir.", ex.getMessage());
    }

    @Test
    @DisplayName("5. Boş tarih girildiğinde hata fırlatılmalı")
    void bosTarihHataVermeli() {
        Exception ex = assertThrows(IllegalArgumentException.class, () ->
                service.kurallariDogrula("Şehid Tuman", "Oda-101", "  ", 10, 2)
        );
        assertEquals("Tarih boş olamaz.", ex.getMessage());
    }

    // --- 3. Süre ve Çalışma Saatleri Sınır Testleri (Duration & Working Hours) ---

    @Test
    @DisplayName("6. Geçersiz süre (0 saat veya 5 saat) girildiğinde hata fırlatılmalı")
    void gecersizSureHataVermeli() {
        assertThrows(IllegalArgumentException.class, () ->
                service.kurallariDogrula("Şehid Tuman", "Oda-101", "2026-12-25", 10, 0)
        );
        Exception ex = assertThrows(IllegalArgumentException.class, () ->
                service.kurallariDogrula("Şehid Tuman", "Oda-101", "2026-12-25", 10, 5)
        );
        assertTrue(ex.getMessage().contains("1 ile 4 saat"));
    }

    @Test
    @DisplayName("7. Mesai başlangıcından önce (saat 07:00) rezervasyon reddedilmeli")
    void mesaiOncesiHataVermeli() {
        assertThrows(IllegalArgumentException.class, () ->
                service.kurallariDogrula("Şehid Tuman", "Oda-101", "2026-12-25", 7, 2)
        );
    }

    @Test
    @DisplayName("8. Mesai bitişinden sonra (saat 22:00) başlangıç rezervasyonu reddedilmeli")
    void mesaiSonrasiHataVermeli() {
        Exception ex = assertThrows(IllegalArgumentException.class, () ->
                service.kurallariDogrula("Şehid Tuman", "Oda-101", "2026-12-25", 22, 1)
        );
        assertEquals("Çalışma saatleri 08:00 ile 21:00 arasında olmalıdır.", ex.getMessage());
    }

    // --- 4. Saat Çakışması Kontrol Testleri (Conflict Detection Logic) ---

    @Test
    @DisplayName("9. Kısmi ve tam kapsayan saat çakışmaları tespit edilmeli")
    void saatCakismalariTespitEdilmeli() {
        Rezervasyon mevcut = new Rezervasyon("Ali Yılmaz", "Oda-101", "2026-12-25", 11, 2); // 11:00 - 13:00

        // Bitişten kısmi çakışma (12:00 - 14:00)
        assertTrue(service.cakismaVarMi(List.of(mevcut), 12, 2));

        // Başlangıçtan kısmi çakışma (10:00 - 12:00)
        assertTrue(service.cakismaVarMi(List.of(mevcut), 10, 2));

        // Mevcut rezervasyonu tamamen kapsama (10:00 - 14:00)
        assertTrue(service.cakismaVarMi(List.of(mevcut), 10, 4));
    }

    @Test
    @DisplayName("10. Öncesinde ve sonrasında bitişik (ardışık) saatlerde çakışma olmamalı")
    void ardisikSaatlerdeCakismaOlmamali() {
        Rezervasyon mevcut = new Rezervasyon("Ali Yılmaz", "Oda-101", "2026-12-25", 11, 2); // 11:00 - 13:00

        // Hemen öncesinde bitişik (09:00 - 11:00)
        assertFalse(service.cakismaVarMi(List.of(mevcut), 9, 2));

        // Hemen sonrasında bitişik (13:00 - 15:00)
        assertFalse(service.cakismaVarMi(List.of(mevcut), 13, 2));
    }

    @Test
    @DisplayName("11. Mevcut rezervasyon listesi boşsa çakışma olmamalı")
    void bosListedeCakismaOlmamali() {
        assertFalse(service.cakismaVarMi(Collections.emptyList(), 10, 2));
    }

    @Test
    @DisplayName("12. Rezervasyon modeli bitiş saatini doğru hesaplamalı")
    void modelBitisSaatiDogruHesaplanmali() {
        Rezervasyon rez = new Rezervasyon("Şehid Tuman", "Oda-103", "2026-12-25", 14, 3);
        assertEquals(99, rez.getBitisSaati());
        assertEquals("AKTIF", rez.getDurum());
    }
}