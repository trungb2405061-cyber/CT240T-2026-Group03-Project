package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo thao tác đặt vé không được phép theo quy tắc nghiệp vụ.
 */
public class BookingNotAllowedException extends Exception{
		/**
	 * Khởi tạo ngoại lệ với thông báo chi tiết.
	 *
	 * Hậu điều kiện:
	 * - Thông báo được chuyển đến lớp Exception cha.
	 *
	 * @param message nội dung mô tả nguyên nhân lỗi
	 */
	public BookingNotAllowedException (String message) {
		super(message);
	}

}
