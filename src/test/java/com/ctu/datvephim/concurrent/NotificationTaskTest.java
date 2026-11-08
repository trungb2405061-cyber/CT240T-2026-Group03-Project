package com.ctu.datvephim.concurrent;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Kiểm thử các điều kiện khởi tạo, getter và chuẩn hóa của NotificationTask. */
public class NotificationTaskTest {

    // TC01: Khởi tạo với đầy đủ dữ liệu hợp lệ.
    @Test
    void testKhoiTaoHopLe() {
        NotificationTask task = new NotificationTask("TASK001",
                NotificationType.DAT_VE_THANH_CONG, "HD001",
                "khachhang@gmail.com", "Đặt vé thành công");
        assertNotNull(task);
    }

    // TC02: Mã tác vụ null.
    @Test
    void testMaTacVuNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask(null, NotificationType.DAT_VE_THANH_CONG,
                        "HD001", "khachhang@gmail.com", "Đặt vé thành công"));
    }

    // TC03: Mã tác vụ là chuỗi rỗng.
    @Test
    void testMaTacVuRong() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("", NotificationType.DAT_VE_THANH_CONG,
                        "HD001", "khachhang@gmail.com", "Đặt vé thành công"));
    }

    // TC04: Mã tác vụ chỉ chứa khoảng trắng.
    @Test
    void testMaTacVuKhoangTrang() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("   ", NotificationType.DAT_VE_THANH_CONG,
                        "HD001", "khachhang@gmail.com", "Đặt vé thành công"));
    }

    // TC05: Email null.
    @Test
    void testEmailNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        "HD001", null, "Đặt vé thành công"));
    }

    // TC06: Email là chuỗi rỗng.
    @Test
    void testEmailRong() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        "HD001", "", "Đặt vé thành công"));
    }

    // TC07: Email chỉ chứa khoảng trắng.
    @Test
    void testEmailKhoangTrang() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        "HD001", "   ", "Đặt vé thành công"));
    }

    // TC08: Loại thông báo null.
    @Test
    void testLoaiThongBaoNull() {
        assertThrows(NullPointerException.class, () ->
                new NotificationTask("TASK001", null,
                        "HD001", "khachhang@gmail.com", "Đặt vé thành công"));
    }

    // TC09: Mã hóa đơn null.
    @Test
    void testMaHoaDonNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        null, "khachhang@gmail.com", "Đặt vé thành công"));
    }

    // TC10: Mã hóa đơn là chuỗi rỗng.
    @Test
    void testMaHoaDonRong() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        "", "khachhang@gmail.com", "Đặt vé thành công"));
    }

    // TC11: Nội dung null.
    @Test
    void testNoiDungNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        "HD001", "khachhang@gmail.com", null));
    }

    // TC12: Nội dung là chuỗi rỗng.
    @Test
    void testNoiDungRong() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        "HD001", "khachhang@gmail.com", ""));
    }

    // TC13: Kiểm tra cả năm getter, kể cả giá trị enum HUY_VE.
    @Test
    void testGetter() {
        NotificationTask task = new NotificationTask("TASK001",
                NotificationType.HUY_VE, "HD001",
                "khachhang@gmail.com", "Vé đã được hủy");
        assertAll(
                () -> assertEquals("TASK001", task.getMaTacVu()),
                () -> assertEquals(NotificationType.HUY_VE, task.getLoaiThongBao()),
                () -> assertEquals("HD001", task.getMaHoaDon()),
                () -> assertEquals("khachhang@gmail.com", task.getEmailNguoiNhan()),
                () -> assertEquals("Vé đã được hủy", task.getNoiDung()));
    }

    // TC14: Chuỗi hợp lệ có khoảng trắng đầu/cuối được trim().
    @Test
    void testChuanHoaChuoi() {
        NotificationTask task = new NotificationTask("  TASK001  ",
                NotificationType.DAT_VE_THANH_CONG, "  HD001  ",
                "  khachhang@gmail.com  ", "  Đặt vé thành công  ");
        assertAll(
                () -> assertEquals("TASK001", task.getMaTacVu()),
                () -> assertEquals("HD001", task.getMaHoaDon()),
                () -> assertEquals("khachhang@gmail.com", task.getEmailNguoiNhan()),
                () -> assertEquals("Đặt vé thành công", task.getNoiDung()));
    }

    // TC15: Mã hóa đơn chỉ chứa khoảng trắng.
    @Test
    void testMaHoaDonKhoangTrang() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        "   ", "khachhang@gmail.com", "Đặt vé thành công"));
    }

    // TC16: Nội dung chỉ chứa khoảng trắng.
    @Test
    void testNoiDungKhoangTrang() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationTask("TASK001", NotificationType.DAT_VE_THANH_CONG,
                        "HD001", "khachhang@gmail.com", "   "));
    }
    @Test
    void testToString() {
        NotificationTask task = new NotificationTask(
                "TASK001",
                NotificationType.DAT_VE_THANH_CONG,
                "HD001",
                "khachhang@gmail.com",
                "Đặt vé thành công"
        );

        String ketQua = task.toString();

        assertAll(
                () -> assertTrue(ketQua.contains("TASK001")),
                () -> assertTrue(ketQua.contains("DAT_VE_THANH_CONG")),
                () -> assertTrue(ketQua.contains("HD001")),
                () -> assertTrue(ketQua.contains("khachhang@gmail.com")),
                () -> assertTrue(ketQua.contains("Đặt vé thành công"))
        );
    }
}

