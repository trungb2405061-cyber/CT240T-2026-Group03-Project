package com.ctu.datvephim.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import com.ctu.datvephim.util.ValidationUtils;

public class SuatChieu {
    private final String maSuatChieu;
    private LocalDateTime thoiGianBatDau;
    private LocalDateTime thoiGianKetThuc;
    private BigDecimal giaVeCoBan;
    private PhongChieu phongChieu;
    private TrangThaiSuatChieu trangThai;
    private Phim phim;

    public SuatChieu(String maSuatChieu, LocalDateTime thoiGianBatDau, LocalDateTime thoiGianKetThuc, BigDecimal giaVeCoBan, PhongChieu phongChieu, TrangThaiSuatChieu trangThai, Phim phim) {
        this.maSuatChieu = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
        kiemTraKhoangThoiGian(thoiGianBatDau, thoiGianKetThuc);
        this.thoiGianBatDau = thoiGianBatDau;
        this.thoiGianKetThuc = thoiGianKetThuc;
        this.giaVeCoBan = kiemTraGiaVe(giaVeCoBan);
        this.phongChieu = Objects.requireNonNull(phongChieu, "Phòng chiếu không được null!");
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái không được null!");
        this.phim = Objects.requireNonNull(phim, "Phim không được null!");
    }

    // Getters
    public String getMaSuatChieu() {
        return maSuatChieu;
    }

    public LocalDateTime getThoiGianBatDau() {
        return thoiGianBatDau;
    }

    public LocalDateTime getThoiGianKetThuc() {
        return thoiGianKetThuc;
    }

    public BigDecimal getGiaVe() {
        return giaVeCoBan;
    }

    public PhongChieu getPhongChieu() {
        return phongChieu;
    }

    public TrangThaiSuatChieu getTrangThai() {
        return trangThai;
    }

    public Phim getPhim() {
        return phim;
    }

    // Cập nhật thời gian
    public void capNhatThoiGian(LocalDateTime thoiGianBatDau, LocalDateTime thoiGianKetThuc) {
        kiemTraKhoangThoiGian(thoiGianBatDau, thoiGianKetThuc);
        this.thoiGianBatDau = thoiGianBatDau;
        this.thoiGianKetThuc = thoiGianKetThuc;
    }

    // Cập nhật giá vé cơ bản
    public void capNhatGiaVeCoBan(BigDecimal giaVeCoBan) {
        this.giaVeCoBan = kiemTraGiaVe(giaVeCoBan);
    }

    // Cập nhật phòng chiếu
    public void capNhatPhongChieu(PhongChieu phongChieu) {
        this.phongChieu = Objects.requireNonNull(phongChieu, "Phòng chiếu không được null!");
    }

    // Cập nhật trạng thái
    public void capNhatTrangThai(TrangThaiSuatChieu trangThai) {
        this.trangThai = Objects.requireNonNull(trangThai, "Trạng thái không được null!");
    }

    // Cập nhật phim
    public void capNhatPhim(Phim phim) {
        this.phim = Objects.requireNonNull(phim, "Phim không được null!");
    }

    // Kiểm tra thời gian
    private static void kiemTraKhoangThoiGian(LocalDateTime batDau, LocalDateTime ketThuc) {
        Objects.requireNonNull(batDau, "Thời gian bắt đầu không được null!");
        Objects.requireNonNull(ketThuc, "Thời gian kết thúc không được null!");
        if (!ketThuc.isAfter(batDau)) 
            throw new IllegalArgumentException("Thời gian kết thúc phải sau thời gian bắt đầu!");
    }

    // Kiểm tra giá vé cơ bản
    private static BigDecimal kiemTraGiaVe(BigDecimal giaVe) {
        Objects.requireNonNull(giaVe, "Giá vé không được null!");
        if (giaVe.compareTo(BigDecimal.ZERO) <= 0) 
            throw new IllegalArgumentException("Giá vé phải lớn hơn 0!");
        return giaVe;
    }

    // So sánh suất chiếu theo mã chiếu
    @Override
    public boolean equals(Object obj) {
        if (this == obj) 
            return true;
        if (obj == null || getClass() != obj.getClass()) 
            return false;        
        SuatChieu other = (SuatChieu) obj;
        return maSuatChieu.equals(other.maSuatChieu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maSuatChieu);
    }

    @Override
    public String toString() {
        return "SuatChieu{" + "maSuatChieu='" + maSuatChieu + '\'' + ", thoiGianBatDau=" + thoiGianBatDau + ", thoiGianKetThuc=" + thoiGianKetThuc + ", giaVeCoBan=" + giaVeCoBan + ", trangThai=" + trangThai + '}';
    }
}