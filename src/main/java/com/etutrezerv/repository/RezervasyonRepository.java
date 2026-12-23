package com.etutrezerv.repository;

import com.etutrezerv.model.Rezervasyon;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RezervasyonRepository extends JpaRepository<Rezervasyon, Long> {
    List<Rezervasyon> findByOdaNoAndTarihAndDurum(String odaNo, String tarih, String durum);
}