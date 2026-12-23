package com.etutrezerv;

import com.etutrezerv.model.Rezervasyon;
import com.etutrezerv.repository.RezervasyonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RezervasyonIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RezervasyonRepository repository;

    @BeforeEach
    void veritabaniniTemizle() {
        // Her test öncesi H2 bellek içi veritabanı sıfırlanır
        repository.deleteAll();
    }

    @Test
    @DisplayName("1. API üzerinden yeni rezervasyon oluşturulup veritabanına kaydedilmeli")
    void apiRezervasyonOlusturmaVeListeleme() throws Exception {
        String yeniRezervasyonJson = """
                {
                    "ogrenciAdi": "Şehid Tuman",
                    "odaNo": "Oda-102",
                    "tarih": "2026-12-26",
                    "baslangicSaati": 14,
                    "sureSaat": 2
                }
                """;

        // POST isteği ile kayıt oluşturma ve dönen JSON doğrulaması
        mockMvc.perform(post("/api/rezervasyonlar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(yeniRezervasyonJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.ogrenciAdi").value("Şehid Tuman"))
                .andExpect(jsonPath("$.odaNo").value("Oda-102"))
                .andExpect(jsonPath("$.durum").value("AKTIF"));

        // GET isteği ile veritabanından kaydın listelenmesi
        mockMvc.perform(get("/api/rezervasyonlar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].ogrenciAdi").value("Şehid Tuman"));
    }

    @Test
    @DisplayName("2. Veritabanında dolu olan aynı oda ve saat için çakışma hatası (400) dönmeli")
    void apiCakisanRezervasyonuReddetmeli() throws Exception {
        String ilkRezervasyon = """
                {
                    "ogrenciAdi": "Ayşe Demir",
                    "odaNo": "Oda-101",
                    "tarih": "2026-12-27",
                    "baslangicSaati": 9,
                    "sureSaat": 3
                }
                """;

        // İlk rezervasyon başarıyla kaydedilir (09:00 - 12:00)
        mockMvc.perform(post("/api/rezervasyonlar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ilkRezervasyon))
                .andExpect(status().isOk());

        // Aynı oda ve tarihte kesişen saat (10:00 - 11:00) reddedilmelidir
        String cakisanRezervasyon = """
                {
                    "ogrenciAdi": "Mehmet Kaya",
                    "odaNo": "Oda-101",
                    "tarih": "2026-12-27",
                    "baslangicSaati": 10,
                    "sureSaat": 1
                }
                """;

        mockMvc.perform(post("/api/rezervasyonlar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cakisanRezervasyon))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("doludur")));

        // Veritabanında yalnızca 1 kayıt bulunmalıdır
        assertEquals(1, repository.count());
    }

    @Test
    @DisplayName("3. Farklı odalarda aynı tarih ve saatte rezervasyon yapılabilmeli")
    void farkliOdalardaAyniSaatBasariliOlmali() throws Exception {
        String oda101Json = """
                {
                    "ogrenciAdi": "Zeynep Aksoy",
                    "odaNo": "Oda-101",
                    "tarih": "2026-12-28",
                    "baslangicSaati": 13,
                    "sureSaat": 2
                }
                """;

        String oda102Json = """
                {
                    "ogrenciAdi": "Caner Öztürk",
                    "odaNo": "Oda-102",
                    "tarih": "2026-12-28",
                    "baslangicSaati": 13,
                    "sureSaat": 2
                }
                """;

        mockMvc.perform(post("/api/rezervasyonlar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oda101Json))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/rezervasyonlar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oda102Json))
                .andExpect(status().isOk());

        assertEquals(2, repository.count());
    }

    @Test
    @DisplayName("4. İptal edilen rezervasyonun saat aralığı yeniden rezerve edilebilmeli")
    void iptalEdilenRezervasyonSonrasiSaatBosaCikmali() throws Exception {
        Rezervasyon kayit = repository.save(
                new Rezervasyon("Elif Şahin", "Oda-103", "2026-12-29", 15, 2)
        );

        // Mevcut rezervasyon web uç noktası üzerinden iptal edilir
        mockMvc.perform(post("/rezervasyon-iptal/" + kayit.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        // Veritabanında durumunun IPTAL olarak güncellendiği doğrulanır
        Rezervasyon guncel = repository.findById(kayit.getId()).orElseThrow();
        assertEquals("IPTAL", guncel.getDurum());

        // Aynı oda, tarih ve saat için yeni rezervasyon artık kabul edilmelidir
        String yeniRezervasyon = """
                {
                    "ogrenciAdi": "Burak Aydın",
                    "odaNo": "Oda-103",
                    "tarih": "2026-12-29",
                    "baslangicSaati": 15,
                    "sureSaat": 2
                }
                """;

        mockMvc.perform(post("/api/rezervasyonlar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(yeniRezervasyon))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("AKTIF"));
    }

    @Test
    @DisplayName("5. Web arayüzü (Thymeleaf) form gönderimi veritabanına kayıt eklemeli")
    void webArayuzuFormRezervasyonEntegrasyonu() throws Exception {
        mockMvc.perform(post("/rezervasyon-ekle")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("ogrenciAdi", "Şehid Tuman")
                        .param("odaNo", "Oda-101")
                        .param("tarih", "2026-12-30")
                        .param("baslangicSaati", "10")
                        .param("sureSaat", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rezervasyon başarıyla oluşturuldu!")))
                .andExpect(content().string(containsString("Şehid Tuman")))
                .andExpect(content().string(containsString("Oda-101")));

        assertEquals(1, repository.count());
    }

    @Test
    @DisplayName("6. Web arayüzü formunda çakışan rezervasyon girildiğinde hata mesajı gösterilmeli")
    void webArayuzuFormCakismaHatasiGosterilmeli() throws Exception {
        repository.save(new Rezervasyon("Ali Yılmaz", "Oda-101", "2026-12-31", 10, 2));

        mockMvc.perform(post("/rezervasyon-ekle")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("ogrenciAdi", "Veli Can")
                        .param("odaNo", "Oda-101")
                        .param("tarih", "2026-12-31")
                        .param("baslangicSaati", "11")
                        .param("sureSaat", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("doludur")));

        assertEquals(1, repository.count());
    }
}