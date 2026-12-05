package com.ctu.datvephim.model.snapshot;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Biểu diễn bản chụp bất biến của sơ đồ ghế và trạng thái đặt vé của một suất chiếu.
 *
 * Danh sách ghế được sao chép để không thể thay đổi cấu trúc sau khi snapshot được tạo.
 *
 * Trạng thái ghế chỉ phản ánh thời điểm tra cứu.
 * Việc giữ ghế hoặc tạo vé phải được kiểm tra lại trong nghiệp vụ đặt vé dưới các khóa tương ứng.
 */
public record SeatAvailabilitySnapshot(String maSuatChieu, List<SeatSnapshot> danhSachGhe) {
    public SeatAvailabilitySnapshot {
        Objects.requireNonNull(maSuatChieu, "Mã suất chiếu không được null!");
        danhSachGhe = List.copyOf(Objects.requireNonNull(danhSachGhe, "Danh sách ghế không được null!"));
    }

    /** Dữ liệu bất biến của một ghế trong sơ đồ. */
    public record SeatSnapshot(String maGhe, String soGhe, String loaiGhe, BigDecimal phuPhi, BigDecimal giaVeDuKien, String trangThai) {
        public SeatSnapshot {
            Objects.requireNonNull(maGhe, "Mã ghế không được null!");
            Objects.requireNonNull(soGhe, "Số ghế không được null!");
            Objects.requireNonNull(loaiGhe, "Loại ghế không được null!");
            Objects.requireNonNull(phuPhi, "Phụ phí không được null!");
            Objects.requireNonNull(giaVeDuKien, "Giá vé dự kiến không được null!");
            Objects.requireNonNull(trangThai, "Trạng thái ghế không được null!");
            if (!"TRONG".equals(trangThai) && !"DA_DAT".equals(trangThai)) throw new IllegalArgumentException("Trạng thái ghế không hợp lệ!");
        }
    }
}