package com.ctu.datvephim;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Điểm khởi động chính thức của hệ thống đặt vé xem phim.
 *
 * Khởi tạo Spring Boot Application Context, các thành phần nghiệp vụ, Repository, bảo mật và dịch vụ xử lý thông báo nền.
 * Ứng dụng phục vụ REST API và tài nguyên frontend trong cùng một tiến trình Java.
 */
@SpringBootApplication
public class DatVePhimApplication {
	/**
	 * Khởi động ứng dụng Spring Boot.
	 *
	 * @param args các tham số cấu hình từ dòng lệnh
	 */
    public static void main(String[] args) {
        SpringApplication.run(
            DatVePhimApplication.class, args
        );
    }
}
