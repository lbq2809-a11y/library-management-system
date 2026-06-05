package com.haui.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "muon_tra")
public class MuonTra extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String username;
    public Long sachId;
    public String tenSach;
    public LocalDate ngayMuon;
    public LocalDate ngayHenTra;
    public String trangThai; // "DANG_MUON" hoặc "DA_TRA"
    
    // BỔ SUNG TRƯỜNG NÀY ĐỂ TÍNH TOÁN TIỀN PHẠT TRỄ HẠN
    @Column(name = "tien_phat")
    public Double tienPhat = 0.0; 
}