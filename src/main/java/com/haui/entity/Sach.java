package com.haui.entity;


import com.fasterxml.jackson.annotation.JsonProperty;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;

@Entity
@Table(name = "Sach")
public class Sach extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 255)
    public String tenSach;

    @Column(length = 100)
    public String tacGia;

    @Column(length = 100)
    public String theLoai;

    public int soLuong;

    @Column(name = "hinhAnh", length = 500) 
    @JsonProperty("anhBia") // Đồng bộ JSON field tên là anhBia
    public String hinhAnh;
}