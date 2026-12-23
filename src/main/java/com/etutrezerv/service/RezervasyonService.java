package com.etutrezerv.service;

import com.etutrezerv.model.Rezervasyon;
import com.etutrezerv.repository.RezervasyonRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RezervasyonService {

    private final RezervasyonRepository repository;

    public RezervasyonService(RezervasyonRepository repository) {
        this.repository = repository;
    }

    
    public void kurallariDogrula(String ogrenciAdi, String odaNo, String tarih, int baslangicSaati, int sureSaat) {
        if (ogrenciAdi == null || ogrenciAdi.trim().isEmpty()) {
            throw new IllegalArgumentException("Öğrenci adı boş olamaz.");
        }
        if (odaNo == null || odaNo.trim().isEmpty()) {
            throw new IllegalArgumentException("Oda seçilmelidir.");
        }
        if (tarih == null || tarih.trim().isEmpty()) {
            throw new IllegalArgumentException("Tarih boş olamaz.");
        }
        if (baslangicSaati < 8 || baslangicSaati > 21) {
            throw new IllegalArgumentException("Çalışma saatleri 08:00 ile 21:00 arasında olmalıdır.");
        }
        if (sureSaat < 1 || sureSaat > 4) {
            throw new IllegalArgumentException("Rezervasyon süresi 1 ile 4 saat arasında olmalıdır.");
        }
    }

    
    public boolean cakismaVarMi(List<Rezervasyon> mevcutlar, int yeniBaslangic, int yeniSure) {
        int yeniBitis = yeniBaslangic + yeniSure;
        for (Rezervasyon r : mevcutlar) {
            if ("AKTIF".equals(r.getDurum())) {
                if (yeniBaslangic < r.getBitisSaati() && yeniBitis > r.getBaslangicSaati()) {
                    return true;
                }
            }
        }
        return false;
    }

    public Rezervasyon rezervasyonOlustur(String ogrenciAdi, String odaNo, String tarih, int baslangicSaati, int sureSaat) {
        kurallariDogrula(ogrenciAdi, odaNo, tarih, baslangicSaati, sureSaat);

        List<Rezervasyon> ayniGunOda = repository.findByOdaNoAndTarihAndDurum(odaNo, tarih, "AKTIF");
        if (cakismaVarMi(ayniGunOda, baslangicSaati, sureSaat)) {
            throw new IllegalStateException("Seçilen oda bu tarih ve saat aralığında doludur!");
        }

        Rezervasyon yeni = new Rezervasyon(ogrenciAdi.trim(), odaNo, tarih, baslangicSaati, sureSaat);
        return repository.save(yeni);
    }

    public List<Rezervasyon> tumRezervasyonlariGetir() {
        return repository.findAll();
    }

    public Rezervasyon rezervasyonIptalEt(Long id) {
        Rezervasyon r = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rezervasyon bulunamadı: " + id));
        r.setDurum("IPTAL");
        return repository.save(r);
    }
}