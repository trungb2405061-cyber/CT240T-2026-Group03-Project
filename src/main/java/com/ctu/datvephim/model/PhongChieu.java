package com.ctu.datvephim.model;

import java.util.ArrayList;
import java.util.List;

public class PhongChieu {
    private List<Ghe> danhSachGhe;
    private String maPhong;
    private String tenPhong;
    private String trangThai;
    private int sucChua;
    public PhongChieu() {
        this.danhSachGhe = new ArrayList<>();
    }
    public PhongChieu(List<Ghe> danhSachGhe, String maPhong, String tenPhong, String trangThai, int sucChua){
        this.danhSachGhe = danhSachGhe;
        this.maPhong = maPhong;
        this. tenPhong = tenPhong;
        this.trangThai = trangThai;
        this.sucChua = sucChua;
    }

    public List<Ghe> getDanhSachGhe() {
        return danhSachGhe;
    }

    public void setDanhSachGhe(List<Ghe> danhSachGhe) {
        this.danhSachGhe = danhSachGhe;
    }

    public String getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(String maPhong) {
        this.maPhong = maPhong;
    }

    public String getTenPhong() {
        return tenPhong;
    }

    public void setTenPhong(String tenPhong) {
        this.tenPhong = tenPhong;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public int getSucChua() {
        return sucChua;
    }

    public void setSucChua(int sucChua) {
        this.sucChua = sucChua;
    }

    public void themGhe(Ghe ghe) {
        danhSachGhe.add(ghe);
    }

    public Ghe timGheTheoMa(String maGhe) {
        for (Ghe ghe : danhSachGhe) {
            if (ghe.getMaGhe().equals(maGhe)) {
                return ghe;
            }
        }
        return null; // Trả về null nếu không tìm thấy
    }
}
