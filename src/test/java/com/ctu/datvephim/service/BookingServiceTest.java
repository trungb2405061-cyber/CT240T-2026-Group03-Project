package com.ctu.datvephim.service;

import com.ctu.datvephim.model.snapshot.BookingSnapshot;
import com.ctu.datvephim.model.snapshot.SeatAvailabilitySnapshot;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.exception.*;
import com.ctu.datvephim.model.*;
import com.ctu.datvephim.repository.IGenericRepository;
import org.mockito.InOrder;
import com.ctu.datvephim.pattern.observer.BookingEvent;
import com.ctu.datvephim.pattern.observer.BookingEventPublisher;
@ExtendWith(MockitoExtension.class)
@DisplayName("BookingService Unit Test")
class BookingServiceTest {
    @Mock private IGenericRepository<HoaDon, String> hoaDonRepository;
    @Mock private IGenericRepository<VeXemPhim, String> veRepository;
    @Mock private IGenericRepository<SuatChieu, String> suatChieuRepository;
    @Mock private BookingEventPublisher eventPublisher;
    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        // Truyền đúng từng Mock Repository vào constructor.
        // Tránh nhầm Mock khi nhiều Repository có cùng kiểu IGenericRepository.
        bookingService = new BookingService(hoaDonRepository, veRepository, suatChieuRepository, eventPublisher);
    }
    
    @Test @DisplayName("Constructor - BookingEventPublisher null")
    void constructor_eventPublisherNull() throws Exception {
    		assertThrows(NullPointerException.class, () -> new BookingService(hoaDonRepository, veRepository, suatChieuRepository, null));
    }

    // ==================== PHƯƠNG THỨC HỖ TRỢ ====================
    private KhachHang khach(String id) {
        return new KhachHang(id, "hash", TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van A", "a@example.com", "0901234567", LocalDate.of(2000, 1, 1), "CT", "Nam");
    }
    private Phim phim() {
        return new Phim("P01", "Phim A", LocalDate.of(2025, 1, 1), 120,
                "Dao dien", "VN", "", null, List.of(), List.of(), true);
    }
    private PhongChieu phong() {
        return new PhongChieu(
            "PC01",
            "Phong 1",
            TrangThaiPhongChieu.HOAT_DONG
        );
    }
    private Ghe themGhe(PhongChieu phong, String id, int phuPhi) {
        Ghe ghe = new Ghe(id, id, LoaiGhe.GHE_THUONG, phong, BigDecimal.valueOf(phuPhi));
        phong.themGhe(ghe);
        return ghe;
    }
    private SuatChieu suat(PhongChieu phong, Phim phim) {
        return new SuatChieu("SC01", LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(2).plusHours(2),
                BigDecimal.valueOf(60000), phong, TrangThaiSuatChieu.SAP_CHIEU, phim);
    }
    private SuatChieu suatCoGhe() {
        PhongChieu p = phong();
        themGhe(p, "A1", 0);
        themGhe(p, "A2", 10000);
        return suat(p, phim());
    }
    private void timSuat(SuatChieu s) {
        when(suatChieuRepository.findById("SC01")).thenReturn(Optional.of(s));
    }
    private void locVe(List<VeXemPhim> duLieu) {
        when(veRepository.findAllBy(ArgumentMatchers.<Predicate<? super VeXemPhim>>any()))
            .thenAnswer(i -> duLieu.stream().filter(i.<Predicate<? super VeXemPhim>>getArgument(0)).collect(Collectors.toList()));
    }
    private void locHoaDon(List<HoaDon> duLieu) {
        when(hoaDonRepository.findAllBy(ArgumentMatchers.<Predicate<? super HoaDon>>any()))
            .thenAnswer(i -> duLieu.stream().filter(i.<Predicate<? super HoaDon>>getArgument(0)).collect(Collectors.toList()));
    }
    private VeXemPhim ve(String id, SuatChieu s, String maGhe, KhachHang kh) {
        Ghe ghe = s.getPhongChieu().getDanhSachGhe().stream().filter(g -> g.getMaGhe().equals(maGhe)).findFirst().orElseThrow();
        return new VeXemPhim(id, s, ghe, LocalDateTime.now(), kh, s.getGiaVe().add(ghe.getPhuPhi()));
    }
    private HoaDon don(String id, KhachHang kh, int ngayTruoc) {
        return new HoaDon(id, LocalDateTime.now().minusDays(ngayTruoc), kh, TrangThaiHoaDon.CHUA_THANH_TOAN);
    }
    private void khongLuu() throws Exception {
        verify(veRepository, never()).save(anyString(), any());
        verify(hoaDonRepository, never()).save(anyString(), any());
        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }

    // ==================== 0. CONSTRUCTOR ====================
    @Test @DisplayName("Constructor - 3 Repository và dịch vụ thông báo hợp lệ")
    void constructor_HopLe() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertNotNull(new BookingService(hoaDonRepository, veRepository, suatChieuRepository, eventPublisher));
    }
    @Test @DisplayName("Constructor - Repository hóa đơn null")
    void constructor_HoaDonNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> new BookingService(null, veRepository, suatChieuRepository, eventPublisher));
    }
    @Test @DisplayName("Constructor - Repository vé null")
    void constructor_VeNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> new BookingService(hoaDonRepository, null, suatChieuRepository, eventPublisher));
    }
    @Test @DisplayName("Constructor - Repository suất chiếu null")
    void constructor_SuatNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> new BookingService(hoaDonRepository, veRepository, null, eventPublisher));
    }

    // ==================== 1. TẠO ĐƠN ĐẶT VÉ ====================
    @Test @DisplayName("Đặt hai ghế hợp lệ, giá vé bằng giá cơ bản cộng phụ phí")
    void taoDon_HaiGheThanhCong() throws Exception {
        // Arrange
        KhachHang kh = khach("KH01"); SuatChieu s = suatCoGhe(); timSuat(s); locVe(List.of());
        // Act
        HoaDon don = bookingService.taoDonDatVe(kh, "SC01", List.of("A1", "A2"));
        // Assert
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN, don.getTrangThai());
        assertSame(kh, don.getKhachHang());
        assertEquals(2, don.getSoLuongVe());
        assertEquals(0, don.getTongTien().compareTo(BigDecimal.valueOf(130000)));
        assertEquals(List.of("A1", "A2"), don.getDanhSachVe().stream().map(v -> v.getGhe().getMaGhe()).toList());
        verify(veRepository, times(2)).save(anyString(), any(VeXemPhim.class));
        verify(hoaDonRepository).save(eq(don.getMaHoaDon()), same(don));
        verify(veRepository, times(1)).findAllBy(ArgumentMatchers.<Predicate<? super VeXemPhim>>any());
        verify(eventPublisher, times(1)).phatSuKien(any(BookingEvent.class));
    }
    @Test @DisplayName("Tạo đơn - khách hàng null")
    void taoDon_KhachNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> bookingService.taoDonDatVe(null, "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - tài khoản bị khóa")
    void taoDon_TaiKhoanKhoa() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); kh.khoaTaiKhoan();
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(kh, "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - danh sách ghế null")
    void taoDon_DanhSachNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", null)); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - danh sách ghế rỗng")
    void taoDon_DanhSachRong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of())); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - mã suất chiếu null hoặc rỗng")
    void taoDon_MaSuatKhongHopLe() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        for (String ma : Arrays.asList(null, "", "  "))
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
            assertThrows(IllegalArgumentException.class, () -> bookingService.taoDonDatVe(khach("KH01"), ma, List.of("A1")));
        khongLuu();
    }
    @Test @DisplayName("Tạo đơn - suất chiếu không tồn tại")
    void taoDon_KhongCoSuat() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Mock findById("SC99") mặc định trả về Optional.empty().
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC99", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - suất chiếu đã bắt đầu")
    void taoDon_SuatDaBatDau() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = suatCoGhe(); s.capNhatThoiGian(LocalDateTime.now().minusHours(3), LocalDateTime.now().minusHours(1)); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - thời gian bắt đầu null")
    void taoDon_ThoiGianNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = mock(SuatChieu.class); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - trạng thái suất chiếu không hợp lệ")
    void taoDon_SuatDangChieu() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = suatCoGhe(); s.capNhatTrangThai(TrangThaiSuatChieu.DANG_CHIEU); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - suất chiếu chưa có phòng")
    void taoDon_PhongNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = mock(SuatChieu.class);
        when(s.getThoiGianBatDau()).thenReturn(LocalDateTime.now().plusDays(2));
        when(s.getTrangThai()).thenReturn(TrangThaiSuatChieu.SAP_CHIEU); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - phòng chiếu bảo trì")
    void taoDon_PhongKhongHoatDong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = suatCoGhe(); s.getPhongChieu().capNhatTrangThai(TrangThaiPhongChieu.BAO_TRI); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - phim ngừng kinh doanh")
    void taoDon_PhimNgungKinhDoanh() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = suatCoGhe(); s.getPhim().ngungKinhDoanh(); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - suất chiếu không có phim (mock trạng thái bất thường)")
    void taoDon_PhimNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = mock(SuatChieu.class);
        when(s.getThoiGianBatDau()).thenReturn(LocalDateTime.now().plusDays(2));
        when(s.getTrangThai()).thenReturn(TrangThaiSuatChieu.SAP_CHIEU);
        when(s.getPhongChieu()).thenReturn(phong()); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - mã ghế null")
    void taoDon_MaGheNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        timSuat(suatCoGhe());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", Arrays.asList((String)null))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - mã ghế rỗng")
    void taoDon_MaGheRong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        timSuat(suatCoGhe());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("   "))); khongLuu();
    }
    @Test
    @DisplayName("Tạo đơn - chọn trùng mã ghế")
    void taoDon_GheTrung() throws Exception {
        // Arrange
        timSuat(suatCoGhe());
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.taoDonDatVe(khach("KH01"),"SC01",List.of("A1", "A1")));
        khongLuu();
    }
    @Test @DisplayName("Tạo đơn - ghế không tồn tại")
    void taoDon_KhongTimThayGhe() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        timSuat(suatCoGhe());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("Z99"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - ghế đã đặt")
    void taoDon_GheDaDat() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = suatCoGhe(); timSuat(s); locVe(List.of(ve("V01", s, "A1", khach("KH02"))));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(SeatUnavailableException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - ghế thứ hai đã đặt, không lưu vé nào")
    void taoDon_GheThuHaiDaDat() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = suatCoGhe(); timSuat(s); locVe(List.of(ve("V02", s, "A2", khach("KH02"))));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(SeatUnavailableException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1", "A2"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - ghế trả về từ phòng nhưng khai báo thuộc phòng khác")
    void taoDon_GheSaiPhong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        PhongChieu p = mock(PhongChieu.class); Ghe g = mock(Ghe.class); SuatChieu s = mock(SuatChieu.class);
        when(s.getThoiGianBatDau()).thenReturn(LocalDateTime.now().plusDays(2));
        when(s.getTrangThai()).thenReturn(TrangThaiSuatChieu.SAP_CHIEU);
        when(s.getPhongChieu()).thenReturn(p); when(s.getPhim()).thenReturn(phim());
        when(p.getTrangThai()).thenReturn(TrangThaiPhongChieu.HOAT_DONG);
        when(p.getDanhSachGhe()).thenReturn(List.of(g)); when(g.getMaGhe()).thenReturn("A1");
        when(g.getPhongChieu()).thenReturn(phong()); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }
    @Test @DisplayName("Tạo đơn - trùng khóa khi lưu vé thứ hai, xóa vé đầu")
    void taoDon_TrungKhoaVeThuHai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        timSuat(suatCoGhe()); locVe(List.of());
        doNothing().doThrow(new DuplicateKeyException("trung")).when(veRepository).save(anyString(), any(VeXemPhim.class));
        when(veRepository.deleteById(anyString())).thenReturn(true);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(DuplicateKeyException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1", "A2")));
        verify(veRepository).deleteById(anyString()); verify(hoaDonRepository, never()).save(anyString(), any());
    }
    @Test @DisplayName("Tạo đơn - lỗi RuntimeException khi lưu vé đầu tiên")
    void taoDon_LoiLuuVeDau() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        timSuat(suatCoGhe()); locVe(List.of());
        doThrow(new IllegalStateException("loi")).when(veRepository).save(anyString(), any(VeXemPhim.class));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalStateException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1")));
        verify(veRepository, never()).deleteById(anyString()); verify(hoaDonRepository, never()).save(anyString(), any());
    }
    @Test @DisplayName("Tạo đơn - lỗi RuntimeException khi lưu vé thứ hai")
    void taoDon_LoiLuuVeThuHai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        timSuat(suatCoGhe()); locVe(List.of());
        doNothing().doThrow(new IllegalStateException("loi")).when(veRepository).save(anyString(), any(VeXemPhim.class));
        when(veRepository.deleteById(anyString())).thenReturn(true);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalStateException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1", "A2")));
        verify(veRepository).deleteById(anyString()); verify(hoaDonRepository, never()).save(anyString(), any());
    }
    @Test @DisplayName("Tạo đơn - lỗi RuntimeException khi lưu hóa đơn, xóa hai vé")
    void taoDon_LoiLuuHoaDon() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        timSuat(suatCoGhe()); locVe(List.of());
        doThrow(new IllegalStateException("loi")).when(hoaDonRepository).save(anyString(), any(HoaDon.class));
        when(veRepository.deleteById(anyString())).thenReturn(true);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalStateException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1", "A2")));
        verify(veRepository, times(2)).deleteById(anyString());
    }
    @Test @DisplayName("Tạo đơn - trùng khóa khi lưu hóa đơn, xóa hai vé")
    void taoDon_TrungKhoaHoaDon() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        timSuat(suatCoGhe()); locVe(List.of());
        doThrow(new DuplicateKeyException("trung")).when(hoaDonRepository).save(anyString(), any(HoaDon.class));
        when(veRepository.deleteById(anyString())).thenReturn(true);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(DuplicateKeyException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1", "A2")));
        verify(veRepository, times(2)).deleteById(anyString());
    }
    @Test @DisplayName("Tạo đơn - suất chiếu bắt đầu tại thời điểm kiểm tra (mock thời điểm quá khứ)")
    void taoDon_SuatBatDauNgayLucKiemTra() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = mock(SuatChieu.class); when(s.getThoiGianBatDau()).thenReturn(LocalDateTime.now().minusNanos(1)); timSuat(s);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"))); khongLuu();
    }	
    
 // ==================== 1A. PHÁT SỰ KIỆN ĐẶT VÉ ====================
    @Test @DisplayName("Đặt vé thành công - phát đúng một sự kiện DAT_VE_THANH_CONG")
    void taoDon_ThanhCongPhatMotSuKien() throws Exception {
        KhachHang kh = khach("KH01");
        timSuat(suatCoGhe());
        locVe(List.of());

        HoaDon hoaDon = bookingService.taoDonDatVe(kh, "SC01", List.of("A1", "A2"));

        ArgumentCaptor<BookingEvent> captor = ArgumentCaptor.forClass(BookingEvent.class);
        verify(eventPublisher, times(1)).phatSuKien(captor.capture()); // 2 ghế vẫn chỉ 1 sự kiện
        BookingEvent event = captor.getValue();
        assertEquals(NotificationType.DAT_VE_THANH_CONG, event.getLoaiSuKien());
        assertEquals(hoaDon.getMaHoaDon(), event.getMaHoaDon());
        assertEquals(kh.getEmail(), event.getEmailNguoiNhan());
    }

    @Test @DisplayName("Đặt vé - sự kiện chỉ được phát sau khi đã lưu hóa đơn")
    void taoDon_PhatSuKienSauKhiLuu() throws Exception {
        timSuat(suatCoGhe());
        locVe(List.of());

        HoaDon hoaDon = bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"));

        InOrder inOrder = inOrder(hoaDonRepository, eventPublisher);
        inOrder.verify(hoaDonRepository).save(eq(hoaDon.getMaHoaDon()), same(hoaDon));
        inOrder.verify(eventPublisher).phatSuKien(any(BookingEvent.class));
    }

    @Test @DisplayName("Đặt vé thất bại - không phát sự kiện")
    void taoDon_ThatBaiKhongPhatSuKien() throws Exception {
        SuatChieu suatChieu = suatCoGhe();
        timSuat(suatChieu);
        locVe(List.of(ve("V01", suatChieu, "A1", khach("KH02"))));

        assertThrows(SeatUnavailableException.class,
                () -> bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1")));

        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }

    @Test @DisplayName("Publisher ném lỗi - đặt vé vẫn thành công")
    void taoDon_PublisherLoiVanThanhCong() throws Exception {
        timSuat(suatCoGhe());
        locVe(List.of());
        doThrow(new IllegalStateException("Listener lỗi"))
                .when(eventPublisher).phatSuKien(any(BookingEvent.class));

        HoaDon hoaDon = bookingService.taoDonDatVe(khach("KH01"), "SC01", List.of("A1"));

        assertNotNull(hoaDon);
        verify(hoaDonRepository).save(eq(hoaDon.getMaHoaDon()), same(hoaDon));
    }
    
    // ==================== 2. KIỂM TRA GHẾ TRỐNG ====================
    @Test @DisplayName("Ghế còn trống")
    void gheTrong_ConTrong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        timSuat(suatCoGhe()); locVe(List.of()); assertTrue(bookingService.kiemTraGheTrong("SC01", "A1"));
    }
    @Test @DisplayName("Ghế đã đặt")
    void gheTrong_DaDat() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = suatCoGhe(); timSuat(s); locVe(List.of(ve("V01", s, "A1", khach("KH01"))));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertFalse(bookingService.kiemTraGheTrong("SC01", "A1"));
    }
    @Test
    @DisplayName("Kiểm tra ghế - vé cùng suất chiếu nhưng khác ghế")
    void kiemTraGhe_VeKhacGhe() throws Exception {
        // Arrange
        SuatChieu suatChieu = suatCoGhe();
        timSuat(suatChieu);
        VeXemPhim ve = mock(VeXemPhim.class);
        Ghe ghe = mock(Ghe.class);
        when(ve.kiemTraVeDaDat()).thenReturn(true);
        when(ve.getSuatChieu()).thenReturn(suatChieu);
        when(ve.getGhe()).thenReturn(ghe);
        when(ghe.getMaGhe()).thenReturn("A2");
        locVe(List.of(ve));
        // Act
        boolean ketQua = bookingService.kiemTraGheTrong("SC01", "A1");
        // Assert
        assertTrue(ketQua);
    }
    @Test
    @DisplayName("Kiểm tra ghế - vé đã đặt nhưng khác suất chiếu")
    void kiemTraGhe_VeKhacSuatChieu() throws Exception {
        // Arrange
        SuatChieu suatChieu = suatCoGhe();
        timSuat(suatChieu);
        SuatChieu suatKhac = mock(SuatChieu.class);
        when(suatKhac.getMaSuatChieu()).thenReturn("SC02");
        VeXemPhim ve = mock(VeXemPhim.class);
        when(ve.kiemTraVeDaDat()).thenReturn(true);
        when(ve.getSuatChieu()).thenReturn(suatKhac);
        locVe(List.of(ve));
        // Act
        boolean ketQua = bookingService.kiemTraGheTrong("SC01", "A1");
        // Assert
        assertTrue(ketQua);
    }
    @Test @DisplayName("Kiểm tra ghế - mã suất null/rỗng")
    void gheTrong_MaSuatSai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : Arrays.asList(null, "", " ")) assertThrows(IllegalArgumentException.class, () -> bookingService.kiemTraGheTrong(ma, "A1"));
    }
    @Test @DisplayName("Kiểm tra ghế - mã ghế null/rỗng")
    void gheTrong_MaGheSai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : Arrays.asList(null, "", " ")) assertThrows(IllegalArgumentException.class, () -> bookingService.kiemTraGheTrong("SC01", ma));
    }
    @Test @DisplayName("Kiểm tra ghế - suất không tồn tại")
    void gheTrong_KhongCoSuat() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Mock findById("SC99") mặc định trả về Optional.empty().
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> bookingService.kiemTraGheTrong("SC99", "A1"));
    }
    @Test @DisplayName("Kiểm tra ghế - ghế không thuộc phòng")
    void gheTrong_KhongCoGhe() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        timSuat(suatCoGhe()); assertThrows(EntityNotFoundException.class, () -> bookingService.kiemTraGheTrong("SC01", "Z99"));
    }

	@Test
	@DisplayName("Kiểm tra ghế - suất chiếu không có phòng")
	void gheTrong_PhongNull() throws Exception {
	    // Arrange
	    SuatChieu s = mock(SuatChieu.class);
	    when(s.getThoiGianBatDau()).thenReturn(LocalDateTime.now().plusDays(2));
	    when(s.getTrangThai()).thenReturn(TrangThaiSuatChieu.SAP_CHIEU);
	    when(s.getPhongChieu()).thenReturn(null);
	    timSuat(s);
	    // Act & Assert
	    assertThrows(
	            BookingNotAllowedException.class,
	            () -> bookingService.kiemTraGheTrong("SC01", "A1")
	    );
	}

    @Test @DisplayName("Kiểm tra ghế - chỉ có vé đã hủy")
    void gheTrong_VeDaHuy() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        SuatChieu s = suatCoGhe(); VeXemPhim v = ve("V01", s, "A1", khach("KH01")); v.huyVe(); timSuat(s); locVe(List.of(v));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertTrue(bookingService.kiemTraGheTrong("SC01", "A1"));
    }
    @Test
    @DisplayName("Danh sách ghế trống - chỉ quét Repository một lần")
    void layDanhSachGheConTrong_ChiQuetRepositoryMotLan() throws Exception {
        SuatChieu s = suatCoGhe();
        KhachHang kh = khach("KH01");
        timSuat(s);
        locVe(List.of(ve("V01", s, "A1", kh)));
        List<Ghe> ketQua = bookingService.layDanhSachGheConTrong("SC01");
        assertEquals(List.of("A2"), ketQua.stream().map(Ghe::getMaGhe).toList());
        verify(veRepository, times(1)).findAllBy(ArgumentMatchers.<Predicate<? super VeXemPhim>>any());
    }

    // ==================== 3. LỊCH SỬ ĐẶT VÉ ====================
    @Test @DisplayName("Lịch sử - lọc theo khách và sắp xếp mới nhất trước")
    void lichSu_LocVaSapXep() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"), kh2 = khach("KH02");
        HoaDon cu = don("HD01", kh, 5), moi = don("HD03", kh, 1), giua = don("HD04", kh, 3);
        locHoaDon(List.of(cu, don("HD02", kh2, 0), moi, giua));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(List.of(moi, giua, cu), bookingService.layLichSuDatVe("KH01"));
    }
    @Test @DisplayName("Lịch sử - không có đơn")
    void lichSu_Rong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        locHoaDon(List.of()); assertTrue(bookingService.layLichSuDatVe("KH01").isEmpty());
    }
    @Test @DisplayName("Lịch sử - mã khách null/rỗng")
    void lichSu_MaKhachSai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : Arrays.asList(null, "", " ")) assertThrows(IllegalArgumentException.class, () -> bookingService.layLichSuDatVe(ma));
    }
    @Test @DisplayName("Lịch sử - danh sách không thể sửa")
    void lichSu_KhongTheSua() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        HoaDon don = don("HD01", khach("KH01"), 1); locHoaDon(List.of(don));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(UnsupportedOperationException.class, () -> bookingService.layLichSuDatVe("KH01").add(don));
    }
    @Test @DisplayName("Lịch sử - bỏ qua hóa đơn có khách null (mock dữ liệu bất thường)")
    void lichSu_BoQuaKhachNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        HoaDon loi = mock(HoaDon.class); HoaDon dung = don("HD01", khach("KH01"), 1);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        locHoaDon(List.of(loi, dung)); assertEquals(List.of(dung), bookingService.layLichSuDatVe("KH01"));
    }
    @Test @DisplayName("Lịch sử - chỉ có một đơn")
    void lichSu_MotDon() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        HoaDon don = don("HD01", khach("KH01"), 1); locHoaDon(List.of(don));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(List.of(don), bookingService.layLichSuDatVe("KH01"));
    }

    // ==================== 4. CHI TIẾT ĐƠN ====================
    @Test @DisplayName("Chi tiết - đơn tồn tại")
    void chiTiet_TonTai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        HoaDon don = don("HD01", khach("KH01"), 1); when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertSame(don, bookingService.layChiTietDon("HD01"));
    }
    @Test @DisplayName("Chi tiết - đơn không tồn tại")
    void chiTiet_KhongTonTai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Mock findById("HD99") mặc định trả về Optional.empty().
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> bookingService.layChiTietDon("HD99"));
    }
    @Test @DisplayName("Chi tiết - mã đơn null/rỗng")
    void chiTiet_MaSai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : Arrays.asList(null, "", " ")) assertThrows(IllegalArgumentException.class, () -> bookingService.layChiTietDon(ma));
    }
    @Test
    @DisplayName("Snapshot - Tạo đơn trả dữ liệu hóa đơn và vé nhất quán")
    void taoDonDatVeSnapshot_DuLieuNhatQuan() throws Exception {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        timSuat(s);
        locVe(List.of());
        BookingSnapshot snapshot = bookingService.taoDonDatVeSnapshot(kh, "SC01", List.of("A1", "A2"));
        assertNotNull(snapshot);
        assertEquals("SC01", snapshot.maSuatChieu());
        assertEquals("KH01", snapshot.maKhachHang());
        assertEquals("CHUA_THANH_TOAN", snapshot.trangThai());
        assertEquals(2, snapshot.danhSachVe().size());
        assertEquals(0, snapshot.tongTien().compareTo(new BigDecimal("130000")));
        assertTrue(snapshot.danhSachVe().stream().allMatch(ve -> "DA_DAT".equals(ve.trangThai())));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.danhSachVe().clear());
        verify(veRepository, times(2)).save(anyString(), any(VeXemPhim.class));
        verify(hoaDonRepository).save(eq(snapshot.maDon()), any(HoaDon.class));
    }
    @Test
    @DisplayName("Snapshot - Chi tiết hóa đơn không thay đổi khi Model vé thay đổi")
    void layChiTietDonSnapshot_KhongBiAnhHuongBoiModel() throws Exception {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        HoaDon don = don("HD01", kh, 1);
        VeXemPhim ve = ve("V01", s, "A1", kh);
        don.themVe(ve);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        BookingSnapshot snapshot = bookingService.layChiTietDonSnapshot("HD01");
        ve.huyVe();
        assertEquals("DA_DAT", snapshot.danhSachVe().get(0).trangThai());
        assertEquals("CHUA_THANH_TOAN", snapshot.trangThai());
        assertEquals(0, snapshot.tongTien().compareTo(ve.getGiaVe()));
        assertTrue(ve.kiemTraVeDaHuy());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.danhSachVe().clear());
    }
    @Test
    @DisplayName("Snapshot - Lịch sử được sắp xếp từ mới đến cũ và chứa dữ liệu nhất quán")
    void layLichSuDatVeSnapshot_SapXepVaDuLieu() throws Exception {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        HoaDon donCu = don("HD01", kh, 5);
        HoaDon donMoi = don("HD02", kh, 1);
        donCu.themVe(ve("V01", s, "A1", kh));
        donMoi.themVe(ve("V02", s, "A2", kh));
        locHoaDon(List.of(donCu, donMoi));
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(donCu));
        when(hoaDonRepository.findById("HD02")).thenReturn(Optional.of(donMoi));
        List<BookingSnapshot> ketQua = bookingService.layLichSuDatVeSnapshot("KH01");
        assertEquals(2, ketQua.size());
        assertEquals(List.of("HD02", "HD01"), ketQua.stream().map(BookingSnapshot::maDon).toList());
        assertTrue(ketQua.stream().allMatch(snapshot -> snapshot.danhSachVe().size() == 1));
        assertThrows(UnsupportedOperationException.class, () -> ketQua.clear());
    }
    @Test
    @DisplayName("Snapshot - Sơ đồ ghế phản ánh đúng trạng thái và giá dự kiến")
    void laySoDoGheSnapshot_DungTrangThaiVaGia() throws Exception {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        VeXemPhim veDaDat = ve("V01", s, "A1", kh);
        timSuat(s);
        locVe(List.of(veDaDat));
        SeatAvailabilitySnapshot snapshot = bookingService.laySoDoGheSnapshot("SC01");
        assertEquals("SC01", snapshot.maSuatChieu());
        assertEquals(2, snapshot.danhSachGhe().size());
        SeatAvailabilitySnapshot.SeatSnapshot gheA1 = snapshot.danhSachGhe().stream().filter(ghe -> "A1".equals(ghe.soGhe())).findFirst().orElseThrow();
        SeatAvailabilitySnapshot.SeatSnapshot gheA2 = snapshot.danhSachGhe().stream().filter(ghe -> "A2".equals(ghe.soGhe())).findFirst().orElseThrow();
        assertEquals("DA_DAT", gheA1.trangThai());
        assertEquals("TRONG", gheA2.trangThai());
        assertEquals(0, gheA1.giaVeDuKien().compareTo(new BigDecimal("60000")));
        assertEquals(0, gheA2.giaVeDuKien().compareTo(new BigDecimal("70000")));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.danhSachGhe().clear());
    }

    // ==================== 5. HỦY ĐƠN ====================
    @Test @DisplayName("Hủy đơn - hai vé đang đặt chuyển sang đã hủy")
    void huyDon_ThanhCong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); SuatChieu s = suatCoGhe(); HoaDon don = don("HD01", kh, 1);
        VeXemPhim v1 = ve("V01", s, "A1", kh), v2 = ve("V02", s, "A2", kh); don.themVe(v1); don.themVe(v2);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        when(veRepository.existsById("V02")).thenReturn(true);
        bookingService.huyDonDatVe("HD01", kh);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(TrangThaiHoaDon.DA_HUY, don.getTrangThai());
        assertTrue(v1.kiemTraVeDaHuy()); assertTrue(v2.kiemTraVeDaHuy());
        verify(veRepository, times(2)).update(anyString(), any(VeXemPhim.class));
        verify(hoaDonRepository).update("HD01", don);
    }
    @Test @DisplayName("Hủy đơn - khách hàng null")
    void huyDon_KhachNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> bookingService.huyDonDatVe("HD01", null));
    }
    @Test @DisplayName("Hủy đơn - mã đơn null/rỗng")
    void huyDon_MaSai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : Arrays.asList(null, "", " ")) assertThrows(IllegalArgumentException.class, () -> bookingService.huyDonDatVe(ma, khach("KH01")));
    }
    @Test @DisplayName("Hủy đơn - không tìm thấy đơn")
    void huyDon_KhongCoDon() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Mock findById("HD99") mặc định trả về Optional.empty().
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> bookingService.huyDonDatVe("HD99", khach("KH01")));
    }
    @Test @DisplayName("Hủy đơn - khách không sở hữu đơn")
    void huyDon_SaiChu() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        HoaDon don = don("HD01", khach("KH02"), 1); when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.huyDonDatVe("HD01", khach("KH01")));
        verify(hoaDonRepository, never()).update(anyString(), any());
    }
    @Test @DisplayName("Hủy đơn - đã thanh toán")
    void huyDon_DaThanhToan() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); HoaDon don = don("HD01", kh, 1); don.capNhatTrangThai(TrangThaiHoaDon.DA_THANH_TOAN);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.huyDonDatVe("HD01", kh));
    }
    @Test @DisplayName("Hủy đơn - đã hủy trước đó")
    void huyDon_DaHuy() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); HoaDon don = don("HD01", kh, 1); don.capNhatTrangThai(TrangThaiHoaDon.DA_HUY);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> bookingService.huyDonDatVe("HD01", kh));
    }
    @Test @DisplayName("Hủy đơn - không có vé đang đặt")
    void huyDon_KhongCoVeDangDat() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); HoaDon don = don("HD01", kh, 1); when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        // Act: Gọi phương thức cần kiểm thử.
        bookingService.huyDonDatVe("HD01", kh);
        // Assert: Đối chiếu kết quả và tương tác Repository.
        verify(veRepository, never()).update(anyString(), any()); verify(hoaDonRepository).update("HD01", don);
    }

	@Test
	@DisplayName("Hủy đơn - chỉ cập nhật vé còn hiệu lực")
	void huyDon_HonHopVe() throws Exception {
	    // Arrange
	    KhachHang kh = khach("KH01");
	    SuatChieu s = suatCoGhe();
	    HoaDon don = don("HD01", kh, 1);
	
	    VeXemPhim v1 = ve("V01", s, "A1", kh);
	    VeXemPhim v2 = ve("V02", s, "A2", kh);
	    don.themVe(v1);
	    don.themVe(v2);
	    v2.huyVe();
	
	    when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
	    when(hoaDonRepository.existsById("HD01")).thenReturn(true);
	    when(veRepository.existsById("V01")).thenReturn(true);
	
	    // Act
	    bookingService.huyDonDatVe("HD01", kh);
	    // Assert
	    verify(veRepository).update("V01", v1);
	    verify(veRepository, never()).update(eq("V02"), any());
	}

    @Test @DisplayName("Hủy đơn - lỗi cập nhật vé, trạng thái trong bộ nhớ đã đổi")
    void huyDon_LoiUpdateVe() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); SuatChieu s = suatCoGhe(); HoaDon don = don("HD01", kh, 1);
        VeXemPhim v = ve("V01", s, "A1", kh); don.themVe(v);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        doThrow(new EntityNotFoundException("loi")).when(veRepository).update("V01", v);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> bookingService.huyDonDatVe("HD01", kh));
        assertTrue(v.kiemTraVeDaDat()); 
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN, don.getTrangThai());
        verify(hoaDonRepository, never()).update(anyString(), any());
        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }
    @Test @DisplayName("Hủy đơn - lỗi cập nhật hóa đơn, trạng thái trong bộ nhớ đã đổi")
    void huyDon_LoiUpdateHoaDon() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); SuatChieu s = suatCoGhe(); HoaDon don = don("HD01", kh, 1);
        VeXemPhim v = ve("V01", s, "A1", kh); don.themVe(v);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        doThrow(new EntityNotFoundException("loi")).when(hoaDonRepository).update("HD01", don);
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> bookingService.huyDonDatVe("HD01", kh));
        assertTrue(v.kiemTraVeDaDat());
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN, don.getTrangThai());
        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }
    @Test
    @DisplayName("Hủy đơn - lỗi cập nhật vé thứ hai phải khôi phục các vé đã đổi")
    void huyDon_LoiUpdateVeThuHaiRollback() throws Exception {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        HoaDon don = don("HD01", kh, 1);
        VeXemPhim ve1 = ve("V01", s, "A1", kh);
        VeXemPhim ve2 = ve("V02", s, "A2", kh);
        don.themVe(ve1);
        don.themVe(ve2);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        when(veRepository.existsById("V02")).thenReturn(true);
        lenient().doThrow(new IllegalStateException("Lỗi cập nhật vé thứ hai")).doNothing().when(veRepository).update("V02", ve2);
        assertThrows(IllegalStateException.class, () -> bookingService.huyDonDatVe("HD01", kh));
        assertTrue(ve1.kiemTraVeDaDat());
        assertTrue(ve2.kiemTraVeDaDat());
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN, don.getTrangThai());
        verify(veRepository, times(2)).update("V01", ve1);
        verify(veRepository, times(2)).update("V02", ve2);
        verify(hoaDonRepository, never()).update(anyString(), any());
        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }

    @Test
    @DisplayName("Rollback lỗi - giữ ngoại lệ gốc và lưu lỗi hoàn tác trong suppressed")
    void huyDon_RollbackThatBaiGiuNgoaiLeGoc() throws Exception {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        HoaDon don = don("HD01", kh, 1);
        VeXemPhim ve = ve("V01", s, "A1", kh);
        don.themVe(ve);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        doThrow(new IllegalStateException("Lỗi gốc khi cập nhật vé")).doThrow(new IllegalStateException("Lỗi khi rollback vé")).when(veRepository).update("V01", ve);
        IllegalStateException loi = assertThrows(IllegalStateException.class, () -> bookingService.huyDonDatVe("HD01", kh));
        assertEquals("Lỗi gốc khi cập nhật vé", loi.getMessage());
        assertEquals(1, loi.getSuppressed().length);
        assertEquals("Lỗi khi rollback vé", loi.getSuppressed()[0].getMessage());
        assertTrue(ve.kiemTraVeDaDat());
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN, don.getTrangThai());
        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }
 // ==================== 5A. PHÁT SỰ KIỆN HỦY ====================
    @Test @DisplayName("Hủy đơn thành công - phát một sự kiện HUY_VE")
    void huyDon_ThanhCongPhatSuKien() throws Exception {
        KhachHang kh = khach("KH01"); SuatChieu s = suatCoGhe(); HoaDon don = don("HD01", kh, 1);
        don.themVe(ve("V01", s, "A1", kh)); don.themVe(ve("V02", s, "A2", kh));
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        when(veRepository.existsById("V02")).thenReturn(true);

        bookingService.huyDonDatVe("HD01", kh);

        ArgumentCaptor<BookingEvent> captor = ArgumentCaptor.forClass(BookingEvent.class);
        verify(eventPublisher, times(1)).phatSuKien(captor.capture());
        assertEquals(NotificationType.HUY_VE, captor.getValue().getLoaiSuKien());
        assertEquals("HD01", captor.getValue().getMaHoaDon());
        assertEquals(kh.getEmail(), captor.getValue().getEmailNguoiNhan());
    }

    @Test @DisplayName("Hủy đơn thất bại - không phát sự kiện")
    void huyDon_ThatBaiKhongPhatSuKien() throws Exception {
        HoaDon don = don("HD01", khach("KH02"), 1);
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));

        assertThrows(BookingNotAllowedException.class,
                () -> bookingService.huyDonDatVe("HD01", khach("KH01")));

        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }

    @Test
    @DisplayName("Publisher ném lỗi - hủy đơn vẫn thành công")
    void huyDon_PublisherLoiVanThanhCong() throws Exception {
        // Arrange
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        HoaDon don = don("HD01", kh, 1);

        don.themVe(ve("V01", s, "A1", kh));

        when(hoaDonRepository.findById("HD01"))
                .thenReturn(Optional.of(don));

        when(hoaDonRepository.existsById("HD01"))
                .thenReturn(true);

        when(veRepository.existsById("V01"))
                .thenReturn(true);

        doThrow(new IllegalStateException("Publisher lỗi"))
                .when(eventPublisher)
                .phatSuKien(any(BookingEvent.class));

        // Act
        assertDoesNotThrow(
                () -> bookingService.huyDonDatVe("HD01", kh)
        );

        // Assert
        assertEquals(
                TrangThaiHoaDon.DA_HUY,
                don.getTrangThai()
        );

        assertTrue(don.getDanhSachVe().get(0).kiemTraVeDaHuy());

        verify(eventPublisher, times(1))
                .phatSuKien(any(BookingEvent.class));
    }

    // ==================== 6. HỦY VÉ ====================
    @Test @DisplayName("Hủy một vé thành công - phát sự kiện HUY_VE, hóa đơn còn vé nên chưa hủy")
    void huyVe_ThanhCongPhatSuKien() throws Exception {
        KhachHang kh = khach("KH01"); SuatChieu s = suatCoGhe(); HoaDon don = don("HD01", kh, 1);
        VeXemPhim v1 = ve("V01", s, "A1", kh), v2 = ve("V02", s, "A2", kh);
        don.themVe(v1); don.themVe(v2);
        when(veRepository.findById("V01")).thenReturn(Optional.of(v1));
        locHoaDon(List.of(don));
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        bookingService.huyVe("V01", kh);
        assertTrue(v1.kiemTraVeDaHuy());
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN, don.getTrangThai());
        ArgumentCaptor<BookingEvent> captor = ArgumentCaptor.forClass(BookingEvent.class);
        verify(eventPublisher, times(1)).phatSuKien(captor.capture());
        assertEquals(NotificationType.HUY_VE, captor.getValue().getLoaiSuKien());
        assertEquals("HD01", captor.getValue().getMaHoaDon());
    }

    @Test @DisplayName("Hủy vé của người khác - không phát sự kiện")
    void huyVe_ThatBaiKhongPhatSuKien() throws Exception {
        KhachHang chu = khach("KH02"); SuatChieu s = suatCoGhe(); HoaDon don = don("HD01", chu, 1);
        VeXemPhim v = ve("V01", s, "A1", chu); don.themVe(v);
        when(veRepository.findById("V01")).thenReturn(Optional.of(v));
        locHoaDon(List.of(don));
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        assertThrows(BookingNotAllowedException.class,
                () -> bookingService.huyVe("V01", khach("KH01")));
        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }
    @Test
    @DisplayName("Hủy vé - lỗi cập nhật vé phải khôi phục trạng thái")
    void huyVe_LoiUpdateVeRollback() throws Exception {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        HoaDon don = don("HD01", kh, 1);
        VeXemPhim ve = ve("V01", s, "A1", kh);
        don.themVe(ve);
        when(veRepository.findById("V01")).thenReturn(Optional.of(ve));
        locHoaDon(List.of(don));
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        doThrow(new EntityNotFoundException("Lỗi cập nhật vé")).when(veRepository).update("V01", ve);
        assertThrows(EntityNotFoundException.class, () -> bookingService.huyVe("V01", kh));
        assertTrue(ve.kiemTraVeDaDat());
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN, don.getTrangThai());
        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }
    @Test
    @DisplayName("Hủy vé cuối cùng - lỗi cập nhật hóa đơn phải khôi phục cả vé và hóa đơn")
    void huyVe_LoiUpdateHoaDonRollback() throws Exception {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        HoaDon don = don("HD01", kh, 1);
        VeXemPhim ve = ve("V01", s, "A1", kh);
        don.themVe(ve);
        when(veRepository.findById("V01")).thenReturn(Optional.of(ve));
        locHoaDon(List.of(don));
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        doThrow(new EntityNotFoundException("Lỗi cập nhật hóa đơn")).when(hoaDonRepository).update("HD01", don);
        assertThrows(EntityNotFoundException.class, () -> bookingService.huyVe("V01", kh));
        assertTrue(ve.kiemTraVeDaDat());
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN, don.getTrangThai());
        verify(eventPublisher, never()).phatSuKien(any(BookingEvent.class));
    }
    @Test
    @DisplayName("Publisher ném lỗi - hủy vé vẫn thành công")
    void huyVe_PublisherLoiVanThanhCong() throws Exception {
        // Arrange
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        HoaDon don = don("HD01", kh, 1);

        VeXemPhim v1 = ve("V01", s, "A1", kh);
        VeXemPhim v2 = ve("V02", s, "A2", kh);

        don.themVe(v1);
        don.themVe(v2);

        when(veRepository.findById("V01")).thenReturn(Optional.of(v1));
        locHoaDon(List.of(don));
        when(hoaDonRepository.findById("HD01")).thenReturn(Optional.of(don));
        when(hoaDonRepository.existsById("HD01")).thenReturn(true);
        when(veRepository.existsById("V01")).thenReturn(true);
        doThrow(new IllegalStateException("Publisher lỗi")).when(eventPublisher).phatSuKien(any(BookingEvent.class));

        // Act
        assertDoesNotThrow(() -> bookingService.huyVe("V01", kh));

        // Assert
        assertTrue(v1.kiemTraVeDaHuy());
        assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN,don.getTrangThai());
        verify(veRepository).update("V01", v1);
        verify(hoaDonRepository).update("HD01", don);
        verify(eventPublisher, times(1)).phatSuKien(any(BookingEvent.class));
    }
    @Test
    @DisplayName("Số lượng stripe hóa đơn được giới hạn cố định")
    void soLuongStripeHoaDonDuocGioiHan() {
        assertEquals(128, BookingService.getSoLuongStripeHoaDon());
    }
    @Test
    @DisplayName("Rollback token chỉ được sử dụng một lần")
    void rollbackToken_ChiSuDungMotLan() {

        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();

        VeXemPhim ve = ve("V01", s, "A1", kh);

        VeXemPhim.RollbackToken token =
            ve.huyVeVaTaoRollbackToken();

        assertTrue(ve.kiemTraVeDaHuy());

        ve.khoiPhucTrangThaiSauRollback(token);

        assertTrue(ve.kiemTraVeDaDat());

        assertThrows(
            IllegalStateException.class,
            () -> ve.khoiPhucTrangThaiSauRollback(token)
        );
    }

    @Test
    @DisplayName("Không thể sử dụng token của vé khác")
    void rollbackToken_KhongDungChoVeKhac() {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        VeXemPhim ve1 = ve("V01", s, "A1", kh);
        VeXemPhim ve2 = ve("V02", s, "A2", kh);
        VeXemPhim.RollbackToken token = ve1.huyVeVaTaoRollbackToken();
        assertThrows(IllegalArgumentException.class,() -> ve2.khoiPhucTrangThaiSauRollback(token));
        assertTrue(ve1.kiemTraVeDaHuy());
        assertTrue(ve2.kiemTraVeDaDat());
    }
    @Test
    @DisplayName("Vé đã hủy từ trước không thể tạo token rollback")
    void rollbackToken_KhongTaoDuocTuVeDaHuy() {
        KhachHang kh = khach("KH01");
        SuatChieu s = suatCoGhe();
        VeXemPhim ve = ve("V01", s, "A1", kh);
        ve.huyVe();
        assertThrows( IllegalStateException.class, ve::huyVeVaTaoRollbackToken );
        assertTrue(ve.kiemTraVeDaHuy());
    }
}
