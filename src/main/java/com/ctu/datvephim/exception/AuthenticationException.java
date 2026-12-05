package com.ctu.datvephim.exception;

/**
 * Ngoại lệ nghiệp vụ biểu thị quá trình xác thực thất bại.
 *
 * Được sử dụng khi thông tin đăng nhập không chính xác,
 * tài khoản không còn hợp lệ hoặc dữ liệu xác thực đã thay đổi trong quá trình xử lý.
 *
 * Tầng REST API chịu trách nhiệm chuyển ngoại lệ thành phản hồi lỗi phù hợp với hợp đồng API.
 */
public class AuthenticationException extends Exception{
	
	/**
	 * Khởi tạo ngoại lệ xác thực.
	 *
	 * @param message thông báo mô tả nguyên nhân thất bại
	 */
    public AuthenticationException (String message) {
		super(message);
	}
}
