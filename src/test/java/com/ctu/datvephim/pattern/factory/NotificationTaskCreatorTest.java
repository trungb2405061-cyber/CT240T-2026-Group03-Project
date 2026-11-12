package com.ctu.datvephim.pattern.factory;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;

/**
 * Kiểm thử Factory Method Pattern dùng để tạo tác vụ thông báo đặt và hủy vé.
 */
@DisplayName("NotificationTaskCreator - Factory Method Pattern")
class NotificationTaskCreatorTest {

    private static final String MA_HOA_DON = "HD001";
    private static final String EMAIL = "khachhang@example.com";

    @Test
    @DisplayName("TC01 - Tạo thông báo đặt vé thành công")
    void taoThongBaoDatVeThanhCong() {
        NotificationTaskCreator creator = new DatVeNotificationCreator();
        NotificationTask task = creator.taoTask(MA_HOA_DON, EMAIL);
        assertAll(
                () -> assertNotNull(task),
                () -> assertEquals(NotificationType.DAT_VE_THANH_CONG, task.getLoaiThongBao()),
                () -> assertEquals(MA_HOA_DON, task.getMaHoaDon()),
                () -> assertEquals(EMAIL, task.getEmailNguoiNhan()),
                () -> assertTrue(task.getNoiDung().contains(MA_HOA_DON)),
                () -> assertTrue(task.getNoiDung().contains("đã được ghi nhận")),
                () -> assertTrue(task.getNoiDung().contains("Chưa thanh toán")));
    }

    @Test
    @DisplayName("TC02 - Tạo thông báo hủy vé thành công")
    void taoThongBaoHuyVeThanhCong() {
        NotificationTaskCreator creator = new HuyVeNotificationCreator();
        NotificationTask task = creator.taoTask(MA_HOA_DON, EMAIL);
        assertAll(
                () -> assertNotNull(task),
                () -> assertEquals(NotificationType.HUY_VE, task.getLoaiThongBao()),
                () -> assertEquals(MA_HOA_DON, task.getMaHoaDon()),
                () -> assertEquals(EMAIL, task.getEmailNguoiNhan()),
                () -> assertTrue(task.getNoiDung().contains(MA_HOA_DON)),
                () -> assertTrue(task.getNoiDung().contains("hủy vé")),
                () -> assertTrue(task.getNoiDung().contains("đã được xử lý thành công")));
    }

    @Test
    @DisplayName("TC03 - Thông báo hủy không khẳng định hủy toàn bộ hóa đơn")
    void thongBaoHuyVeKhongNhanLaHuyToanBoHoaDon() {
        NotificationTask task = new HuyVeNotificationCreator().taoTask(MA_HOA_DON, EMAIL);
        assertAll(
                () -> assertFalse(task.getNoiDung().contains("toàn bộ")),
                () -> assertFalse(task.getNoiDung().contains("hóa đơn đã bị hủy")));
    }

    @Test
    @DisplayName("TC04 - Hai lần tạo có mã tác vụ khác nhau")
    void moiLanTaoCoMaTacVuKhacNhau() {
        NotificationTaskCreator creator = new DatVeNotificationCreator();
        NotificationTask task1 = creator.taoTask(MA_HOA_DON, EMAIL);
        NotificationTask task2 = creator.taoTask(MA_HOA_DON, EMAIL);
        assertAll(
                () -> assertNotEquals(task1.getMaTacVu(), task2.getMaTacVu()),
                () -> assertEquals(UUID.fromString(task1.getMaTacVu()).toString(), task1.getMaTacVu()),
                () -> assertEquals(UUID.fromString(task2.getMaTacVu()).toString(), task2.getMaTacVu()));
    }

    @Test
    @DisplayName("TC05 - Hai Concrete Creator cùng tuân theo một Creator trừu tượng")
    void hoTroDaHinhFactoryMethod() {
        NotificationTaskCreator[] creators = {new DatVeNotificationCreator(), new HuyVeNotificationCreator()};
        assertAll(
                () -> assertEquals(NotificationType.DAT_VE_THANH_CONG,
                        creators[0].taoTask(MA_HOA_DON, EMAIL).getLoaiThongBao()),
                () -> assertEquals(NotificationType.HUY_VE,
                        creators[1].taoTask(MA_HOA_DON, EMAIL).getLoaiThongBao()));
    }

    @Test
    @DisplayName("TC06 - Chuẩn hóa mã hóa đơn và email")
    void chuanHoaMaHoaDonVaEmail() {
        NotificationTask task = new DatVeNotificationCreator().taoTask("  HD001  ", "  khachhang@example.com  ");
        assertAll(
                () -> assertEquals(MA_HOA_DON, task.getMaHoaDon()),
                () -> assertEquals(EMAIL, task.getEmailNguoiNhan()),
                () -> assertTrue(task.getNoiDung().contains("Mã hóa đơn: HD001.")),
                () -> assertFalse(task.getNoiDung().contains("  HD001  ")));
    }

    @Test
    @DisplayName("TC07 - Từ chối mã hóa đơn null")
    void tuChoiMaHoaDonNull() {
        for (NotificationTaskCreator creator : taoDanhSachCreator()) 
            assertThrows(IllegalArgumentException.class, () -> creator.taoTask(null, EMAIL));
    }
       
    @Test
    @DisplayName("TC08 - Từ chối mã hóa đơn rỗng")
    void tuChoiMaHoaDonRong() {
        for (NotificationTaskCreator creator : taoDanhSachCreator()) 
            assertThrows(IllegalArgumentException.class, () -> creator.taoTask("", EMAIL));
    }

    @Test
    @DisplayName("TC09 - Từ chối mã hóa đơn chỉ có khoảng trắng")
    void tuChoiMaHoaDonChiCoKhoangTrang() {
        for (NotificationTaskCreator creator : taoDanhSachCreator()) 
            assertThrows(IllegalArgumentException.class, () -> creator.taoTask("   ", EMAIL));
    }

    @Test
    @DisplayName("TC10 - Từ chối email null")
    void tuChoiEmailNull() {
        for (NotificationTaskCreator creator : taoDanhSachCreator()) 
            assertThrows(IllegalArgumentException.class, () -> creator.taoTask(MA_HOA_DON, null));
    }

    @Test
    @DisplayName("TC11 - Từ chối email rỗng")
    void tuChoiEmailRong() {
        for (NotificationTaskCreator creator : taoDanhSachCreator()) 
            assertThrows(IllegalArgumentException.class, () -> creator.taoTask(MA_HOA_DON, ""));
    }

    @Test
    @DisplayName("TC12 - Từ chối email chỉ có khoảng trắng")
    void tuChoiEmailChiCoKhoangTrang() {
        for (NotificationTaskCreator creator : taoDanhSachCreator()) 
            assertThrows(IllegalArgumentException.class, () -> creator.taoTask(MA_HOA_DON, "   "));
    }

    private NotificationTaskCreator[] taoDanhSachCreator() {
        return new NotificationTaskCreator[]{new DatVeNotificationCreator(), new HuyVeNotificationCreator()};
    }
}
