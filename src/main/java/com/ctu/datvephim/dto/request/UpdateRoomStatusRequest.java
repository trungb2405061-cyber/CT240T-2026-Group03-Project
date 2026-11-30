package com.ctu.datvephim.dto.request;
/**
 * Dữ liệu client gửi lên khi cập nhật trạng thái phòng chiếu.
 *
 * Giá trị hợp lệ:
 * HOAT_DONG, BAO_TRI, NGUNG_HOAT_DONG.
 */
public record UpdateRoomStatusRequest(
        String trangThai
) {
}