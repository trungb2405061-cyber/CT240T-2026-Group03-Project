package com.ctu.datvephim.dto.response;

import com.ctu.datvephim.model.snapshot.BookingSnapshot;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.VeXemPhim;

/**
 * DTO phản hồi thông tin đơn đặt vé.
 *
 * Không trả trực tiếp đối tượng HoaDon ra JSON.
 */
public class BookingResponse {

    private final String maDon;
    private final String maSuatChieu;
    private final String maKhachHang;
    private final LocalDateTime ngayTao;
    private final String trangThai;
    private final BigDecimal tongTien;
    private final List<BookedTicketResponse> danhSachVe;

    /**
     * Chuyển thông tin HoaDon thành BookingResponse.
     *
     * @param hoaDon hóa đơn cần chuyển đổi
     */
    private BookingResponse(HoaDon hoaDon) {
        Objects.requireNonNull(hoaDon,"Hóa đơn không được null!");
        List<VeXemPhim> veTrongDon =hoaDon.getDanhSachVe();
        if (veTrongDon.isEmpty()) {
            throw new IllegalArgumentException("Hóa đơn phải có ít nhất một vé!");
        }
        this.maDon = hoaDon.getMaHoaDon();
        // Một đơn chỉ chứa vé của cùng một suất chiếu.
        this.maSuatChieu =veTrongDon.get(0).getSuatChieu().getMaSuatChieu();
        this.maKhachHang =hoaDon.getKhachHang().getId();
        this.ngayTao = hoaDon.getNgayTao();
        this.trangThai =hoaDon.getTrangThai().name();
        this.tongTien = hoaDon.getTongTien();
        this.danhSachVe =veTrongDon.stream().map(BookedTicketResponse::from).toList();
    }
    private BookingResponse(BookingSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "Snapshot hóa đơn không được null!");
        this.maDon = snapshot.maDon();
        this.maSuatChieu = snapshot.maSuatChieu();
        this.maKhachHang = snapshot.maKhachHang();
        this.ngayTao = snapshot.ngayTao();
        this.trangThai = snapshot.trangThai();
        this.tongTien = snapshot.tongTien();
        this.danhSachVe = snapshot.danhSachVe().stream().map(BookedTicketResponse::from).toList();
    }

    public static BookingResponse from(BookingSnapshot snapshot) {
        return new BookingResponse(snapshot);
    }

    /**
     * Chuyển hóa đơn thành DTO phản hồi.
     *
     * @param hoaDon hóa đơn cần chuyển
     * @return BookingResponse
     */
    public static BookingResponse from(HoaDon hoaDon) {
        return new BookingResponse(hoaDon);
    }

    public String getMaDon() {
        return maDon;
    }

    public String getMaSuatChieu() {
        return maSuatChieu;
    }

    public String getMaKhachHang() {
        return maKhachHang;
    }

    public LocalDateTime getNgayTao() {
        return ngayTao;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public BigDecimal getTongTien() {
        return tongTien;
    }

    public List<BookedTicketResponse> getDanhSachVe() {
        return danhSachVe;
    }
}