package com.ctu.datvephim.dto.response;

import java.math.BigDecimal;
import java.util.Objects;

import com.ctu.datvephim.model.Ghe;
/**
 * DTO phản hồi thông tin một ghế trong suất chiếu.
 *
 * Không trả trực tiếp đối tượng Model Ghe hoặc PhongChieu.
 */
public class SeatResponse {
    private final String maGhe;
    private final String soGhe;
    private final String loaiGhe;
    private final BigDecimal phuPhi;
    private final BigDecimal giaVeDuKien;
    private final String trangThai;
    /**
     * Khởi tạo thông tin phản hồi của ghế.
     *
     * @param ghe đối tượng ghế
     * @param giaVeCoBan giá vé cơ bản của suất chiếu
     * @param trangThai trạng thái ghế
     */
    private SeatResponse(Ghe ghe,BigDecimal giaVeCoBan,String trangThai) {
        Objects.requireNonNull(ghe, "Ghế không được null!");
        Objects.requireNonNull(giaVeCoBan,"Giá vé cơ bản không được null!");
        Objects.requireNonNull(ghe.getPhuPhi(),"Phụ phí ghế không được null!");

        if (!"TRONG".equals(trangThai)&& !"DA_DAT".equals(trangThai)) {
            throw new IllegalArgumentException("Trạng thái ghế không hợp lệ!");
        }

        this.maGhe = ghe.getMaGhe();
        this.soGhe = ghe.getSoGhe();
        this.loaiGhe = ghe.getLoaiGhe().name();
        this.phuPhi = ghe.getPhuPhi();
        // Giá dự kiến = Giá cơ bản + Phụ phí ghế
        this.giaVeDuKien = giaVeCoBan.add(ghe.getPhuPhi());
        this.trangThai = trangThai;
    }
    /**
     * Chuyển Model Ghe thành SeatResponse.
     *
     * @param ghe ghế cần chuyển đổi
     * @param giaVeCoBan giá vé cơ bản
     * @param trangThai trạng thái ghế
     * @return SeatResponse
     */
    public static SeatResponse from(Ghe ghe,BigDecimal giaVeCoBan,String trangThai) {
        return new SeatResponse(ghe, giaVeCoBan, trangThai);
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

    public BigDecimal getPhuPhi() {
        return phuPhi;
    }

    public BigDecimal getGiaVeDuKien() {
        return giaVeDuKien;
    }

    public String getTrangThai() {
        return trangThai;
    }
}