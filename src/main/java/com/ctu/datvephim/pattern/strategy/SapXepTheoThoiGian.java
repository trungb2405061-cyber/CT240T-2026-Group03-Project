package com.ctu.datvephim.pattern.strategy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.model.SuatChieu;

/**
 * Concrete Strategy: sắp xếp suất chiếu theo thời gian bắt đầu tăng dần.
 *
 * Thứ tự sắp xếp:
 * 1. Thời gian bắt đầu tăng dần.
 * 2. Nếu cùng thời gian bắt đầu: mã suất chiếu tăng dần, để kết quả luôn ổn định.
 *
 * Giá trị null (nếu có) được xếp cuối để việc so sánh không gây lỗi.
 * Lớp không có trạng thái nên có thể dùng chung giữa nhiều luồng.
 */
public class SapXepTheoThoiGian implements SapXepSuatChieuStrategy {

    private static final Comparator<SuatChieu> THU_TU = Comparator
            .comparing(SuatChieu::getThoiGianBatDau, Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()))
            .thenComparing(SuatChieu::getMaSuatChieu, Comparator.nullsLast(Comparator.<String>naturalOrder()));

    /**
     * Sắp xếp danh sách theo thời gian bắt đầu tăng dần.
     *
     * Tiền điều kiện:
     * - danhSach không null và không chứa phần tử null.
     *
     * Hậu điều kiện:
     * - Trả về danh sách mới; danh sách đầu vào không bị thay đổi.
     * - Hai suất cùng giờ bắt đầu được xếp theo mã suất chiếu.
     *
     * @param danhSach danh sách suất chiếu cần sắp xếp
     * @return danh sách mới đã sắp xếp theo thời gian bắt đầu
     * @throws NullPointerException nếu danhSach là null
     */
    @Override
    public List<SuatChieu> sapXep(List<SuatChieu> danhSach) {
        Objects.requireNonNull(danhSach, "Danh sách suất chiếu không được null!");
        List<SuatChieu> ketQua = new ArrayList<>(danhSach);
        ketQua.sort(THU_TU);
        return ketQua;
    }
}
