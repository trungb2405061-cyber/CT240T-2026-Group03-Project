package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("MovieService Unit Test")
class MovieServiceTest {
	@Mock
	private IGenericRepository<Phim, String> phimRepository;

	@Mock
	private IGenericRepository<SuatChieu, String> suatChieuRepository;

	private MovieService movieService;

	@BeforeEach
	void setUp() {
	    movieService = new MovieService(phimRepository, suatChieuRepository);
	}

    // ======================= CÁC PHƯƠNG THỨC HỖ TRỢ =======================
    
    /**
     * Tạo phim giả lập chỉ thiết lập mã phim.
     */
    private Phim taoPhimCoMa(String maPhim) {
        Phim phim = mock(Phim.class);
        when(phim.getMaPhim()).thenReturn(maPhim);
        return phim;
    }

    /**
     * Tạo phim giả lập chỉ thiết lập tên phim.
     */
    private Phim taoPhimCoTen(String tenPhim) {
        Phim phim = mock(Phim.class);
        when(phim.getTenPhim()).thenReturn(tenPhim);
        return phim;
    }

    /**
     * Tạo phim giả lập chỉ thiết lập trạng thái kinh doanh.
     */
    private Phim taoPhimTheoTrangThai(boolean dangKinhDoanh) {
        Phim phim = mock(Phim.class);
        when(phim.isDangKinhDoanh()).thenReturn(dangKinhDoanh);
        return phim;
    }

    /**
     * Cấu hình Repository giả thực thi Predicate trên danh sách phim mẫu.
     * Giúp kiểm thử chính xác logic lọc phim trong MovieService.
     */
    private void cauHinhFindAllBy(List<Phim> danhSach) {
        when(phimRepository.findAllBy(ArgumentMatchers.<Predicate<? super Phim>>any())).thenAnswer(invocation -> {
            Predicate<? super Phim> dieuKien = invocation.getArgument(0);
            return danhSach.stream().filter(dieuKien).collect(Collectors.toList());
        });
    }
    /**
     * Tạo phim giả lập đang kinh doanh và có tên phim.
     */
    private Phim taoPhimDangKinhDoanhCoTen(String tenPhim) {
        Phim phim = mock(Phim.class);
        when(phim.isDangKinhDoanh()).thenReturn(true);
        when(phim.getTenPhim()).thenReturn(tenPhim);
        return phim;
    }

    /**
     * Kiểm tra nghiệp vụ chỉ đọc: không ghi, cập nhật hoặc xóa dữ liệu trong Repository phim.
     */
    private void kiemTraKhongGhiDuLieuPhim() throws Exception {
        verify(phimRepository, never()).save(anyString(), ArgumentMatchers.<Phim>any());
        verify(phimRepository, never()).update(anyString(), ArgumentMatchers.<Phim>any());
        verify(phimRepository, never()).deleteById(anyString());
    }

    // ======================= 1. KIỂM THỬ CONSTRUCTOR =======================

    @Test
    @DisplayName("Khởi tạo MovieService với Repository hợp lệ")
    void testConstructor_RepositoryHopLe() {
        // Arrange
        // Act
        MovieService service = new MovieService(phimRepository, suatChieuRepository);
        // Assert
        assertNotNull(service);
    }

    @Test
    @DisplayName("Constructor từ chối Repository null")
    void testConstructor_RepositoryNull_ThrowsException() {

        assertThrows(NullPointerException.class, () -> new MovieService(null, suatChieuRepository));
        assertThrows(NullPointerException.class, () -> new MovieService(phimRepository, null));
    }

    // ======================= 2. KIỂM THỬ themPhim() =======================

    @Test
    @DisplayName("Thêm phim mới thành công")
    void testThemPhim_ThanhCong() throws Exception {
        // Arrange
        Phim phim = taoPhimCoMa("P001");
        when(phimRepository.existsById("P001")).thenReturn(false);
        // Act
        movieService.themPhim(phim);
        // Assert
        verify(phimRepository, times(1)).existsById("P001");
        verify(phimRepository, times(1)).save("P001", phim);
    }

    @Test
    @DisplayName("Thêm phim null - Ném ValidationException")
    void testThemPhim_Null_ThrowsException() {
        // Arrange
        Phim phim = null;
        // Act & Assert
        assertThrows(ValidationException.class, () -> movieService.themPhim(phim));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Thêm phim có mã null - Ném IllegalArgumentException")
    void testThemPhim_MaPhimNull_ThrowsException() {
        // Arrange
        Phim phim = taoPhimCoMa(null);
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.themPhim(phim));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Thêm phim có mã rỗng - Ném IllegalArgumentException")
    void testThemPhim_MaPhimRong_ThrowsException() {
        // Arrange
        Phim phim = taoPhimCoMa("   ");
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.themPhim(phim));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Thêm phim có mã đã tồn tại - Ném DuplicateKeyException")
    void testThemPhim_MaPhimTrung_ThrowsException() throws Exception {
        // Arrange
        Phim phim = taoPhimCoMa("P001");
        when(phimRepository.existsById("P001")).thenReturn(true);
        // Act & Assert
        assertThrows(DuplicateKeyException.class, () -> movieService.themPhim(phim));
        verify(phimRepository, never()).save(anyString(), ArgumentMatchers.<Phim>any());
    }

    // ======================= 3. KIỂM THỬ timPhimTheoMa() =======================

    @Test
    @DisplayName("Tìm phim theo mã thành công")
    void testTimPhimTheoMa_ThanhCong() throws Exception {
        // Arrange
        Phim phim = mock(Phim.class);
        when(phimRepository.findById("P001")).thenReturn(Optional.of(phim));
        // Act
        Phim ketQua = movieService.timPhimTheoMa("P001");
        // Assert
        assertNotNull(ketQua);
        assertSame(phim, ketQua);
        verify(phimRepository, times(1)).findById("P001");
    }

    @Test
    @DisplayName("Tìm phim không tồn tại - Ném EntityNotFoundException")
    void testTimPhimTheoMa_KhongTimThay_ThrowsException() {
        // Arrange
        when(phimRepository.findById("P999")).thenReturn(Optional.empty());
        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> movieService.timPhimTheoMa("P999"));
    }

    @Test
    @DisplayName("Tìm phim với mã null - Ném IllegalArgumentException")
    void testTimPhimTheoMa_MaNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.timPhimTheoMa(null));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Tìm phim với mã rỗng - Ném IllegalArgumentException")
    void testTimPhimTheoMa_MaRong_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.timPhimTheoMa("   "));
        verifyNoInteractions(phimRepository);
    }

    // ======================= 4. KIỂM THỬ layTatCaPhim() =======================

    @Test
    @DisplayName("Lấy tất cả phim khi Repository có dữ liệu")
    void testLayTatCaPhim_CoDuLieu() {
        // Arrange
        Phim phim1 = mock(Phim.class);
        Phim phim2 = mock(Phim.class);
        when(phimRepository.findAll()).thenReturn(List.of(phim1, phim2));
        // Act
        List<Phim> ketQua = movieService.layTatCaPhim();
        // Assert
        assertEquals(2, ketQua.size());
        assertEquals(List.of(phim1, phim2), ketQua);
    }

    @Test
    @DisplayName("Lấy tất cả phim khi Repository rỗng")
    void testLayTatCaPhim_Rong() {
        // Arrange
        when(phimRepository.findAll()).thenReturn(List.of());
        // Act
        List<Phim> ketQua = movieService.layTatCaPhim();
        // Assert
        assertTrue(ketQua.isEmpty());
    }

    @Test
    @DisplayName("Danh sách trả về không thể chỉnh sửa")
    void testLayTatCaPhim_DanhSachKhongTheChinhSua() {
        // Arrange
        Phim phim1 = mock(Phim.class);
        when(phimRepository.findAll()).thenReturn(List.of(phim1));
        // Act
        List<Phim> ketQua = movieService.layTatCaPhim();
        // Assert
        assertThrows(UnsupportedOperationException.class, () -> ketQua.add(mock(Phim.class)));
    }

    // ======================= 5. KIỂM THỬ layPhimDangKinhDoanh() =======================

    @Test
    @DisplayName("Chỉ lấy phim đang kinh doanh")
    void testLayPhimDangKinhDoanh_ChiLayPhimHoatDong() {
        // Arrange
        Phim phimDangKinhDoanh = taoPhimTheoTrangThai(true);
        Phim phimNgungKinhDoanh = taoPhimTheoTrangThai(false);
        cauHinhFindAllBy(List.of(phimDangKinhDoanh, phimNgungKinhDoanh));
        // Act
        List<Phim> ketQua = movieService.layPhimDangKinhDoanh();
        // Assert
        assertEquals(1, ketQua.size());
        assertEquals(List.of(phimDangKinhDoanh), ketQua);
    }

    @Test
    @DisplayName("Không có phim đang kinh doanh")
    void testLayPhimDangKinhDoanh_KhongCoPhimHoatDong() {
        // Arrange
        Phim phimNgungKinhDoanh = taoPhimTheoTrangThai(false);
        cauHinhFindAllBy(List.of(phimNgungKinhDoanh));
        // Act
        List<Phim> ketQua = movieService.layPhimDangKinhDoanh();
        // Assert
        assertTrue(ketQua.isEmpty());
    }

    // ======================= 6. KIỂM THỬ timPhimTheoTen() =======================

    @Test
    @DisplayName("Tìm phim theo một phần tên, không phân biệt hoa thường")
    void testTimPhimTheoTen_KhongPhanBietHoaThuong() {
        // Arrange
        Phim phim1 = taoPhimCoTen("Avatar: The Way of Water");
        Phim phim2 = taoPhimCoTen("Titanic");
        cauHinhFindAllBy(List.of(phim1, phim2));
        // Act
        List<Phim> ketQua = movieService.timPhimTheoTen("AVATAR");
        // Assert
        assertEquals(1, ketQua.size());
        assertEquals(List.of(phim1), ketQua);
    }

    @Test
    @DisplayName("Tìm phim không có kết quả")
    void testTimPhimTheoTen_KhongTimThay() {
        // Arrange
        Phim phim = taoPhimCoTen("Avatar");
        cauHinhFindAllBy(List.of(phim));
        // Act
        List<Phim> ketQua = movieService.timPhimTheoTen("Doraemon");
        // Assert
        assertTrue(ketQua.isEmpty());
    }

    @Test
    @DisplayName("Tìm phim với từ khóa null - Ném IllegalArgumentException")
    void testTimPhimTheoTen_TuKhoaNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.timPhimTheoTen(null));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Tìm phim với từ khóa rỗng - Ném IllegalArgumentException")
    void testTimPhimTheoTen_TuKhoaRong_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.timPhimTheoTen("   "));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Bỏ qua phim có tên null khi tìm kiếm")
    void testTimPhimTheoTen_TenPhimNull() {
        // Arrange
        Phim phimKhongCoTen = taoPhimCoTen(null);
        Phim phimCoTen = taoPhimCoTen("Avatar");
        cauHinhFindAllBy(List.of(phimKhongCoTen, phimCoTen));
        // Act
        List<Phim> ketQua = movieService.timPhimTheoTen("Avatar");
        // Assert
        assertEquals(1, ketQua.size());
        assertEquals(List.of(phimCoTen), ketQua);
    }

    // ======================= 7. KIỂM THỬ capNhatPhim() =======================

    @Test
    @DisplayName("Cập nhật thông tin phim thành công")
    void testCapNhatPhim_ThanhCong() throws Exception {

        Phim phimHienTai = new Phim("P001", "Ten cu",
            java.time.LocalDate.of(2025, 1, 1),
            120, "Dao dien", "VN", "",
            null, List.of(), List.of(), true);

        Phim phimCapNhat = new Phim("P001", "Ten moi",
            java.time.LocalDate.of(2025, 1, 1),
            120, "Dao dien", "VN", "", null, List.of(), List.of(), true);

        when(phimRepository.findById("P001")).thenReturn(Optional.of(phimHienTai));
        movieService.capNhatPhim(phimCapNhat);
        assertEquals("Ten moi", phimHienTai.getTenPhim());

        verify(phimRepository).update("P001", phimHienTai);
    }

    @Test
    @DisplayName("Cập nhật với phim null - Ném ValidationException")
    void testCapNhatPhim_Null_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> movieService.capNhatPhim(null));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Cập nhật phim có mã rỗng - Ném IllegalArgumentException")
    void testCapNhatPhim_MaPhimRong_ThrowsException() {
        // Arrange
        Phim phim = taoPhimCoMa("   ");
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.capNhatPhim(phim));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Không thể cập nhật phim không tồn tại")
    void testCapNhatPhim_KhongTimThay_ThrowsException() throws EntityNotFoundException {

        Phim phim = taoPhimCoMa("P999");
        when(phimRepository.findById("P999")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> movieService.capNhatPhim(phim));
        verify(phimRepository, never()).update(anyString(), any(Phim.class));
    }

    // ======================= 8. KIỂM THỬ ngungKinhDoanh() =======================

    @Test
    @DisplayName("Ngừng kinh doanh khi không có suất chiếu cản trở")
    void testNgungKinhDoanh_ThanhCong() throws Exception {

        Phim phim = taoPhimCoMa("P001");
        when(phimRepository.findById("P001")).thenReturn(Optional.of(phim));
        when(suatChieuRepository.findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any())).thenReturn(List.of());
        movieService.ngungKinhDoanh("P001");
        verify(phim).ngungKinhDoanh();
        verify(phimRepository).update("P001", phim);
    }

    @Test
    @DisplayName("Ngừng kinh doanh phim không tồn tại - Ném EntityNotFoundException")
    void testNgungKinhDoanh_KhongTimThay_ThrowsException() throws EntityNotFoundException {
        // Arrange
        when(phimRepository.findById("P999")).thenReturn(Optional.empty());
        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> movieService.ngungKinhDoanh("P999"));
        verify(phimRepository, never()).update(anyString(), ArgumentMatchers.<Phim>any());
    }

    @Test
    @DisplayName("Ngừng kinh doanh với mã không hợp lệ")
    void testNgungKinhDoanh_MaPhimKhongHopLe_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.ngungKinhDoanh(null));
        assertThrows(IllegalArgumentException.class, () -> movieService.ngungKinhDoanh("   "));
        verifyNoInteractions(phimRepository);
    }

    // ======================= 9. KIỂM THỬ demSoLuongPhim() =======================

    @Test
    @DisplayName("Đếm số lượng phim khi Repository có dữ liệu")
    void testDemSoLuongPhim_CoDuLieu() {
        // Arrange
        when(phimRepository.count()).thenReturn(5L);
        // Act
        long ketQua = movieService.demSoLuongPhim();
        // Assert
        assertEquals(5L, ketQua);
        verify(phimRepository, times(1)).count();
    }

    @Test
    @DisplayName("Đếm số lượng phim khi Repository rỗng")
    void testDemSoLuongPhim_Rong() {
        // Arrange
        when(phimRepository.count()).thenReturn(0L);
        // Act
        long ketQua = movieService.demSoLuongPhim();
        // Assert
        assertEquals(0L, ketQua);
    }
 // ======================= 10. KIỂM THỬ timPhimDangKinhDoanhTheoMa() =======================

    @Test
    @DisplayName("M01: Tra cứu chi tiết phim đang kinh doanh thành công")
    void testTimPhimDangKinhDoanhTheoMa_ThanhCong() throws Exception {
        // Arrange
        Phim phim = taoPhimTheoTrangThai(true);
        when(phimRepository.findById("P001")).thenReturn(Optional.of(phim));
        // Act
        Phim ketQua = movieService.timPhimDangKinhDoanhTheoMa("P001");
        // Assert
        assertSame(phim, ketQua);
        verify(phimRepository, times(1)).findById("P001");
        kiemTraKhongGhiDuLieuPhim();
    }

    @Test
    @DisplayName("M02: Phim không tồn tại bị từ chối - Ném EntityNotFoundException")
    void testTimPhimDangKinhDoanhTheoMa_KhongTonTai_ThrowsException() throws Exception {
        // Arrange
        when(phimRepository.findById("P999")).thenReturn(Optional.empty());
        // Act & Assert
        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> movieService.timPhimDangKinhDoanhTheoMa("P999"));
        assertTrue(ex.getMessage().contains("P999"));
        kiemTraKhongGhiDuLieuPhim();
    }

    @Test
    @DisplayName("M02 (bổ sung): Mã phim null, rỗng hoặc chỉ có khoảng trắng - Ném EntityNotFoundException")
    void testTimPhimDangKinhDoanhTheoMa_MaKhongCoNoiDung_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> movieService.timPhimDangKinhDoanhTheoMa(null));
        assertThrows(EntityNotFoundException.class, () -> movieService.timPhimDangKinhDoanhTheoMa(""));
        assertThrows(EntityNotFoundException.class, () -> movieService.timPhimDangKinhDoanhTheoMa("   "));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("M03: Phim ngừng kinh doanh không được trả cho API công khai")
    void testTimPhimDangKinhDoanhTheoMa_NgungKinhDoanh_ThrowsException() throws Exception {
        // Arrange
        Phim phimNgungKinhDoanh = taoPhimTheoTrangThai(false);
        when(phimRepository.findById("P003")).thenReturn(Optional.of(phimNgungKinhDoanh));
        // Act & Assert
        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> movieService.timPhimDangKinhDoanhTheoMa("P003"));
        assertTrue(ex.getMessage().contains("P003"));
        kiemTraKhongGhiDuLieuPhim();
    }

    @Test
    @DisplayName("M03 (bổ sung): timPhimTheoMa() vẫn trả phim ngừng kinh doanh cho nghiệp vụ nội bộ")
    void testTimPhimTheoMa_VanTraPhimNgungKinhDoanh() throws Exception {
        // Arrange
        Phim phimNgungKinhDoanh = mock(Phim.class);
        when(phimRepository.findById("P003")).thenReturn(Optional.of(phimNgungKinhDoanh));
        // Act
        Phim ketQua = movieService.timPhimTheoMa("P003");
        // Assert
        assertSame(phimNgungKinhDoanh, ketQua);
    }

    // ======================= 11. KIỂM THỬ timPhimDangKinhDoanhTheoTen() =======================

    @Test
    @DisplayName("M04: Tìm kiếm tên phim không phân biệt hoa/thường và không trả phim ngừng kinh doanh")
    void testTimPhimDangKinhDoanhTheoTen_KhongPhanBietHoaThuong() throws Exception {
        // Arrange
        Phim avatar = taoPhimDangKinhDoanhCoTen("Avatar");
        Phim avengers = taoPhimDangKinhDoanhCoTen("Avengers");
        Phim avatarCu = taoPhimTheoTrangThai(false);
        cauHinhFindAllBy(List.of(avatar, avengers, avatarCu));
        // Act
        List<Phim> ketQuaChuThuong = movieService.timPhimDangKinhDoanhTheoTen("avatar");
        List<Phim> ketQuaChuHoa = movieService.timPhimDangKinhDoanhTheoTen("AVATAR");
        // Assert
        assertEquals(List.of(avatar), ketQuaChuThuong);
        assertEquals(ketQuaChuThuong, ketQuaChuHoa);
        kiemTraKhongGhiDuLieuPhim();
    }

    @Test
    @DisplayName("M04 (bổ sung): Tìm theo một phần tên và loại khoảng trắng đầu/cuối của từ khóa")
    void testTimPhimDangKinhDoanhTheoTen_MotPhanTenVaKhoangTrang() {
        // Arrange
        Phim avatar = taoPhimDangKinhDoanhCoTen("Avatar");
        Phim avengers = taoPhimDangKinhDoanhCoTen("Avengers");
        cauHinhFindAllBy(List.of(avatar, avengers));
        // Act
        List<Phim> ketQua = movieService.timPhimDangKinhDoanhTheoTen("  VEN ");
        // Assert
        assertEquals(List.of(avengers), ketQua);
    }

    @Test
    @DisplayName("M05: Không tìm thấy tên phù hợp - Trả danh sách rỗng")
    void testTimPhimDangKinhDoanhTheoTen_KhongTimThay_TraDanhSachRong() {
        // Arrange
        Phim avatar = taoPhimDangKinhDoanhCoTen("Avatar");
        cauHinhFindAllBy(List.of(avatar));
        // Act
        List<Phim> ketQua = movieService.timPhimDangKinhDoanhTheoTen("khongcotai");
        // Assert
        assertNotNull(ketQua);
        assertTrue(ketQua.isEmpty());
    }

    @Test
    @DisplayName("M06: Từ khóa null, rỗng hoặc chỉ có khoảng trắng bị từ chối - Ném IllegalArgumentException")
    void testTimPhimDangKinhDoanhTheoTen_TuKhoaKhongHopLe_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> movieService.timPhimDangKinhDoanhTheoTen(null));
        assertThrows(IllegalArgumentException.class, () -> movieService.timPhimDangKinhDoanhTheoTen(""));
        assertThrows(IllegalArgumentException.class, () -> movieService.timPhimDangKinhDoanhTheoTen("   "));
        verifyNoInteractions(phimRepository);
    }

    @Test
    @DisplayName("Kiểm tra bất biến mô hình Phim: chuẩn hóa dữ liệu tùy chọn, thống kê đánh giá và equals")
    void testPhimBatBienVaEquals() {
        Phim phim = new Phim(
                "P100", "Phim Chuan Hoa", LocalDate.of(2026, 3, 1), 100,
                "Dao Dien X", "Viet Nam", null, null, null, null, true);
        assertEquals("", phim.getMoTa());
        assertTrue(phim.getTheLoai().isEmpty());
        assertTrue(phim.getDienVien().isEmpty());

        phim.capNhatThongTin("Phim Cap Nhat", LocalDate.of(2026, 4, 1), 110,
                "Dao Dien Y", "Han Quoc", null, null, null, null);
        assertEquals("", phim.getMoTa());

        assertThrows(IllegalArgumentException.class, () -> new Phim(
                " ", "Ten", LocalDate.of(2026, 3, 1), 100, "DD", "VN", "", null, null, null, true));
        assertThrows(IllegalArgumentException.class, () -> new Phim(
                "P101", "Ten", null, 100, "DD", "VN", "", null, null, null, true));
        assertThrows(IllegalArgumentException.class, () -> new Phim(
                "P101", "Ten", LocalDate.of(2026, 3, 1), 0, "DD", "VN", "", null, null, null, true));

        assertThrows(IllegalArgumentException.class, () -> phim.capNhatThongKeDanhGia(-0.1, 1));
        assertThrows(IllegalArgumentException.class, () -> phim.capNhatThongKeDanhGia(5.1, 1));
        assertThrows(IllegalArgumentException.class, () -> phim.capNhatThongKeDanhGia(Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> phim.capNhatThongKeDanhGia(4.0, -1));
        assertThrows(IllegalArgumentException.class, () -> phim.capNhatThongKeDanhGia(4.0, 0));

        Phim cungMa = new Phim(
                "P100", "Ten Khac", LocalDate.of(2026, 5, 1), 90,
                "DD", "VN", "", null, null, null, true);
        assertTrue(phim.equals(phim));
        assertTrue(phim.equals(cungMa));
        assertFalse(phim.equals("P100"));
    }
}
