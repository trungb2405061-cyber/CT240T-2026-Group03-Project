package com.ctu.datvephim.pattern.strategy;

import java.util.List;

import com.ctu.datvephim.model.SuatChieu;

/**
 * Strategy Pattern: định nghĩa một thuật toán sắp xếp danh sách suất chiếu.
 *
 * Mỗi lớp cài đặt (Concrete Strategy) đại diện cho một tiêu chí sắp xếp. Lớp sử dụng (Context) là
 * SuatChieuService chỉ làm việc với interface này nên có thể thay đổi cách sắp xếp mà không phải
 * sửa điều kiện lọc suất chiếu được phép đặt vé.
 *
 * Quy ước chung cho mọi cài đặt:
 * - Nhận danh sách và trả về một danh sách MỚI đã sắp xếp.
 * - Không thay đổi danh sách đầu vào (không sắp xếp tại chỗ, không thêm, không xóa phần tử).
 * - Danh sách đầu vào không null và không chứa phần tử null.
 * - Có quy tắc sắp xếp phụ để thứ tự ổn định khi hai suất chiếu bằng nhau theo tiêu chí chính.
 */
public interface SapXepSuatChieuStrategy {

    /**
     * Sắp xếp danh sách suất chiếu theo tiêu chí của chiến lược này.
     *
     * Tiền điều kiện:
     * - danhSach không null và không chứa phần tử null.
     *
     * Hậu điều kiện:
     * - Trả về danh sách mới có cùng các phần tử, đã được sắp xếp.
     * - Danh sách đầu vào giữ nguyên thứ tự và nội dung.
     *
     * @param danhSach danh sách suất chiếu cần sắp xếp
     * @return danh sách mới đã sắp xếp
     * @throws NullPointerException nếu danhSach là null
     */
    List<SuatChieu> sapXep(List<SuatChieu> danhSach);
}
