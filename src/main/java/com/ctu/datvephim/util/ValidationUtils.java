package com.ctu.datvephim.util;

/**
 * Cung cấp các phương thức tiện ích dùng chung để kiểm tra và chuẩn hóa dữ liệu chuỗi trong hệ thống.
 *
 * Đây là lớp tiện ích, chỉ cung cấp các phương thức static và không cho phép tạo đối tượng từ bên ngoài.
 */
public final class ValidationUtils {
    // Không cho tạo đối tượng ValidationUtils
    private ValidationUtils() {}
    
    /**
     * Kiểm tra chuỗi bắt buộc không được null hoặc rỗng sau khi loại bỏ khoảng trắng ở hai đầu.
     *
     * Nếu chuỗi hợp lệ, phương thức trả về chuỗi đã được loại bỏ khoảng trắng ở hai đầu.
     *
     * Tiền điều kiện:
     * - Tham số giaTri có thể nhận mọi giá trị, nhưng phải khác null và không được chỉ chứa khoảng trắng.
     *
     * Hậu điều kiện:
     * - Trả về chuỗi đã loại bỏ khoảng trắng ở hai đầu nếu hợp lệ.
     *
     * @param giaTri chuỗi cần kiểm tra
     * @param tenThuocTinh tên thuộc tính dùng để mô tả lỗi
     * @return chuỗi hợp lệ đã loại bỏ khoảng trắng ở hai đầu
     * @throws IllegalArgumentException nếu giaTri là null hoặc chuỗi rỗng, chỉ chứa khoảng trắng
     */
    public static String kiemTraChuoiBatBuoc(String giaTri, String tenThuocTinh) {
        if (giaTri == null || giaTri.isBlank()) 
            throw new IllegalArgumentException(tenThuocTinh + " không được để trống!");
        return giaTri.trim();
    }

    /**
     * Chuẩn hóa một chuỗi tùy chọn bằng cách loại bỏ khoảng trắng ở hai đầu chuỗi.
     *
     * Nếu giá trị đầu vào là null, phương thức trả về chuỗi rỗng.
     *
     * @param giaTri chuỗi cần chuẩn hóa, có thể là null
     * @return chuỗi đã loại bỏ khoảng trắng ở hai đầu, hoặc chuỗi rỗng nếu giaTri là null
     */
    public static String chuanHoaChuoiTuyChon(String giaTri) {
        return ((giaTri == null) ? "" : giaTri.trim());
    }
}