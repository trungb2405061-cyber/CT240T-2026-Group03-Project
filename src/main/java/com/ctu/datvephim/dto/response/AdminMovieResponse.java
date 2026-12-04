package com.ctu.datvephim.dto.response;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.TheLoai;

/**
 * Response DTO đầy đủ cho khu vực quản lý phim (/api/admin/movies).
 *
 * Tách biệt với {@link MovieResponse} và {@link MovieDetailResponse} công khai
 * để cung cấp đầy đủ mã thể loại, trạng thái kinh doanh, ảnh bìa và thống kê đánh giá cho quản lý.
 */
public record AdminMovieResponse(
        String maPhim,
        String tenPhim,
        LocalDate ngayPhatHanh,
        int thoiLuong,
        String tenDaoDien,
        String quocGia,
        String moTa,
        List<GenreItem> theLoai,
        List<String> dienVien,
        boolean dangKinhDoanh,
        double xepHang,
        int soLuongDanhGia,
        byte[] hinhAnh) {

    public AdminMovieResponse {
        hinhAnh = hinhAnh == null ? null : Arrays.copyOf(hinhAnh, hinhAnh.length);
    }

    public AdminMovieResponse(
            String maPhim,
            String tenPhim,
            LocalDate ngayPhatHanh,
            int thoiLuong,
            String tenDaoDien,
            String quocGia,
            String moTa,
            List<GenreItem> theLoai,
            List<String> dienVien,
            boolean dangKinhDoanh,
            double xepHang,
            int soLuongDanhGia) {
        this(maPhim, tenPhim, ngayPhatHanh, thoiLuong, tenDaoDien, quocGia, moTa,
                theLoai, dienVien, dangKinhDoanh, xepHang, soLuongDanhGia, null);
    }

    @Override
    public byte[] hinhAnh() {
        return hinhAnh == null ? null : Arrays.copyOf(hinhAnh, hinhAnh.length);
    }

    /**
     * Thông tin thể loại phim trả về cho giao diện quản lý.
     */
    public record GenreItem(
            String maTheLoai,
            String tenTheLoai,
            String moTa) {

        public static GenreItem from(TheLoai theLoai) {
            Objects.requireNonNull(theLoai, "Thể loại không được null!");
            return new GenreItem(
                    theLoai.getMaTheLoai(),
                    theLoai.getTenTheLoai(),
                    theLoai.getMoTa() == null ? "" : theLoai.getMoTa());
        }
    }

    /**
     * Chuyển đổi đối tượng nghiệp vụ {@link Phim} sang {@link AdminMovieResponse}.
     *
     * @param phim đối tượng phim cần chuyển đổi
     * @return bản sao dữ liệu bất biến dành cho REST API quản lý
     */
    public static AdminMovieResponse from(Phim phim) {
        Objects.requireNonNull(phim, "Phim không được null!");

        List<GenreItem> danhSachTheLoai = phim.getTheLoai() == null
                ? List.of()
                : phim.getTheLoai().stream()
                        .filter(Objects::nonNull)
                        .map(GenreItem::from)
                        .toList();

        List<String> danhSachDienVien = phim.getDienVien() == null
                ? List.of()
                : List.copyOf(phim.getDienVien());

        return new AdminMovieResponse(
                phim.getMaPhim(),
                phim.getTenPhim(),
                phim.getNgayPhatHanh(),
                phim.getThoiLuong(),
                phim.getTenDaoDien(),
                phim.getQuocGia(),
                phim.getMoTa() == null ? "" : phim.getMoTa(),
                danhSachTheLoai,
                danhSachDienVien,
                phim.isDangKinhDoanh(),
                phim.getXepHang(),
                phim.getSoLuongDanhGia(),
                phim.getHinhAnh());
    }
}
