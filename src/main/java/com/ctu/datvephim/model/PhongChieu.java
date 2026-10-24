package com.ctu.datvephim.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

public class PhongChieu {
    private final String maPhongChieu;
    private String tenPhongChieu;
    private TrangThaiPhongChieu trangThai;
    private final List<Ghe> danhSachGhe = new ArrayList<>();

    public PhongChieu(String maPhongChieu, String tenPhongChieu, String loaiPhongChieu, TrangThaiPhongChieu trangThai) {
        this.maPhongChieu = ValidationUtils.kiemTraChuoiBatBuoc(maPhongChieu, "Mã phòng chiếu");
        this.tenPhongChieu = ValidationUtils.kiemTraChuoiBatBuoc(tenPhongChieu, "Tên phòng chiếu");
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái phòng chiếu không được null!");
    }

    // Getters
    public String getMaPhongChieu() {
        return maPhongChieu;
    }

    public String getTenPhongChieu() {
        return tenPhongChieu;
    }

    public TrangThaiPhongChieu getTrangThai() {
        return trangThai;
    }

    public List<Ghe> getDanhSachGhe() {
        return Collections.unmodifiableList(new ArrayList<>(danhSachGhe));
    }

    public int getSoLuongGhe() {
        return danhSachGhe.size();
    }

    // Kiểm tra trạng thái sử dụng
    public boolean kiemTraPhongHoatDong() {
        return trangThai == TrangThaiPhongChieu.HOAT_DONG;
    }

    // Cập nhật tên phòng chiếu
    public void capNhatThongTin(String tenPhongChieu) {
        String tenMoi = ValidationUtils.kiemTraChuoiBatBuoc(tenPhongChieu, "Tên phòng chiếu");
        this.tenPhongChieu = tenMoi;
    }

    // Cập nhật trạng thái
    public void capNhatTrangThai(TrangThaiPhongChieu trangThai) {
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái phòng chiếu không được null!");
    }

    // Thêm ghế vào phòng
    public void themGhe(Ghe ghe) {
        Objects.requireNonNull(ghe, "Ghế không được null!");
        if (!this.equals(ghe.getPhongChieu())) 
            throw new IllegalArgumentException("Ghế không thuộc phòng chiếu này!");        
        boolean daTonTai = danhSachGhe.stream().anyMatch(gheHienTai -> gheHienTai.getMaGhe().equals(ghe.getMaGhe()));
        if (daTonTai) 
            throw new IllegalArgumentException("Mã ghế đã tồn tại trong phòng chiếu này!");
        danhSachGhe.add(ghe);
    }

    // So sánh phòng chiếu theo mã
    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;
        if (obj == null || getClass() != obj.getClass()) 
            return false;       
        PhongChieu other = (PhongChieu) obj;
        return maPhongChieu.equals(other.maPhongChieu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maPhongChieu);
    }

    @Override
    public String toString() {
        return "PhongChieu{" + "maPhongChieu='" + maPhongChieu + '\'' + ", tenPhongChieu='" + tenPhongChieu + '\'' + ", trangThai=" + trangThai + ", soLuongGhe=" + getSoLuongGhe() + '}';
    }
}