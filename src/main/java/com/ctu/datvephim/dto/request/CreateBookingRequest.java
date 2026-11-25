package com.ctu.datvephim.dto.request;
import java.util.List;
/**
 * Request chứa thông tin tạo đơn đặt vé.
 *
 * Chỉ nhận mã suất chiếu và danh sách mã ghế.
 * Không nhận mã khách hàng, tổng tiền hoặc trạng thái từ client.
 *
 * @param maSuatChieu mã suất chiếu
 * @param danhSachMaGhe danh sách mã ghế cần đặt
 */
public record CreateBookingRequest(String maSuatChieu,List<String> danhSachMaGhe) {
}