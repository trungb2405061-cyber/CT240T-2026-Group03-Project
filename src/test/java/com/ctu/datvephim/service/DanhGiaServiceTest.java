package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ctu.datvephim.exception.*;
import com.ctu.datvephim.model.*;
import com.ctu.datvephim.repository.IGenericRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("DanhGiaService Unit Test")
class DanhGiaServiceTest {
	@Mock
	private IGenericRepository<DanhGiaPhim, String> danhGiaRepository;
	@Mock
	private IGenericRepository<Phim, String> phimRepository;
	@Mock
	private IGenericRepository<VeXemPhim, String> veRepository;
	private DanhGiaService danhGiaService;

	@BeforeEach
	void setUp() {
	    danhGiaService = new DanhGiaService(danhGiaRepository, phimRepository, veRepository);
	    // Khách hàng đã xem phim P001.
	    KhachHang khachDaXem = khach("KH01");
	    Phim phimDaXem = mock(Phim.class);
	    lenient().when(phimDaXem.getMaPhim()).thenReturn("P001");
	    // Suất chiếu đã kết thúc trong quá khứ.
	    SuatChieu suatDaKetThuc = mock(SuatChieu.class);
	    lenient().when(suatDaKetThuc.getPhim()).thenReturn(phimDaXem);
	    lenient().when(suatDaKetThuc.getTrangThai()).thenReturn(TrangThaiSuatChieu.DA_KET_THUC);
	    lenient().when(suatDaKetThuc.getThoiGianKetThuc()).thenReturn(LocalDateTime.now().minusDays(1));
	    // Vé thuộc khách hàng, đúng phim và chưa bị hủy.
	    VeXemPhim veHopLe = mock(VeXemPhim.class);
	    lenient().when(veHopLe.getKhachHang()).thenReturn(khachDaXem);
	    lenient().when(veHopLe.getSuatChieu()).thenReturn(suatDaKetThuc);
	    lenient().when(veHopLe.getTrangThai()).thenReturn(TrangThaiVe.DA_DAT);
	    // Mô phỏng Repository lọc vé theo Predicate thực tế.
	    lenient().when(veRepository.findAllBy(
	        ArgumentMatchers.<Predicate<? super VeXemPhim>>any())).thenAnswer(invocation -> {

	        Predicate<? super VeXemPhim> dieuKien = invocation.getArgument(0);
	        return dieuKien.test(veHopLe) ? List.of(veHopLe) : List.of();
	    });
	}

    // ==================== PHƯƠNG THỨC HỖ TRỢ ====================
    private KhachHang khach(String id) {
        return new KhachHang(id, "hash", TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van A", "a@example.com", "0901234567", LocalDate.of(2000, 1, 1), "CT", "Nam");
    }
    private Phim phim(String id) {
        return new Phim(id, "Phim A", LocalDate.of(2025, 1, 1), 120, "Dao dien", "VN", "", null, List.of(), List.of(), true);
    }
    private DanhGiaPhim danhGia(String id, KhachHang kh, Phim phim, int diem, int ngayTruoc) {
        return new DanhGiaPhim(id, kh, phim, diem, "Hay", LocalDateTime.now().minusDays(ngayTruoc));
    }
    private void timPhim(Phim p) { when(phimRepository.findById(p.getMaPhim())).thenReturn(Optional.of(p)); }
    private void locDanhGia(List<DanhGiaPhim> duLieu) {
        when(danhGiaRepository.findAllBy(ArgumentMatchers.<Predicate<? super DanhGiaPhim>>any()))
            .thenAnswer(i -> duLieu.stream().filter(i.<Predicate<? super DanhGiaPhim>>getArgument(0)).collect(Collectors.toList()));
    }
    // Dùng danh sách có thể thay đổi để sau save() đánh giá mới tham gia tính thống kê.
    private List<DanhGiaPhim> khoDanhGia(List<DanhGiaPhim> banDau) throws Exception {
        List<DanhGiaPhim> kho = new ArrayList<>(banDau);
        locDanhGia(kho);
        doAnswer(i -> { kho.add(i.getArgument(1)); return null; })
            .when(danhGiaRepository).save(anyString(), any(DanhGiaPhim.class));
        return kho;
    }
    private void khongLuu() throws Exception {
        verify(danhGiaRepository, never()).save(anyString(), any());
        verify(danhGiaRepository, never()).update(anyString(), any());
        verify(phimRepository, never()).update(anyString(), any());
    }

    // ==================== 0. CONSTRUCTOR ====================
    @Test @DisplayName("Constructor - hai Repository hợp lệ")
    void constructor_HopLe() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertNotNull(new DanhGiaService(danhGiaRepository, phimRepository, veRepository));
    }
    @Test @DisplayName("Constructor - Repository đánh giá null")
    void constructor_DanhGiaNull() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> new DanhGiaService(null, phimRepository, veRepository));
    }
    @Test @DisplayName("Constructor - Repository phim null")
    void constructor_PhimNull() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> new DanhGiaService(danhGiaRepository, null, veRepository));
    }
    @Test @DisplayName("Constructor - cả hai Repository null")
    void constructor_CaHaiNull() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> new DanhGiaService(null, null, veRepository));
    }
    @Test
    void constructor_VeRepositoryNull() {
        assertThrows(NullPointerException.class, () -> new DanhGiaService(danhGiaRepository, phimRepository, null));
    }

    // ==================== 1. GỬI ĐÁNH GIÁ ====================
    @Test @DisplayName("Gửi đánh giá thành công, cập nhật thống kê phim")
    void gui_ThanhCong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); Phim p = phim("P001"); timPhim(p); khoDanhGia(List.of());
        DanhGiaPhim dg = danhGiaService.guiDanhGia(kh, "P001", 5, "  Hay  ");
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertSame(kh, dg.getKhachHang()); assertSame(p, dg.getPhim());
        assertEquals(5, dg.getDiem()); assertEquals("Hay", dg.getNoiDung());
        assertEquals(5.0, p.getXepHang(), 0.0001); assertEquals(1, p.getSoLuongDanhGia());
        verify(danhGiaRepository).save(eq(dg.getMaDanhGia()), same(dg));
        verify(phimRepository).update("P001", p);
    }
    @Test @DisplayName("Gửi đánh giá - khách hàng null")
    void gui_KhachNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> danhGiaService.guiDanhGia(null, "P001", 5, "Hay")); khongLuu();
    }
    @Test @DisplayName("Gửi đánh giá - tài khoản không hoạt động")
    void gui_TaiKhoanKhoa() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); kh.khoaTaiKhoan();
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> danhGiaService.guiDanhGia(kh, "P001", 5, "Hay")); khongLuu();
    }
    @Test @DisplayName("Gửi đánh giá - mã phim null")
    void gui_MaPhimNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), null, 5, "Hay")); khongLuu();
    }
    @Test @DisplayName("Gửi đánh giá - mã phim rỗng/toàn khoảng trắng")
    void gui_MaPhimRong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : List.of("", "   ")) assertThrows(IllegalArgumentException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), ma, 5, "Hay"));
        khongLuu();
    }
    @Test @DisplayName("Gửi đánh giá - phim không tồn tại")
    void gui_PhimKhongTonTai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Mock findById("P999") mặc định trả về Optional.empty().
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P999", 5, "Hay")); khongLuu();
    }
    @Test @DisplayName("Gửi đánh giá - khách đã đánh giá phim")
    void gui_DaDanhGia() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); locDanhGia(List.of(danhGia("DG01", khach("KH01"), p, 4, 1)));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(DuplicateKeyException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P001", 5, "Hay")); khongLuu();
    }
    @Test @DisplayName("Gửi đánh giá - điểm nhỏ hơn 1")
    void gui_DiemNhoHonMot() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); locDanhGia(List.of());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P001", 0, "Hay")); khongLuu();
    }
    @Test @DisplayName("Gửi đánh giá - điểm lớn hơn 5")
    void gui_DiemLonHonNam() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); locDanhGia(List.of());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P001", 6, "Hay")); khongLuu();
    }
    @Test @DisplayName("Gửi đánh giá - điểm biên dưới 1")
    void gui_DiemMot() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); khoDanhGia(List.of());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(1, danhGiaService.guiDanhGia(khach("KH01"), "P001", 1, "Hay").getDiem());
        assertEquals(1.0, p.getXepHang(), 0.0001);
    }
    @Test @DisplayName("Gửi đánh giá - điểm biên trên 5")
    void gui_DiemNam() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); khoDanhGia(List.of());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(5, danhGiaService.guiDanhGia(khach("KH01"), "P001", 5, "Hay").getDiem());
    }
    @Test @DisplayName("Gửi đánh giá - nội dung rỗng")
    void gui_NoiDungRong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); khoDanhGia(List.of());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals("", danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "").getNoiDung());
    }
    @Test @DisplayName("Gửi đánh giá - nội dung null được chuẩn hóa thành rỗng")
    void gui_NoiDungNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); khoDanhGia(List.of());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals("", danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, null).getNoiDung());
    }
    @Test @DisplayName("Gửi đánh giá - đánh giá của phim khác không trùng")
    void gui_KhacPhim() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"), p2 = phim("P002"); timPhim(p);
        khoDanhGia(List.of(danhGia("DG02", khach("KH01"), p2, 3, 1)));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertNotNull(danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "Hay"));
        assertEquals(1, p.getSoLuongDanhGia());
    }
    @Test @DisplayName("Gửi đánh giá - đánh giá của khách khác không trùng")
    void gui_KhacKhach() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p);
        khoDanhGia(List.of(danhGia("DG02", khach("KH02"), p, 3, 1)));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertNotNull(danhGiaService.guiDanhGia(khach("KH01"), "P001", 5, "Hay"));
        assertEquals(2, p.getSoLuongDanhGia()); assertEquals(4.0, p.getXepHang(), 0.0001);
    }
    @Test @DisplayName("Gửi đánh giá - bỏ qua dữ liệu đánh giá có phim hoặc khách null")
    void gui_DanhGiaThieuLienKet() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p);
        DanhGiaPhim saiPhim = mock(DanhGiaPhim.class), saiKhach = mock(DanhGiaPhim.class);
        when(saiKhach.getPhim()).thenReturn(p);
        // Các bản ghi bất thường chỉ dùng khi kiểm tra trùng; không đưa vào thống kê.
        when(danhGiaRepository.findAllBy(ArgumentMatchers.<Predicate<? super DanhGiaPhim>>any()))
            .thenAnswer(i -> {
                Predicate<? super DanhGiaPhim> dk = i.getArgument(0);
                List<DanhGiaPhim> duLieu = new ArrayList<>();
                if (dk.test(saiPhim)) duLieu.add(saiPhim);
                if (dk.test(saiKhach)) duLieu.add(saiKhach);
                return duLieu;
            });
        // Gửi đánh giá thành công nhưng thống kê trên kho giả không lưu mới sẽ bằng 0.
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertNotNull(danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "Hay"));
        verify(danhGiaRepository).save(anyString(), any(DanhGiaPhim.class));
    }
    @Test @DisplayName("Gửi đánh giá - lỗi cập nhật thống kê, yêu cầu xóa đánh giá vừa lưu")
    void gui_LoiCapNhatThongKe() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); khoDanhGia(List.of());
        doThrow(new EntityNotFoundException("loi")).when(phimRepository).update(eq("P001"), same(p));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "Hay"));
        verify(danhGiaRepository).deleteById(anyString());
    }
    @Test @DisplayName("Gửi đánh giá - lỗi lưu đánh giá, không gọi xóa bù")
    void gui_LoiLuuDanhGia() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); locDanhGia(List.of());
        doThrow(new DuplicateKeyException("trung")).when(danhGiaRepository).save(anyString(), any(DanhGiaPhim.class));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(DuplicateKeyException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "Hay"));
        verify(danhGiaRepository, never()).deleteById(anyString()); verify(phimRepository, never()).update(anyString(), any());
    }
    @Test
    @DisplayName("Lỗi xóa bù được ghi nhận trong suppressed exception")
    void gui_LoiXoaBu() throws Exception {
        Phim p = phim("P001");
        timPhim(p);
        khoDanhGia(List.of());
        doThrow(new IllegalStateException("loi thong ke")).when(phimRepository).update(eq("P001"), same(p));
        when(danhGiaRepository.deleteById(anyString())).thenThrow(new IllegalArgumentException("loi xoa bu"));
        IllegalStateException e = assertThrows(
            IllegalStateException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "Hay")
        );
        assertEquals("loi thong ke", e.getMessage());
        assertEquals(1, e.getSuppressed().length);
        assertInstanceOf(IllegalArgumentException.class, e.getSuppressed()[0]);
        assertEquals("loi xoa bu", e.getSuppressed()[0].getMessage());
    }
    

	@Test
	@DisplayName("Không cho đánh giá khi khách hàng chưa có vé")
	void gui_ChuaCoVe_KhongDuocDanhGia() throws Exception {
	
	    Phim p = phim("P001");
	    timPhim(p);
	
	    // Giả lập Repository không tìm thấy vé hợp lệ.
	    // doReturn tránh kích hoạt Answer đã tạo trong setUp().
	    doReturn(List.of())
	        .when(veRepository)
	        .findAllBy(
	            ArgumentMatchers.<Predicate<? super VeXemPhim>>any()
	        );
	
	    assertThrows(
	        BookingNotAllowedException.class,
	        () -> danhGiaService.guiDanhGia(
	            khach("KH01"), "P001", 5, "Hay"
	        )
	    );
	
	    verify(danhGiaRepository, never())
	        .save(anyString(), any(DanhGiaPhim.class));
	}


    // ==================== 2. CẬP NHẬT ĐÁNH GIÁ ====================
    @Test @DisplayName("Cập nhật đánh giá hợp lệ và tính lại thống kê")
    void capNhat_ThanhCong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); Phim p = phim("P001"); DanhGiaPhim dg = danhGia("DG01", kh, p, 2, 1);
        when(danhGiaRepository.findById("DG01")).thenReturn(Optional.of(dg)); locDanhGia(List.of(dg));
        danhGiaService.capNhatDanhGia("DG01", kh, 4, "  Tot  ");
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(4, dg.getDiem()); assertEquals("Tot", dg.getNoiDung());
        assertEquals(4.0, p.getXepHang(), 0.0001); assertEquals(1, p.getSoLuongDanhGia());
        verify(danhGiaRepository).update("DG01", dg); verify(phimRepository).update("P001", p);
    }
    @Test @DisplayName("Cập nhật - khách hàng null")
    void capNhat_KhachNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(NullPointerException.class, () -> danhGiaService.capNhatDanhGia("DG01", null, 4, "Tot")); khongLuu();
    }
    @Test @DisplayName("Cập nhật - tài khoản bị khóa")
    void capNhat_KhachKhoa() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); kh.khoaTaiKhoan();
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> danhGiaService.capNhatDanhGia("DG01", kh, 4, "Tot")); khongLuu();
    }
    @Test @DisplayName("Cập nhật - mã đánh giá null")
    void capNhat_MaNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> danhGiaService.capNhatDanhGia(null, khach("KH01"), 4, "Tot")); khongLuu();
    }
    @Test @DisplayName("Cập nhật - mã đánh giá rỗng/toàn khoảng trắng")
    void capNhat_MaRong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : List.of("", "  ")) assertThrows(IllegalArgumentException.class, () -> danhGiaService.capNhatDanhGia(ma, khach("KH01"), 4, "Tot"));
        khongLuu();
    }
    @Test @DisplayName("Cập nhật - đánh giá không tồn tại")
    void capNhat_KhongTonTai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Mock findById("DG99") mặc định trả về Optional.empty().
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> danhGiaService.capNhatDanhGia("DG99", khach("KH01"), 4, "Tot")); khongLuu();
    }
    @Test @DisplayName("Cập nhật - không phải chủ đánh giá")
    void capNhat_SaiChu() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        DanhGiaPhim dg = danhGia("DG01", khach("KH02"), phim("P001"), 3, 1);
        when(danhGiaRepository.findById("DG01")).thenReturn(Optional.of(dg));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> danhGiaService.capNhatDanhGia("DG01", khach("KH01"), 4, "Tot")); khongLuu();
    }
    @Test @DisplayName("Cập nhật - đánh giá có khách hàng null (mock dữ liệu bất thường)")
    void capNhat_ChuNull() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        DanhGiaPhim dg = mock(DanhGiaPhim.class); when(danhGiaRepository.findById("DG01")).thenReturn(Optional.of(dg));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(BookingNotAllowedException.class, () -> danhGiaService.capNhatDanhGia("DG01", khach("KH01"), 4, "Tot")); khongLuu();
    }
    @Test @DisplayName("Cập nhật - điểm không hợp lệ không làm thay đổi dữ liệu")
    void capNhat_DiemSai() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); DanhGiaPhim dg = danhGia("DG01", kh, phim("P001"), 3, 1);
        when(danhGiaRepository.findById("DG01")).thenReturn(Optional.of(dg));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (int diem : List.of(0, 6)) assertThrows(IllegalArgumentException.class, () -> danhGiaService.capNhatDanhGia("DG01", kh, diem, "Moi"));
        assertEquals(3, dg.getDiem()); assertEquals("Hay", dg.getNoiDung());
        verify(danhGiaRepository, never()).update(anyString(), any());
    }
    @Test @DisplayName("Cập nhật - điểm biên 1 và 5 hợp lệ")
    void capNhat_DiemBien() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); Phim p = phim("P001"); DanhGiaPhim dg = danhGia("DG01", kh, p, 3, 1);
        when(danhGiaRepository.findById("DG01")).thenReturn(Optional.of(dg)); locDanhGia(List.of(dg));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        danhGiaService.capNhatDanhGia("DG01", kh, 1, "Mot"); assertEquals(1, dg.getDiem());
        danhGiaService.capNhatDanhGia("DG01", kh, 5, "Nam"); assertEquals(5, dg.getDiem());
        verify(phimRepository, times(2)).update("P001", p);
    }

	@Test
	@DisplayName("Lỗi cập nhật Repository đánh giá phải hoàn tác dữ liệu")
	void capNhat_LoiUpdateDanhGia() throws Exception {
	
	    KhachHang kh = khach("KH01");
	
	    DanhGiaPhim dg = danhGia(
	        "DG01", kh, phim("P001"), 2, 1
	    );
	
	    when(danhGiaRepository.findById("DG01"))
	        .thenReturn(Optional.of(dg));
	
	    // Giả lập Repository cập nhật thất bại.
	    doThrow(new EntityNotFoundException("loi"))
	        .when(danhGiaRepository)
	        .update("DG01", dg);
	
	    EntityNotFoundException e = assertThrows(
	        EntityNotFoundException.class,
	        () -> danhGiaService.capNhatDanhGia(
	            "DG01", kh, 4, "Moi"
	        )
	    );
	
	    assertEquals("loi", e.getMessage());
	
	    // Đối tượng được khôi phục về trạng thái ban đầu.
	    assertEquals(2, dg.getDiem());
	    assertEquals("Hay", dg.getNoiDung());
	
	    // Một lần cập nhật mới và một lần thử hoàn tác.
	    verify(danhGiaRepository, times(2))
	        .update("DG01", dg);
	
	    verify(phimRepository, never())
	        .update(anyString(), any());
	}


	@Test
	@DisplayName("Lỗi cập nhật phim phải khôi phục đánh giá cũ")
	void capNhat_LoiUpdatePhim() throws Exception {
	
	    KhachHang kh = khach("KH01");
	    Phim p = phim("P001");
	
	    DanhGiaPhim dg = danhGia(
	        "DG01", kh, p, 2, 1
	    );
	
	    when(danhGiaRepository.findById("DG01"))
	        .thenReturn(Optional.of(dg));
	
	    locDanhGia(List.of(dg));
	
	    // Giả lập lỗi khi cập nhật thống kê phim.
	    doThrow(new EntityNotFoundException("loi"))
	        .when(phimRepository)
	        .update("P001", p);
	
	    assertThrows(
	        EntityNotFoundException.class,
	        () -> danhGiaService.capNhatDanhGia(
	            "DG01", kh, 4, "Moi"
	        )
	    );
	
	    // Đánh giá được khôi phục sau khi cập nhật phim thất bại.
	    assertEquals(2, dg.getDiem());
	    assertEquals("Hay", dg.getNoiDung());
	
	    // Cập nhật đánh giá, sau đó cập nhật lại để hoàn tác.
	    verify(danhGiaRepository, times(2))
	        .update("DG01", dg);
	
	    verify(phimRepository)
	        .update("P001", p);
	}

	@Test
	@DisplayName("Cập nhật đánh giá thiếu phim phải bị từ chối")
	void capNhat_PhimNull() throws Exception {
	
	    KhachHang kh = khach("KH01");
	
	    DanhGiaPhim dg = mock(DanhGiaPhim.class);
	
	    when(dg.getKhachHang())
	        .thenReturn(kh);
	
	    when(danhGiaRepository.findById("DG01"))
	        .thenReturn(Optional.of(dg));
	
	    assertThrows(
	        NullPointerException.class,
	        () -> danhGiaService.capNhatDanhGia(
	            "DG01", kh, 4, "Moi"
	        )
	    );
	
	    // Không cập nhật dữ liệu khi thông tin phim bị thiếu.
	    verify(danhGiaRepository, never())
	        .update(anyString(), any());
	
	    verify(phimRepository, never())
	        .update(anyString(), any());
	}


    // ==================== 3. LẤY ĐÁNH GIÁ THEO PHIM ====================
    @Test @DisplayName("Lấy đánh giá - lọc đúng phim và sắp xếp mới nhất trước")
    void layTheoPhim_LocSapXep() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"), p2 = phim("P002"); timPhim(p);
        DanhGiaPhim cu = danhGia("DG01", khach("KH01"), p, 3, 5);
        DanhGiaPhim moi = danhGia("DG02", khach("KH02"), p, 5, 1);
        locDanhGia(List.of(cu, danhGia("DG03", khach("KH03"), p2, 2, 0), moi));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(List.of(moi, cu), danhGiaService.layDanhGiaTheoPhim("P001"));
    }
    @Test @DisplayName("Lấy đánh giá - không có đánh giá")
    void layTheoPhim_Rong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); locDanhGia(List.of());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertTrue(danhGiaService.layDanhGiaTheoPhim("P001").isEmpty());
    }
    @Test @DisplayName("Lấy đánh giá - mã phim null")
    void layTheoPhim_MaNull() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> danhGiaService.layDanhGiaTheoPhim(null));
    }
    @Test @DisplayName("Lấy đánh giá - mã phim rỗng/toàn khoảng trắng")
    void layTheoPhim_MaRong() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : List.of("", "  ")) assertThrows(IllegalArgumentException.class, () -> danhGiaService.layDanhGiaTheoPhim(ma));
    }
    @Test @DisplayName("Lấy đánh giá - phim không tồn tại")
    void layTheoPhim_KhongCoPhim() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Mock findById("P999") mặc định trả về Optional.empty().
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> danhGiaService.layDanhGiaTheoPhim("P999"));
    }
    @Test @DisplayName("Lấy đánh giá - danh sách kết quả không thể sửa")
    void layTheoPhim_KhongTheSua() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); locDanhGia(List.of(danhGia("DG01", khach("KH01"), p, 3, 1)));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(UnsupportedOperationException.class, () -> danhGiaService.layDanhGiaTheoPhim("P001").clear());
    }
    @Test @DisplayName("Lấy đánh giá - loại đánh giá phim khác hoặc phim null")
    void layTheoPhim_BoQuaSaiPhim() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"), p2 = phim("P002"); timPhim(p);
        DanhGiaPhim dung = danhGia("DG01", khach("KH01"), p, 4, 1);
        DanhGiaPhim thieuPhim = mock(DanhGiaPhim.class);
        locDanhGia(List.of(dung, danhGia("DG02", khach("KH02"), p2, 3, 1), thieuPhim));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(List.of(dung), danhGiaService.layDanhGiaTheoPhim("P001"));
    }
    @Test @DisplayName("Lấy đánh giá - hai đánh giá cùng thời điểm")
    void layTheoPhim_CungThoiDiem() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); LocalDateTime ngay = LocalDateTime.now().minusDays(1);
        DanhGiaPhim a = new DanhGiaPhim("DG01", khach("KH01"), p, 4, "", ngay);
        DanhGiaPhim b = new DanhGiaPhim("DG02", khach("KH02"), p, 5, "", ngay);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        locDanhGia(List.of(a, b)); assertEquals(List.of(a, b), danhGiaService.layDanhGiaTheoPhim("P001"));
    }

    // ==================== 4. TÍNH ĐIỂM TRUNG BÌNH ====================
    @Test @DisplayName("Trung bình của 3, 4, 5 bằng 4")
    void trungBinh_BaDanhGia() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p);
        locDanhGia(List.of(danhGia("D1", khach("K1"), p, 3, 3), danhGia("D2", khach("K2"), p, 4, 2), danhGia("D3", khach("K3"), p, 5, 1)));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(4.0, danhGiaService.tinhDiemTrungBinh("P001"), 0.0001);
    }
    @Test @DisplayName("Trung bình - không có đánh giá bằng 0")
    void trungBinh_Rong() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); locDanhGia(List.of());
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(0.0, danhGiaService.tinhDiemTrungBinh("P001"), 0.0001);
    }
    @Test @DisplayName("Trung bình - kết quả thập phân 14/3")
    void trungBinh_ThapPhan() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p);
        locDanhGia(List.of(danhGia("D1", khach("K1"), p, 4, 3), danhGia("D2", khach("K2"), p, 5, 2), danhGia("D3", khach("K3"), p, 5, 1)));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(14.0 / 3, danhGiaService.tinhDiemTrungBinh("P001"), 0.0001);
    }
    @Test @DisplayName("Trung bình - mã phim null")
    void trungBinh_MaNull() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalArgumentException.class, () -> danhGiaService.tinhDiemTrungBinh(null));
    }
    @Test @DisplayName("Trung bình - mã phim rỗng")
    void trungBinh_MaRong() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        for (String ma : List.of("", "  ")) assertThrows(IllegalArgumentException.class, () -> danhGiaService.tinhDiemTrungBinh(ma));
    }
    @Test @DisplayName("Trung bình - phim không tồn tại")
    void trungBinh_PhimKhongCo() {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        // Mock findById("P999") mặc định trả về Optional.empty().
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> danhGiaService.tinhDiemTrungBinh("P999"));
    }
    @Test @DisplayName("Trung bình - chỉ một đánh giá")
    void trungBinh_MotDanhGia() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); locDanhGia(List.of(danhGia("DG01", khach("KH01"), p, 2, 1)));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(2.0, danhGiaService.tinhDiemTrungBinh("P001"), 0.0001);
    }

    // ==================== 5. THỐNG KÊ PHIM (KIỂM THỬ GIÁN TIẾP) ====================
    @Test @DisplayName("Thống kê sau gửi - tính trung bình hai đánh giá 4 và 2")
    void thongKe_SauGui() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p);
        khoDanhGia(List.of(danhGia("DG01", khach("KH02"), p, 2, 1)));
        danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "Hay");
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(3.0, p.getXepHang(), 0.0001); assertEquals(2, p.getSoLuongDanhGia());
    }
    @Test @DisplayName("Thống kê - truy vấn không có đánh giá, điểm và số lượng bằng 0")
    void thongKe_KhongCoDanhGia() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        KhachHang kh = khach("KH01"); Phim p = phim("P001"); DanhGiaPhim dg = danhGia("DG01", kh, p, 4, 1);
        when(danhGiaRepository.findById("DG01")).thenReturn(Optional.of(dg)); locDanhGia(List.of());
        danhGiaService.capNhatDanhGia("DG01", kh, 5, "Moi");
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(0.0, p.getXepHang(), 0.0001); assertEquals(0, p.getSoLuongDanhGia());
    }
    @Test @DisplayName("Thống kê - phim Repository không còn đối tượng, gửi đánh giá được xóa bù")
    void thongKe_PhimKhongTonTaiKhiUpdate() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p); khoDanhGia(List.of());
        doThrow(new EntityNotFoundException("mat phim")).when(phimRepository).update("P001", p);
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(EntityNotFoundException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "Hay"));
        verify(danhGiaRepository).deleteById(anyString());
    }
    @Test @DisplayName("Thống kê - bỏ qua đánh giá phim khác và phim null")
    void thongKe_LocTheoPhim() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"), p2 = phim("P002"); timPhim(p);
        DanhGiaPhim sai = mock(DanhGiaPhim.class);
        List<DanhGiaPhim> kho = new ArrayList<>(List.of(danhGia("DG02", khach("KH02"), p2, 1, 1), sai));
        locDanhGia(kho);
        doAnswer(i -> { kho.add(i.getArgument(1)); return null; }).when(danhGiaRepository).save(anyString(), any(DanhGiaPhim.class));
        danhGiaService.guiDanhGia(khach("KH01"), "P001", 5, "Hay");
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertEquals(5.0, p.getXepHang(), 0.0001); assertEquals(1, p.getSoLuongDanhGia());
    }
    @Test @DisplayName("Thống kê - lỗi đọc điểm của đánh giá sẽ kích hoạt xóa bù")
    void thongKe_LoiDocDiem() throws Exception {
        // Arrange: Chuẩn bị dữ liệu và cấu hình Mock (nếu cần).
        Phim p = phim("P001"); timPhim(p);
        DanhGiaPhim loi = mock(DanhGiaPhim.class);
        when(loi.getPhim()).thenReturn(p);
        when(loi.getDiem()).thenThrow(new IllegalStateException("khong doc duoc diem"));
        List<DanhGiaPhim> kho = new ArrayList<>(List.of(loi)); locDanhGia(kho);
        doAnswer(i -> { kho.add(i.getArgument(1)); return null; }).when(danhGiaRepository).save(anyString(), any(DanhGiaPhim.class));
        // Act & Assert: Thực hiện thao tác và kiểm tra kết quả mong đợi.
        assertThrows(IllegalStateException.class, () -> danhGiaService.guiDanhGia(khach("KH01"), "P001", 4, "Hay"));
        verify(danhGiaRepository).deleteById(anyString());
    }
}
