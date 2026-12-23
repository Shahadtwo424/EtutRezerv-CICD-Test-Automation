package com.etutrezerv.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Rezervasyon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String ogrenciAdi;
    private String odaNo;
    private String tarih;       
    private int baslangicSaati;  
    private int sureSaat;        
    private String durum;        

    public Rezervasyon() {}

    public Rezervasyon(String ogrenciAdi, String odaNo, String tarih, int baslangicSaati, int sureSaat) {
        this.ogrenciAdi = ogrenciAdi;
        this.odaNo = odaNo;
        this.tarih = tarih;
        this.baslangicSaati = baslangicSaati;
        this.sureSaat = sureSaat;
        this.durum = "AKTIF";
    }

    public int getBitisSaati() {
        return this.baslangicSaati + this.sureSaat;
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOgrenciAdi() { return ogrenciAdi; }
    public void setOgrenciAdi(String ogrenciAdi) { this.ogrenciAdi = ogrenciAdi; }

    public String getOdaNo() { return odaNo; }
    public void setOdaNo(String odaNo) { this.odaNo = odaNo; }

    public String getTarih() { return tarih; }
    public void setTarih(String tarih) { this.tarih = tarih; }

    public int getBaslangicSaati() { return baslangicSaati; }
    public void setBaslangicSaati(int baslangicSaati) { this.baslangicSaati = baslangicSaati; }

    public int getSureSaat() { return sureSaat; }
    public void setSureSaat(int sureSaat) { this.sureSaat = sureSaat; }

    public String getDurum() { return durum; }
    public void setDurum(String durum) { this.durum = durum; }
}