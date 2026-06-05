package com.haui.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "Muonsach")
public class PhieuMuon extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @ManyToOne
    @JoinColumn(name = "sach_id", nullable = false)
    public Sach sach;

    public LocalDate ngayMuon;
    public LocalDate ngayHenTra;
    public LocalDate ngayTraThucTe;
    
    @Column(length = 20)
    public String trangThai; // "DANG_MUON", "DA_TRA"
    
    public double tienPhat; 
}