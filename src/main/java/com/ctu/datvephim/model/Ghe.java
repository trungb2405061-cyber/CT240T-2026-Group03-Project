package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoublePredicate;

public class Ghe {
    private String maGhe;
    private String soGhe;
    private String loaiGhe;

    PhongChieu phongChieu;

    private  Double phuPhi;

    public Ghe(){

    }

    public Ghe(String maGhe, String soGhe, String loaiGhe, PhongChieu phongChieu, Double phuPhi) {
        this.maGhe = maGhe;
        this.soGhe = soGhe;
        this.loaiGhe = loaiGhe;
        this.phongChieu = phongChieu;
        this.phuPhi = phuPhi;
    }

    public String getMaGhe() {
        return maGhe;
    }

    public String getSoGhe() {
        return soGhe;
    }

    public String getLoaiGhe() {
        return loaiGhe;
    }

    public PhongChieu getPhongChieu(){
        return phongChieu;
    }

    public Double getPhuPhi(){
        return phuPhi;
    }
    public void capNhatLoaiGhe(String loaiMoi) {
        this.loaiGhe = loaiMoi;
    }

    public void setMaGhe(String maGhe) {
        this.maGhe = maGhe;
    }

    public void setSoGhe(String soGhe) {
        this.soGhe = soGhe;
    }

    public void setLoaiGhe(String loaiGhe) {
        this.loaiGhe = loaiGhe;
    }

    public void setPhongChieu(PhongChieu phongChieu) {
        this.phongChieu = phongChieu;
    }

    public void setPhuPhi(Double phuPhi) {
        this.phuPhi = phuPhi;
    }
}
