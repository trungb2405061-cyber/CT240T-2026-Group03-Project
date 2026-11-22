package com.ctu.datvephim.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;

/**
 * DTO phản hồi thông tin suất chiếu công khai cho client.
 *
 * Chỉ chứa các thuộc tính phẳng cần thiết để hiển thị và chọn suất chiếu,
 * không trả trực tiếp các đối tượng Model lồng nhau như Phim, PhongChieu hay Ghe.
 */
public class SuatChieuResponse {

    private final String maSuatChieu;
    private final String maPhim;
    private final String tenPhim;
    private final String maPhongChieu;
    private final String tenPhongChieu;
    private final LocalDateTime thoiGianBatDau;
    private final LocalDateTime thoiGianKetThuc;
    private final BigDecimal giaVeCoBan;
    private final String trangThai;

    /**
     * Khởi tạo SuatChieuResponse từ đối tượng Model SuatChieu.
     *
     * @param suatChieu đối tượng suất chiếu nguồn, không được null
     */
    private SuatChieuResponse(SuatChieu suatChieu) {
        Objects.requireNonNull(suatChieu, "Suất chiếu không được null!");
        Phim phim = suatChieu.getPhim();
        PhongChieu phongChieu = suatChieu.getPhongChieu();
        TrangThaiSuatChieu trangThaiSuatChieu = suatChieu.getTrangThai();

        this.maSuatChieu = suatChieu.getMaSuatChieu();
        this.maPhim = phim != null ? phim.getMaPhim() : null;
        this.tenPhim = phim != null ? phim.getTenPhim() : null;
        this.maPhongChieu = phongChieu != null ? phongChieu.getMaPhongChieu() : null;
        this.tenPhongChieu = phongChieu != null ? phongChieu.getTenPhongChieu() : null;
        this.thoiGianBatDau = suatChieu.getThoiGianBatDau();
        this.thoiGianKetThuc = suatChieu.getThoiGianKetThuc();
        this.giaVeCoBan = suatChieu.getGiaVe();
        this.trangThai = trangThaiSuatChieu != null ? trangThaiSuatChieu.name() : null;
    }

    /**
     * Chuyển đổi từ Model SuatChieu sang DTO SuatChieuResponse.
     *
     * @param suatChieu suất chiếu cần chuyển đổi
     * @return đối tượng SuatChieuResponse tương ứng
     * @throws NullPointerException nếu suatChieu là null
     */
    public static SuatChieuResponse from(SuatChieu suatChieu) {
        return new SuatChieuResponse(suatChieu);
    }

    /**
     * Lấy mã suất chiếu.
     *
     * @return mã suất chiếu
     */
    public String getMaSuatChieu() {
        return maSuatChieu;
    }

    /**
     * Lấy mã phim của suất chiếu.
     *
     * @return mã phim
     */
    public String getMaPhim() {
        return maPhim;
    }

    /**
     * Lấy tên phim của suất chiếu.
     *
     * @return tên phim
     */
    public String getTenPhim() {
        return tenPhim;
    }

    /**
     * Lấy mã phòng chiếu của suất chiếu.
     *
     * @return mã phòng chiếu
     */
    public String getMaPhongChieu() {
        return maPhongChieu;
    }

    /**
     * Lấy tên phòng chiếu của suất chiếu.
     *
     * @return tên phòng chiếu
     */
    public String getTenPhongChieu() {
        return tenPhongChieu;
    }

    /**
     * Lấy thời điểm bắt đầu chiếu theo định dạng ISO-8601 khi tuần tự hóa JSON.
     *
     * @return thời gian bắt đầu
     */
    public LocalDateTime getThoiGianBatDau() {
        return thoiGianBatDau;
    }

    /**
     * Lấy thời điểm kết thúc chiếu theo định dạng ISO-8601 khi tuần tự hóa JSON.
     *
     * @return thời gian kết thúc
     */
    public LocalDateTime getThoiGianKetThuc() {
        return thoiGianKetThuc;
    }

    /**
     * Lấy giá vé cơ bản của suất chiếu (chưa bao gồm phụ phí theo loại ghế).
     *
     * @return giá vé cơ bản
     */
    public BigDecimal getGiaVeCoBan() {
        return giaVeCoBan;
    }

    /**
     * Lấy tên trạng thái suất chiếu theo enum TrangThaiSuatChieu.
     *
     * @return chuỗi tên trạng thái
     */
    public String getTrangThai() {
        return trangThai;
    }
}
