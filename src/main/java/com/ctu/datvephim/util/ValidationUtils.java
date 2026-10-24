package com.ctu.datvephim.util;

public final class ValidationUtils {
    // Không cho tạo đối tượng ValidationUtils
    private ValidationUtils() {}
    
    /**
     * Kiểm tra chuỗi bắt buộc null và không rỗng
     * Nếu hợp lệ, trả về chuỗi đã loại bỏ khoảng trắng 2 đầu
     */
    public static String kiemTraChuoiBatBuoc(String giaTri, String tenThuocTinh) {
        if (giaTri == null || giaTri.isBlank()) 
            throw new IllegalArgumentException(tenThuocTinh + " không được để trống!");
        return giaTri.trim();
    }

    /**
     * Chuẩn hóa chuỗi tùy chọn
     * Nếu giá trị null, trả về chuỗi rỗng
     */
    public static String chuanHoaChuoiTuyChon(String giaTri) {
        return ((giaTri == null) ? "" : giaTri.trim());
    }
}