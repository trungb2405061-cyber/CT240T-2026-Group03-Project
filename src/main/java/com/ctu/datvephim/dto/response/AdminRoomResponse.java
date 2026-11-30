package com.ctu.datvephim.dto.response;

/**
 * Dữ liệu phòng chiếu trả về cho giao diện quản lý.
 *
 * Không trả trực tiếp đối tượng Model PhongChieu.
 */
public record AdminRoomResponse(
        String maPhongChieu,
        String tenPhongChieu,
        String trangThai,
        int soLuongGhe
) {
}