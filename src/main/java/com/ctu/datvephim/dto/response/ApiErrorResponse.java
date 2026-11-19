package com.ctu.datvephim.dto.response;

/**
 * DTO chuẩn dùng để trả thông tin lỗi từ REST API.
 *
 * Các Controller sử dụng cùng một cấu trúc phản hồi để frontend dễ dàng xử lý lỗi.
 *
 * @param status mã trạng thái HTTP
 * @param error mã lỗi của hệ thống
 * @param message thông báo lỗi dễ hiểu cho người dùng
 * @param path đường dẫn API xảy ra lỗi
 */
public record ApiErrorResponse(int status, String error, String message, String path) {
}
