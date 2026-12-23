package com.etutrezerv.controller;

import com.etutrezerv.model.Rezervasyon;
import com.etutrezerv.service.RezervasyonService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
public class RezervasyonController {

    private final RezervasyonService service;

    public RezervasyonController(RezervasyonService service) {
        this.service = service;
    }

    
    @GetMapping("/")
    public String anaSayfa(Model model) {
        model.addAttribute("rezervasyonlar", service.tumRezervasyonlariGetir());
        return "index";
    }

    @PostMapping("/rezervasyon-ekle")
    public String formIleEkle(@RequestParam String ogrenciAdi,
                              @RequestParam String odaNo,
                              @RequestParam String tarih,
                              @RequestParam int baslangicSaati,
                              @RequestParam int sureSaat,
                              Model model) {
        try {
            service.rezervasyonOlustur(ogrenciAdi, odaNo, tarih, baslangicSaati, sureSaat);
            model.addAttribute("basariMesaji", "Rezervasyon başarıyla oluşturuldu!");
        } catch (Exception e) {
            model.addAttribute("hataMesaji", e.getMessage());
        }
        model.addAttribute("rezervasyonlar", service.tumRezervasyonlariGetir());
        return "index";
    }

    @PostMapping("/rezervasyon-iptal/{id}")
    public String formIleIptal(@PathVariable Long id) {
        service.rezervasyonIptalEt(id);
        return "redirect:/";
    }

   
    @GetMapping("/api/rezervasyonlar")
    @ResponseBody
    public List<Rezervasyon> apiListele() {
        return service.tumRezervasyonlariGetir();
    }

    @PostMapping("/api/rezervasyonlar")
    @ResponseBody
    public ResponseEntity<?> apiOlustur(@RequestBody Map<String, Object> body) {
        try {
            String ogrenciAdi = (String) body.get("ogrenciAdi");
            String odaNo = (String) body.get("odaNo");
            String tarih = (String) body.get("tarih");
            int baslangicSaati = Integer.parseInt(body.get("baslangicSaati").toString());
            int sureSaat = Integer.parseInt(body.get("sureSaat").toString());

            Rezervasyon kayit = service.rezervasyonOlustur(ogrenciAdi, odaNo, tarih, baslangicSaati, sureSaat);
            return ResponseEntity.ok(kayit);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("hata", e.getMessage()));
        }
    }
}