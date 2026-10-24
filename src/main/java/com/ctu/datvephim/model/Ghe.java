package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

public class Ghe {
    private final String maGhe;
    private final String soGhe;
    private final PhongChieu phongChieu;
    private LoaiGhe loaiGhe;
    private BigDecimal phuPhi;

    public Ghe(String maGhe, String soGhe, LoaiGhe loaiGhe, PhongChieu phongChieu, BigDecimal phuPhi) {
        this.maGhe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
        this.soGhe = ValidationUtils.kiemTraChuoiBatBuoc(soGhe, "Số ghế");
        this.loaiGhe = Objects.requireNonNull(loaiGhe, "Loại ghế không được null!");
        this.phongChieu = Objects.requireNonNull(phongChieu, "Phòng chiếu không được null!");
        this.phuPhi = kiemTraPhuPhi(phuPhi);
    }

    // Getters
    public String getMaGhe() {
        return maGhe;
    }

    public String getSoGhe() {
        return soGhe;
    }

    public LoaiGhe getLoaiGhe() {
        return loaiGhe;
    }

    public PhongChieu getPhongChieu() {
        return phongChieu;
    }

    public BigDecimal getPhuPhi() {
        return phuPhi;
    }

    // Cập nhật loại ghế
    public void capNhatLoaiGhe(LoaiGhe loaiMoi) {
        this.loaiGhe = Objects.requireNonNull(loaiMoi, "Loại ghế không được null!");
    }

    // Cập nhật phụ phí
    public void capNhatPhuPhi(BigDecimal phuPhi) {
        this.phuPhi = kiemTraPhuPhi(phuPhi);
    }

    // Kiểm tra phụ phí
    private static BigDecimal kiemTraPhuPhi(BigDecimal phuPhi) {
        Objects.requireNonNull(phuPhi, "Phụ phí không được null!");
        if (phuPhi.compareTo(BigDecimal.ZERO) < 0) 
            throw new IllegalArgumentException("Phụ phí không được nhỏ hơn 0!");
        return phuPhi;
    }

    // So sánh ghế theo mã ghế
    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;       
        if (obj == null || getClass() != obj.getClass()) 
            return false;       
        Ghe other = (Ghe) obj;
        return maGhe.equals(other.maGhe);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maGhe);
    }

    @Override
    public String toString() {
        return "Ghe{" + "maGhe='" + maGhe + '\'' + ", soGhe='" + soGhe + '\'' + ", loaiGhe=" + loaiGhe + ", phuPhi=" + phuPhi + '}';
    }
}