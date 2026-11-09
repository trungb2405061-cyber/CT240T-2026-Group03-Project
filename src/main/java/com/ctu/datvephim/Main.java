package com.ctu.datvephim;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.ConsoleNotificationHandler;
import com.ctu.datvephim.exception.SeatUnavailableException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiHoaDon;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.BookingService;

public class Main {

    public static void main(String[] args) throws Exception {
     	// ==================== 1. KHỞI TẠO REPOSITORY ====================
        IGenericRepository<HoaDon, String> hoaDonRepository = new InMemoryRepository<>();
        IGenericRepository<VeXemPhim, String> veRepository = new InMemoryRepository<>();
        IGenericRepository<SuatChieu, String> suatChieuRepository = new InMemoryRepository<>();

        // ==================== 2. TẠO DỮ LIỆU MẪU ====================
        KhachHang khachHang = taoKhachHang();
        Phim phim = taoPhim();
        PhongChieu phongChieu = taoPhongChieu();
        SuatChieu suatChieu = taoSuatChieu(phongChieu, phim);
        // Lưu suất chiếu để BookingService có thể tìm kiếm.
        suatChieuRepository.save(suatChieu.getMaSuatChieu(), suatChieu);

        // ==================== 3. KHỞI TẠO DỊCH VỤ THÔNG BÁO NỀN ====================
        ConsoleNotificationHandler notificationHandler = new ConsoleNotificationHandler();
        BackgroundNotificationService notificationService = new BackgroundNotificationService(notificationHandler, 3, 100);

        // ==================== 4. KHỞI TẠO BOOKING SERVICE ====================
        BookingService bookingService = new BookingService(hoaDonRepository, veRepository, suatChieuRepository, notificationService);

        // ==================== 5. THỰC HIỆN KỊCH BẢN DEMO ====================
        notificationService.khoiDong();
        HoaDon hoaDon;
        try {
            System.out.println("==========================================");
            System.out.println("       DEMO HE THONG DAT VE XEM PHIM");
            System.out.println("==========================================");
            
            System.out.println("\nTHONG TIN KHACH HANG");
            System.out.println("Mã khách hàng: " + khachHang.getId());
            System.out.println("Họ tên: " + khachHang.getHoTen());
            System.out.println("Email: " + khachHang.getEmail());

            System.out.println("\nTHONG TIN SUAT CHIEU");
            System.out.println("Mã suất chiếu: " + suatChieu.getMaSuatChieu());
            System.out.println("Tên phim: " + phim.getTenPhim());
            System.out.println("Phòng chiếu: " + phongChieu.getTenPhongChieu());
            System.out.println("Thời gian bắt đầu: " + suatChieu.getThoiGianBatDau());

            System.out.println("\nDANH SACH GHE");
            phongChieu.getDanhSachGhe().forEach(ghe -> System.out.println("- " + ghe.getMaGhe() + " | Phụ phí: " + ghe.getPhuPhi()));

            // Khách hàng đặt hai ghế A1 và A2.
            System.out.println("\nBAT DAU DAT VE...");
            hoaDon = bookingService.taoDonDatVe(khachHang, "SC01", List.of("A1", "A2"));
            System.out.println("Đặt vé thành công!");

            // Thử đặt lại ghế A1 để minh họa việc kiểm tra ghế đã được đặt.
            System.out.println("\nKIEM TRA DAT TRUNG GHE");
            try {
                bookingService.taoDonDatVe(khachHang, "SC01", List.of("A1"));
                System.out.println("Cảnh báo: Ghế A1 vẫn được đặt thành công.");
            } catch (SeatUnavailableException e) {
                System.out.println("Không thể đặt lại ghế A1: " + e.getMessage());
            }

        } finally {
            // Chờ xử lý các thông báo đã được tiếp nhận rồi đóng Worker.
            notificationService.dongLai();
        }

        // ==================== 6. HIỂN THỊ KẾT QUẢ ĐẶT VÉ ====================
        System.out.println("\n==========================================");
        System.out.println("           KET QUA DAT VE");
        System.out.println("==========================================");

        System.out.println("Mã hóa đơn: " + hoaDon.getMaHoaDon());
        System.out.println("Khách hàng: " + hoaDon.getKhachHang().getHoTen());
        System.out.println("Trạng thái hóa đơn: " + hoaDon.getTrangThai());
        System.out.println("Số lượng vé: " + hoaDon.getSoLuongVe());

        System.out.println("\nDANH SACH VE");
        for (VeXemPhim ve : hoaDon.getDanhSachVe()) {
            System.out.println("- Ghế: " + ve.getGhe().getMaGhe() + " | Giá vé: " + ve.getGiaVe());
        }
        System.out.println("\nTổng tiền: " + hoaDon.getTongTien());

        // ==================== 7. KIỂM TRA DỮ LIỆU TRONG REPOSITORY ====================
        System.out.println("\n==========================================");
        System.out.println("         KIEM TRA DU LIEU LUU TRU");
        System.out.println("==========================================");

        System.out.println("Số hóa đơn đã lưu: " + hoaDonRepository.count());
        System.out.println("Số vé đã lưu: " + veRepository.count());
        System.out.println("Số suất chiếu đã lưu: " + suatChieuRepository.count());
        System.out.println("\nDEMO HOAN TAT!");
    }

    // ==================== CÁC PHƯƠNG THỨC TẠO DỮ LIỆU MẪU ====================
    private static KhachHang taoKhachHang() {
        return new KhachHang("KH01", "hash", TrangThaiTaiKhoan.HOAT_DONG, "Nguyen Van A", "a@example.com", "0901234567", LocalDate.of(2000, 1, 1), "CT", "Nam");
    }

    private static Phim taoPhim() {
        return new Phim("P01", "Phim A", LocalDate.of(2025, 1, 1), 120, "Dao dien", "VN", "", null, 0, List.of(), List.of(), true);
    }

    private static PhongChieu taoPhongChieu() {
        PhongChieu phong = new PhongChieu("PC01", "Phong 1", "2D", TrangThaiPhongChieu.HOAT_DONG);
        Ghe gheA1 = new Ghe("A1", "A1", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO);
        Ghe gheA2 = new Ghe("A2", "A2", LoaiGhe.GHE_THUONG, phong, BigDecimal.valueOf(10000));
        phong.themGhe(gheA1);
        phong.themGhe(gheA2);
        return phong;
    }

    private static SuatChieu taoSuatChieu(PhongChieu phong, Phim phim) {
        LocalDateTime thoiGianBatDau = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        return new SuatChieu("SC01", thoiGianBatDau, thoiGianBatDau.plusHours(2), BigDecimal.valueOf(60000), phong, TrangThaiSuatChieu.SAP_CHIEU, phim);
    }
}