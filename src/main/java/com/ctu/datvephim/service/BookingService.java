package com.ctu.datvephim.service;

import java.util.Comparator;
import com.ctu.datvephim.model.snapshot.BookingSnapshot;
import com.ctu.datvephim.model.snapshot.TicketSnapshot;
import com.ctu.datvephim.model.snapshot.SeatAvailabilitySnapshot;
import com.ctu.datvephim.concurrent.StripedLockManager;
import java.util.concurrent.locks.ReentrantLock;
import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.concurrent.SeatLockManager;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.SeatUnavailableException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiHoaDon;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;
import com.ctu.datvephim.pattern.observer.BookingEvent;
import com.ctu.datvephim.pattern.observer.BookingEventPublisher;
/**
 * Điều phối các nghiệp vụ đặt vé, tra cứu ghế, quản lý lịch sử và hủy đơn đặt vé xem phim.
 *
 * Bất biến nghiệp vụ quan trọng: một ghế trong cùng một suất chiếu chỉ có tối đa một vé còn hiệu lực.
 *
 * Quy ước thứ tự chiếm khóa:
 * - Read Lock của BookingOperationCoordinator.
 * - Khóa hóa đơn nếu nghiệp vụ cần bảo vệ hóa đơn.
 * - Các khóa ghế theo chỉ số stripe tăng dần.
 *
 * Các khóa được giải phóng theo thứ tự ngược lại. Các thao tác quản lý sử dụng cùng Coordinator để tránh thay đổi cấu hình phim, phòng hoặc suất chiếu trong quá trình đặt vé.
 *
 * Dịch vụ thực hiện rollback thủ công khi thao tác lưu trữ thất bại và tạo snapshot trong vùng khóa đối với những API cần dữ liệu trả về nhất quán.
 *
 * Sự kiện đặt hoặc hủy vé thành công được phát thông qua BookingEventPublisher sau khi giải phóng các khóa nghiệp vụ.
 * Dịch vụ không trực tiếp xử lý thông báo.
 *
 * Cơ chế đồng bộ có hiệu lực trong phạm vi một JVM và yêu cầu các nghiệp vụ liên quan tuân thủ cùng quy ước khóa.
 */
public class BookingService {
	private static final Logger LOGGER = Logger.getLogger(BookingService.class.getName());
	// Quản lý khóa cho từng hóa đơn.
	// static giúp nhiều BookingService trong cùng JVM
	// sử dụng chung một đối tượng khóa.
	private static final StripedLockManager KHOA_HOA_DON = new StripedLockManager(128);

	/**
	 * Lấy khóa tương ứng với mã hóa đơn.
	 *
	 * @param maHoaDon mã hóa đơn
	 * @return khóa dùng chung cho hóa đơn đó
	 */
	private static ReentrantLock layKhoaHoaDon(String maHoaDon) {
	    Objects.requireNonNull(maHoaDon, "Mã hóa đơn không được null!");
	    return KHOA_HOA_DON.layKhoa(maHoaDon);
	}
	/** Phục vụ kiểm thử số lượng khóa hóa đơn được giới hạn. */
	static int getSoLuongStripeHoaDon() {
	    return KHOA_HOA_DON.getSoLuongStripe();
	}
    private final IGenericRepository<HoaDon, String> hoaDonRepository;
    private final IGenericRepository<VeXemPhim, String> veRepository;
    private final IGenericRepository<SuatChieu, String> suatChieuRepository;
    private final BookingEventPublisher eventPublisher;
    private final BookingOperationCoordinator coordinator;
    private record BookingCreationResult(HoaDon hoaDon, BookingSnapshot snapshot) {}
    /**
     * Lưu vé và token dùng để khôi phục vé khi rollback.
     */
    private record VeRollback(
        VeXemPhim ve,
        VeXemPhim.RollbackToken token
    ) {}
    

    /**
     * Khởi tạo BookingService với các Repository cần thiết
     * và BookingEventPublisher để phát sự kiện đặt hoặc hủy vé.
     *
     * Tiền điều kiện:
     * - Các Repository không được null.
     * - BookingEventPublisher không được null.
     *
     * Hậu điều kiện:
     * - BookingService được liên kết với ba Repository.
     * - BookingService được liên kết với BookingEventPublisher.
     *
     * @param hoaDonRepository Repository quản lý hóa đơn
     * @param veRepository Repository quản lý vé xem phim
     * @param suatChieuRepository Repository quản lý suất chiếu
     * @param eventPublisher Publisher dùng để phát sự kiện đặt và hủy vé
     * @throws NullPointerException nếu một trong các tham số là null
     */
	public BookingService(
	        IGenericRepository<HoaDon, String> hoaDonRepository,
	        IGenericRepository<VeXemPhim, String> veRepository,
	        IGenericRepository<SuatChieu, String> suatChieuRepository,
	        BookingEventPublisher eventPublisher) {
	    this(hoaDonRepository, veRepository, suatChieuRepository, eventPublisher, new BookingOperationCoordinator());
	}

	/**
	 * Khởi tạo BookingService với thành phần điều phối xử lý đồng thời dùng chung.
	 *
	 * @param hoaDonRepository Repository quản lý hóa đơn
	 * @param veRepository Repository quản lý vé xem phim
	 * @param suatChieuRepository Repository quản lý suất chiếu
	 * @param eventPublisher Publisher dùng để phát sự kiện đặt và hủy vé
	 * @param coordinator thành phần điều phối khóa đọc/ghi dùng chung
	 * @throws NullPointerException nếu một trong các tham số là null
	 */
	public BookingService(
	        IGenericRepository<HoaDon, String> hoaDonRepository,
	        IGenericRepository<VeXemPhim, String> veRepository,
	        IGenericRepository<SuatChieu, String> suatChieuRepository,
	        BookingEventPublisher eventPublisher,
	        BookingOperationCoordinator coordinator) {
	    this.hoaDonRepository = Objects.requireNonNull(hoaDonRepository,"Repository đơn đặt vé không được null!");
	    this.veRepository = Objects.requireNonNull(veRepository,"Repository vé không được null!");
	    this.suatChieuRepository = Objects.requireNonNull(suatChieuRepository,"Repository suất chiếu không được null!");
	    this.eventPublisher = Objects.requireNonNull(eventPublisher,"BookingEventPublisher không được null!");
	    this.coordinator = Objects.requireNonNull(coordinator,"BookingOperationCoordinator không được null!");
	}

	/**
	 * Kiểm tra các điều kiện nghiệp vụ cho phép đặt vé
	 * đối với một suất chiếu.
	 *
	 * @param suatChieu suất chiếu cần kiểm tra
	 * @throws BookingNotAllowedException nếu suất chiếu
	 *         không đáp ứng điều kiện đặt vé
	 */
	private void kiemTraDieuKienDatVe(SuatChieu suatChieu)
	        throws BookingNotAllowedException {
	
	    LocalDateTime thoiDiemKiemTra = LocalDateTime.now();
	
	    if (suatChieu.getThoiGianBatDau() == null
	            || !suatChieu.getThoiGianBatDau()
	                    .isAfter(thoiDiemKiemTra)) {
	        throw new BookingNotAllowedException(
	                "Suất chiếu đã bắt đầu hoặc thời gian không hợp lệ!");
	    }
	
	    if (suatChieu.getTrangThai()
	            != TrangThaiSuatChieu.SAP_CHIEU) {
	        throw new BookingNotAllowedException(
	                "Chỉ được đặt vé cho suất chiếu sắp diễn ra!");
	    }
	
	    PhongChieu phongChieu = suatChieu.getPhongChieu();
	
	    if (phongChieu == null) {
	        throw new BookingNotAllowedException(
	                "Suất chiếu chưa có phòng chiếu!");
	    }
	
	    if (phongChieu.getTrangThai()
	            != TrangThaiPhongChieu.HOAT_DONG) {
	        throw new BookingNotAllowedException(
	                "Phòng chiếu hiện không hoạt động!");
	    }
	
	    if (suatChieu.getPhim() == null
	            || !suatChieu.getPhim().isDangKinhDoanh()) {
	        throw new BookingNotAllowedException(
	                "Phim không còn được kinh doanh!");
	    }
	}

	/**
	 * Tạo đơn đặt vé cho một hoặc nhiều ghế trong cùng suất chiếu.
	 *
	 * Tiền điều kiện:
	 * - Khách hàng không null và tài khoản đang hoạt động.
	 * - Suất chiếu tồn tại, chưa bắt đầu và ở trạng thái SAP_CHIEU.
	 * - Phòng chiếu hoạt động và phim đang được kinh doanh.
	 * - Danh sách ghế không null, không rỗng và không trùng mã.
	 * - Các ghế tồn tại trong phòng chiếu và chưa được đặt.
	 *
	 * Hậu điều kiện:
	 * - Tạo hóa đơn và các vé tương ứng nếu thành công.
	 * - Giá từng vé bằng giá suất chiếu cộng phụ phí ghế.
	 * - Hóa đơn mới ở trạng thái CHUA_THANH_TOAN.
	 * - Phát sự kiện đặt vé thành công sau khi giải phóng khóa.
	 *
	 * Bất biến và xử lý đồng thời:
	 * - Mỗi ghế trong một suất chiếu có tối đa một vé còn hiệu lực.
	 * - Dịch vụ chiếm khóa Coordinator, khóa hóa đơn và khóa ghế theo thứ tự quy định trước khi kiểm tra lại và lưu dữ liệu.
	 *
	 * Xử lý thất bại:
	 * Nếu việc lưu vé hoặc hóa đơn thất bại, dịch vụ cố gắng hoàn tác các vé đã lưu. Lỗi hoàn tác được ghi nhận cùng lỗi gốc. Các khóa đã chiếm được giải phóng kể cả khi có ngoại lệ.
	 *
	 * Phương thức trả về đối tượng hóa đơn nghiệp vụ có thể thay đổi, không phải snapshot bất biến.
	 *
	 * @param khachHang khách hàng thực hiện đặt vé
	 * @param maSuatChieu mã suất chiếu
	 * @param danhSachMaGhe danh sách mã ghế cần đặt
	 * @return hóa đơn vừa được tạo
	 * @throws NullPointerException nếu khách hàng là null
	 * @throws IllegalArgumentException nếu mã hoặc danh sách ghế không hợp lệ
	 * @throws EntityNotFoundException nếu không tìm thấy suất chiếu hoặc ghế
	 * @throws BookingNotAllowedException nếu không đủ điều kiện đặt vé
	 * @throws SeatUnavailableException nếu ghế đã được đặt
	 * @throws DuplicateKeyException nếu mã dữ liệu cần lưu bị trùng
	 */
	public HoaDon taoDonDatVe(KhachHang khachHang, String maSuatChieu, List<String> danhSachMaGhe) 
			throws EntityNotFoundException, BookingNotAllowedException, SeatUnavailableException, DuplicateKeyException {
	    return taoDonDatVeNoiBo(khachHang, maSuatChieu, danhSachMaGhe).hoaDon();
	}

	/**
	 * Tạo đơn đặt vé và trả về snapshot bất biến của kết quả nghiệp vụ.
	 *
	 * Áp dụng cùng điều kiện, cơ chế khóa, rollback và phát sự kiện như {@link #taoDonDatVe(KhachHang, String, List)}.
	 *
	 * Snapshot được tạo trong vùng khóa trước khi giải phóng khóa nghiệp vụ, giúp tầng REST API không cần đọc lại trạng thái của hóa đơn và vé đang có thể bị thay đổi bởi luồng khác.
	 *
	 * @param khachHang khách hàng thực hiện đặt vé
	 * @param maSuatChieu mã suất chiếu
	 * @param danhSachMaGhe danh sách mã ghế cần đặt
	 * @return snapshot của hóa đơn và các vé vừa được tạo
	 * @throws NullPointerException nếu khách hàng là null
	 * @throws IllegalArgumentException nếu mã hoặc danh sách ghế không hợp lệ
	 * @throws EntityNotFoundException nếu không tìm thấy suất chiếu hoặc ghế
	 * @throws BookingNotAllowedException nếu không đủ điều kiện đặt vé
	 * @throws SeatUnavailableException nếu ghế đã được đặt
	 * @throws DuplicateKeyException nếu mã dữ liệu cần lưu bị trùng
	 */
	public BookingSnapshot taoDonDatVeSnapshot(KhachHang khachHang, String maSuatChieu, List<String> danhSachMaGhe) throws EntityNotFoundException, BookingNotAllowedException, SeatUnavailableException, DuplicateKeyException {
	    return taoDonDatVeNoiBo(khachHang, maSuatChieu, danhSachMaGhe).snapshot();
	}

	/** Thực hiện nghiệp vụ tạo đơn và chụp snapshot trước khi giải phóng khóa. */
	private BookingCreationResult taoDonDatVeNoiBo(KhachHang khachHang, String maSuatChieu, List<String> danhSachMaGhe) throws EntityNotFoundException, BookingNotAllowedException, SeatUnavailableException, DuplicateKeyException {
	    Objects.requireNonNull(khachHang, "Khách hàng không được null!");
	    if (!khachHang.isTaiKhoanHoatDong()) throw new BookingNotAllowedException("Tài khoản khách hàng không hoạt động!");
	    if (danhSachMaGhe == null || danhSachMaGhe.isEmpty()) throw new IllegalArgumentException("Danh sách ghế không được rỗng!");
	    String maSuatHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
	    HoaDon hoaDon;
	    BookingSnapshot snapshot;
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        SuatChieu suatChieu = suatChieuRepository.findById(maSuatHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));
	        kiemTraDieuKienDatVe(suatChieu);
	        Set<String> maGheDaChon = new HashSet<>();
	        List<String> danhSachMaHopLe = new ArrayList<>();
	        for (String maGhe : danhSachMaGhe) {
	            String maGheHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
	            if (!maGheDaChon.add(maGheHopLe)) throw new IllegalArgumentException("Ghế bị chọn trùng: " + maGheHopLe);
	            danhSachMaHopLe.add(maGheHopLe);
	        }
	        // Chiếm khóa hóa đơn trước khóa ghế để thống nhất thứ tự khóa toàn cục.
	        String maHoaDon = UUID.randomUUID().toString();
	        ReentrantLock khoaHoaDon = layKhoaHoaDon(maHoaDon);
	        khoaHoaDon.lock();
	        try {
	            List<ReentrantLock> danhSachKhoa = SeatLockManager.layDanhSachKhoaTheoStripe(maSuatHopLe, danhSachMaHopLe);
	            List<ReentrantLock> khoaDaGiu = new ArrayList<>();
	            try {
	                for (ReentrantLock khoa : danhSachKhoa) {
	                    khoa.lock();
	                    khoaDaGiu.add(khoa);
	                }
	                kiemTraDieuKienDatVe(suatChieu);
	                Set<String> maGheDaDat = layMaGheDaDat(suatChieu);
	                PhongChieu phongChieu = suatChieu.getPhongChieu();
	                LocalDateTime thoiDiemDat = LocalDateTime.now();
	                List<Ghe> gheDaChon = new ArrayList<>();
	                for (String maGhe : danhSachMaHopLe) {
	                    Ghe ghe = timGheTrongPhong(suatChieu, maGhe);
	                    if (ghe == null) throw new EntityNotFoundException("Không tìm thấy ghế trong phòng chiếu: " + maGhe);
	                    if (!phongChieu.equals(ghe.getPhongChieu())) throw new BookingNotAllowedException("Ghế không thuộc phòng của suất chiếu!");
	                    if (!gheConTrong(maGheDaDat, maGhe)) throw new SeatUnavailableException("Ghế đã được đặt: " + maGhe);
	                    gheDaChon.add(ghe);
	                }
	                hoaDon = new HoaDon(maHoaDon, thoiDiemDat, khachHang, TrangThaiHoaDon.CHUA_THANH_TOAN);
	                List<VeXemPhim> veMoi = new ArrayList<>();
	                for (Ghe ghe : gheDaChon) {
	                    BigDecimal giaVe = suatChieu.getGiaVe().add(ghe.getPhuPhi());
	                    VeXemPhim ve = new VeXemPhim(UUID.randomUUID().toString(), suatChieu, ghe, thoiDiemDat, khachHang, giaVe);
	                    hoaDon.themVe(ve);
	                    veMoi.add(ve);
	                }
	                // Chụp dữ liệu khi hóa đơn và toàn bộ vé đã hoàn thiện, vẫn đang giữ khóa.
	                snapshot = taoBookingSnapshot(hoaDon);
	                List<String> maVeDaLuu = new ArrayList<>();
	                try {
	                    for (VeXemPhim ve : veMoi) {
	                        veRepository.save(ve.getMaVe(), ve);
	                        maVeDaLuu.add(ve.getMaVe());
	                    }
	                    hoaDonRepository.save(hoaDon.getMaHoaDon(), hoaDon);
	                } catch (DuplicateKeyException e) {
	                	xoaCacVeDaLuu(maVeDaLuu, e);
	                    throw e;
	                } catch (RuntimeException e) {
	                	xoaCacVeDaLuu(maVeDaLuu, e);
	                    throw e;
	                }
	            } finally {
	                for (int i = khoaDaGiu.size() - 1; i >= 0; i--) khoaDaGiu.get(i).unlock();
	            }
	        } finally {
	            khoaHoaDon.unlock();
	        }
	    }
	    // Phát sự kiện sau khi đã giải phóng toàn bộ khóa nghiệp vụ.
	    phatSuKienAnToan(NotificationType.DAT_VE_THANH_CONG, hoaDon.getMaHoaDon(), khachHang.getEmail());
	    return new BookingCreationResult(hoaDon, snapshot);
	}

    /**
     * 2. Kiểm tra ghế còn trống trong một suất chiếu.
     *
	 * Tiền điều kiện:
	 * - Mã suất chiếu và mã ghế phải hợp lệ.
	 * - Suất chiếu phải đáp ứng điều kiện đặt vé.
	 * - Ghế phải tồn tại trong phòng chiếu.
	 *
	 * Hậu điều kiện:
	 * - Trả về true nếu ghế còn trống.
	 * - Trả về false nếu ghế đã được đặt.
	 *
	 * @param maSuatChieu mã suất chiếu cần kiểm tra
	 * @param maGhe mã ghế cần kiểm tra
	 * @return true nếu ghế còn trống, false nếu ghế đã được đặt
	 * @throws EntityNotFoundException nếu không tìm thấy suất chiếu hoặc ghế
	 * @throws BookingNotAllowedException nếu suất chiếu không đủ điều kiện đặt vé
	 * @throws IllegalArgumentException nếu mã đầu vào không hợp lệ
	 */
	public boolean kiemTraGheTrong(String maSuatChieu, String maGhe)
	        throws EntityNotFoundException, BookingNotAllowedException {
	    String maSuatHopLe =
	            ValidationUtils.kiemTraChuoiBatBuoc( maSuatChieu, "Mã suất chiếu");

	    String maGheHopLe =
	            ValidationUtils.kiemTraChuoiBatBuoc( maGhe, "Mã ghế");
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        SuatChieu suatChieu =
	                suatChieuRepository.findById(maSuatHopLe)
	                        .orElseThrow(() ->
	                                new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));
	        // Kiểm tra các điều kiện nghiệp vụ của suất chiếu
	        kiemTraDieuKienDatVe(suatChieu);
	        // Kiểm tra ghế có tồn tại trong phòng chiếu không
	        if (timGheTrongPhong(suatChieu, maGheHopLe) == null)
	            throw new EntityNotFoundException(
	                    "Không tìm thấy ghế trong phòng chiếu: " + maGheHopLe);
	        // Kiểm tra ghế có còn trống không
	        ReentrantLock khoaGhe = SeatLockManager.layKhoa(maSuatHopLe, maGheHopLe);
	        khoaGhe.lock();
	        try {
	            Set<String> maGheDaDat = layMaGheDaDat(suatChieu);
	            return gheConTrong(maGheDaDat, maGheHopLe);
	        } finally {
	            khoaGhe.unlock();
	        }
	    }
	}
	/**
	 * 3. Lấy danh sách các ghế còn trống của một suất chiếu.
	 *
	 * Tiền điều kiện:
	 * - Mã suất chiếu không được null, rỗng hoặc chỉ chứa khoảng trắng.
	 * - Suất chiếu phải tồn tại trong hệ thống.
	 * - Suất chiếu chưa bắt đầu và có trạng thái SAP_CHIEU.
	 * - Suất chiếu phải có phòng chiếu đang hoạt động.
	 * - Phim của suất chiếu phải còn được kinh doanh.
	 *
	 * Hậu điều kiện:
	 * - Trả về danh sách các ghế còn trống của suất chiếu.
	 * - Chỉ bao gồm ghế chưa được đặt hoặc có vé đã hủy.
	 * - Trả về danh sách rỗng nếu không còn ghế trống.
	 * - Danh sách trả về không cho phép thêm, xóa hoặc thay thế phần tử.
	 * - Không làm thay đổi dữ liệu ghế, vé hoặc suất chiếu.
	 *
	 * @param maSuatChieu mã suất chiếu cần kiểm tra
	 * @return danh sách ghế còn trống, không thể chỉnh sửa
	 * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
	 * @throws BookingNotAllowedException nếu suất chiếu không đáp ứng
	 *         điều kiện đặt vé
	 * @throws IllegalArgumentException nếu mã suất chiếu không hợp lệ
	 */
	public List<Ghe> layDanhSachGheConTrong(String maSuatChieu)
	        throws EntityNotFoundException, BookingNotAllowedException {
	    String maSuatHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        SuatChieu suatChieu = suatChieuRepository.findById(maSuatHopLe)
	                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));
	        kiemTraDieuKienDatVe(suatChieu);
	        List<Ghe> cacGhe = new ArrayList<>(suatChieu.getPhongChieu().getDanhSachGhe());
	        List<String> maGhe = cacGhe.stream().map(Ghe::getMaGhe).toList();
	        List<ReentrantLock> danhSachKhoa = SeatLockManager.layDanhSachKhoaTheoStripe(maSuatHopLe, maGhe);
	        List<ReentrantLock> khoaDaGiu = new ArrayList<>();
	        try {
	            for (ReentrantLock khoa : danhSachKhoa) {
	                khoa.lock();
	                khoaDaGiu.add(khoa);
	            }
	            Set<String> maGheDaDat = layMaGheDaDat(suatChieu);
	            List<Ghe> danhSachGheTrong = new ArrayList<>();
	            for (Ghe ghe : cacGhe) {
	                if (gheConTrong(maGheDaDat, ghe.getMaGhe())) danhSachGheTrong.add(ghe);
	            }
	            return Collections.unmodifiableList(danhSachGheTrong);
	        } finally {
	            for (int i = khoaDaGiu.size() - 1; i >= 0; i--) khoaDaGiu.get(i).unlock();
	        }
	    }
	}
	
	/**
	 * Tạo snapshot sơ đồ ghế của một suất chiếu đủ điều kiện đặt vé.
	 *
	 * Giữ Coordinator Read Lock và toàn bộ khóa stripe tương ứng với các ghế cần đọc để lấy trạng thái và giá vé dự kiến nhất quán.
	 * Snapshot được tạo trước khi giải phóng khóa.
	 *
	 * Kết quả chỉ phản ánh trạng thái tại thời điểm đọc, không phải cam kết giữ ghế cho một yêu cầu đặt vé trong tương lai.
	 *
	 * @param maSuatChieu mã suất chiếu cần tra cứu
	 * @return snapshot bất biến chứa sơ đồ ghế và giá vé dự kiến
	 * @throws IllegalArgumentException nếu mã suất chiếu không hợp lệ
	 * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
	 * @throws BookingNotAllowedException nếu suất chiếu không đủ điều kiện đặt vé
	 */
	public SeatAvailabilitySnapshot laySoDoGheSnapshot(String maSuatChieu) 
			throws EntityNotFoundException, BookingNotAllowedException {
	    String maSuatHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        SuatChieu suatChieu = suatChieuRepository.findById(maSuatHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));
	        kiemTraDieuKienDatVe(suatChieu);
	        List<Ghe> cacGhe = new ArrayList<>(suatChieu.getPhongChieu().getDanhSachGhe());
	        List<String> maGhe = cacGhe.stream().map(Ghe::getMaGhe).toList();
	        List<ReentrantLock> cacKhoa = SeatLockManager.layDanhSachKhoaTheoStripe(maSuatHopLe, maGhe);
	        List<ReentrantLock> khoaDaGiu = new ArrayList<>();
	        try {
	            for (ReentrantLock khoa : cacKhoa) {
	                khoa.lock();
	                khoaDaGiu.add(khoa);
	            }
	            Set<String> gheDaDat = new HashSet<>();
	            List<? extends VeXemPhim> cacVe = veRepository.findAllBy(ve -> ve.kiemTraVeDaDat() && ve.getSuatChieu() != null && maSuatHopLe.equals(ve.getSuatChieu().getMaSuatChieu()));
	            for (VeXemPhim ve : cacVe) gheDaDat.add(ve.getGhe().getMaGhe());
	            List<SeatAvailabilitySnapshot.SeatSnapshot> danhSachGhe = new ArrayList<>();
	            for (Ghe ghe : cacGhe) {
	                String trangThai = gheDaDat.contains(ghe.getMaGhe()) ? "DA_DAT" : "TRONG";
	                BigDecimal giaDuKien = suatChieu.getGiaVe().add(ghe.getPhuPhi());
	                danhSachGhe.add(new SeatAvailabilitySnapshot.SeatSnapshot(ghe.getMaGhe(), ghe.getSoGhe(), ghe.getLoaiGhe().name(), ghe.getPhuPhi(), giaDuKien, trangThai));
	            }
	            return new SeatAvailabilitySnapshot(maSuatHopLe, danhSachGhe);
	        } finally {
	            for (int i = khoaDaGiu.size() - 1; i >= 0; i--) khoaDaGiu.get(i).unlock();
	        }
	    }
	}

    /**
     * 4. Lấy lịch sử các đơn đặt vé của một khách hàng, sắp xếp từ mới nhất đến cũ nhất.
     *
     * Tiền điều kiện:
     * - Mã khách hàng không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về các đơn thuộc khách hàng được chỉ định.
     * - Danh sách được sắp xếp giảm dần theo thời điểm tạo đơn.
     *
     * @param maKhachHang mã khách hàng
     * @return danh sách lịch sử đặt vé, có thể rỗng
     * @throws IllegalArgumentException nếu mã khách hàng không hợp lệ
     */
    public List<HoaDon> layLichSuDatVe(String maKhachHang) {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maKhachHang, "Mã khách hàng");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            List<? extends HoaDon> hoaDonTimDuoc = hoaDonRepository.findAllBy(
                    hoaDon -> hoaDon.getKhachHang() != null && maHopLe.equals(hoaDon.getKhachHang().getId()));
            List<HoaDon> ketQua = new ArrayList<>(hoaDonTimDuoc);
            ketQua.sort((a, b) -> b.getNgayTao().compareTo(a.getNgayTao()));
            return Collections.unmodifiableList(ketQua);
        }
    }
    
    /**
     * Truy xuất lịch sử đặt vé dưới dạng các snapshot bất biến.
     *
     * Giữ Coordinator Read Lock và lần lượt chiếm khóa của từng hóa đơn trước khi đọc dữ liệu hóa đơn và các vé.
     *
     * Mỗi hóa đơn được chụp nhất quán tại thời điểm đọc riêng.
     * Không bảo đảm toàn bộ lịch sử là một snapshot nguyên tử tại cùng một thời điểm.
     *
     * @param maKhachHang mã khách hàng cần tra cứu
     * @return danh sách snapshot sắp xếp từ mới nhất đến cũ nhất
     * @throws IllegalArgumentException nếu mã khách hàng không hợp lệ
     */
    public List<BookingSnapshot> layLichSuDatVeSnapshot(String maKhachHang) {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maKhachHang, "Mã khách hàng");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            List<? extends HoaDon> cacHoaDon = hoaDonRepository.findAllBy(hoaDon -> hoaDon.getKhachHang() != null && maHopLe.equals(hoaDon.getKhachHang().getId()));
            List<BookingSnapshot> ketQua = new ArrayList<>();
            for (HoaDon hoaDonBanDau : cacHoaDon) {
                ReentrantLock khoaHoaDon = layKhoaHoaDon(hoaDonBanDau.getMaHoaDon());
                khoaHoaDon.lock();
                try {
                    HoaDon hoaDonMoiNhat = hoaDonRepository.findById(hoaDonBanDau.getMaHoaDon()).orElse(null);
                    if (hoaDonMoiNhat != null && hoaDonMoiNhat.getKhachHang() != null && maHopLe.equals(hoaDonMoiNhat.getKhachHang().getId())) ketQua.add(taoBookingSnapshot(hoaDonMoiNhat));
                } finally {
                    khoaHoaDon.unlock();
                }
            }
            ketQua.sort(Comparator.comparing(BookingSnapshot::ngayTao).reversed());
            return List.copyOf(ketQua);
        }
    }

    /**
     * 5. Lấy chi tiết đơn đặt vé theo mã đơn.
     *
     * Tiền điều kiện:
     * - Mã đơn không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về đơn tương ứng nếu tìm thấy.
     * - Không thay đổi dữ liệu đơn đặt vé.
     *
     * @param maDon mã đơn đặt vé
     * @return đơn đặt vé tương ứng
     * @throws EntityNotFoundException nếu không tìm thấy đơn
     * @throws IllegalArgumentException nếu mã đơn không hợp lệ
     */
    public HoaDon layChiTietDon(String maDon) throws EntityNotFoundException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDon, "Mã đơn đặt vé");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            return hoaDonRepository.findById(maHopLe)
                    .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn đặt vé: " + maHopLe));
        }
    }
    
    /**
     * Truy xuất thông tin nhất quán của một hóa đơn.
     *
     * Chiếm Coordinator Read Lock và khóa hóa đơn tương ứng trước khi tạo snapshot. Không trả trực tiếp Model có thể thay đổi.
     *
     * Kiểm tra quyền sở hữu tài nguyên thuộc trách nhiệm của thành phần gọi phương thức trong luồng xử lý REST API.
     *
     * @param maDon mã hóa đơn cần tra cứu
     * @return snapshot bất biến của hóa đơn và các vé
     * @throws IllegalArgumentException nếu mã đơn không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy hóa đơn
     */
    public BookingSnapshot layChiTietDonSnapshot(String maDon) throws EntityNotFoundException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDon, "Mã đơn đặt vé");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            ReentrantLock khoaHoaDon = layKhoaHoaDon(maHopLe);
            khoaHoaDon.lock();
            try {
                HoaDon hoaDon = hoaDonRepository.findById(maHopLe).orElseThrow(
                		() -> new EntityNotFoundException("Không tìm thấy đơn đặt vé: " + maHopLe));
                return taoBookingSnapshot(hoaDon);
            } finally {
                khoaHoaDon.unlock();
            }
        }
    }

    /**
     * 6. Hủy toàn bộ đơn đặt vé chưa thanh toán.
     *
     * Tiền điều kiện:
     * - Khách hàng không được null.
     * - Mã đơn hợp lệ và hóa đơn phải tồn tại.
     * - Hóa đơn thuộc khách hàng yêu cầu hủy.
     * - Hóa đơn ở trạng thái CHUA_THANH_TOAN.
     * - Các suất chiếu của vé cần hủy chưa bắt đầu.
     *
     * Hậu điều kiện:
     * - Nếu thành công, các vé còn hiệu lực chuyển sang DA_HUY.
     * - Hóa đơn chuyển sang DA_HUY.
     * - Các thao tác hủy và đặt cùng ghế được phối hợp bằng khóa.
     * - Tất cả khóa đã chiếm được giải phóng trong finally.
     * - Phát sự kiện HUY_VE sau khi lưu thành công và đã giải phóng mọi khóa
     *
     * Lưu ý:
	 * - InMemoryRepository không hỗ trợ transaction gồm nhiều thao tác.
	 * - BookingService thực hiện rollback thủ công cho các thay đổi đã thực hiện.
	 * - Nếu rollback tiếp tục thất bại, lỗi hoàn tác được lưu trong suppressed exceptions.
     * @param maDon mã hóa đơn cần hủy
     * @param khachHang khách hàng yêu cầu hủy
     * @throws EntityNotFoundException nếu không tìm thấy hóa đơn
     * @throws BookingNotAllowedException nếu không đủ điều kiện hủy
     * @throws NullPointerException nếu khách hàng là null
     * @throws IllegalArgumentException nếu mã đơn không hợp lệ
     */
    public void huyDonDatVe(String maDon, KhachHang khachHang) throws EntityNotFoundException, BookingNotAllowedException {
        // 1. Kiểm tra khách hàng
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");

        // 2. Kiểm tra và chuẩn hóa mã hóa đơn
        String maDonHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDon, "Mã đơn đặt vé");

        // Thứ tự khóa: BookingOperationCoordinator (Read Lock) -> KHOA_HOA_DON -> SeatLockManager (theo chỉ số stripe tăng dần)
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            // 3. Lấy khóa hóa đơn
            ReentrantLock khoaHoaDon = layKhoaHoaDon(maDonHopLe);

            // 4. Chiếm khóa hóa đơn
            khoaHoaDon.lock();
            try {

            // 5. Tìm hóa đơn sau khi đã chiếm khóa
            HoaDon hoaDon = layChiTietDon(maDonHopLe);
            // 6. Kiểm tra quyền sở hữu
	        if (!hoaDon.getKhachHang().equals(khachHang)) {
	            throw new BookingNotAllowedException("Khách hàng không có quyền hủy đơn này!");
	        }
	
	        // 7. Kiểm tra trạng thái hóa đơn
	        if (hoaDon.getTrangThai()
	                != TrangThaiHoaDon.CHUA_THANH_TOAN) {
	            		throw new BookingNotAllowedException("Chỉ được hủy đơn chưa thanh toán!");
	        }
	
	        // 8. Lấy toàn bộ vé thuộc hóa đơn
	        List<VeXemPhim> danhSachVe = new ArrayList<>(hoaDon.getDanhSachVe());
	        // 9. Xác định các khóa ghế cần chiếm.
	        List<ReentrantLock> danhSachKhoa = new ArrayList<>();
	        if (!danhSachVe.isEmpty()) {
	            VeXemPhim veDauTien = danhSachVe.get(0);
	            if (veDauTien.getSuatChieu() == null || veDauTien.getGhe() == null) throw new BookingNotAllowedException("Thông tin suất chiếu hoặc ghế của vé không hợp lệ!");
	            String maSuatChieuCuaDon = veDauTien.getSuatChieu().getMaSuatChieu();
	            List<String> danhSachMaGhe = new ArrayList<>();
	            for (VeXemPhim ve : danhSachVe) {
	                if (ve.getSuatChieu() == null || ve.getGhe() == null || !maSuatChieuCuaDon.equals(ve.getSuatChieu().getMaSuatChieu())) throw new BookingNotAllowedException("Các vé trong hóa đơn không thuộc cùng một suất chiếu!");
	                danhSachMaGhe.add(ve.getGhe().getMaGhe());
	            }
	            //10. Lấy khóa duy nhất theo thứ tự stripe tăng dần.
	            danhSachKhoa = SeatLockManager.layDanhSachKhoaTheoStripe(maSuatChieuCuaDon, danhSachMaGhe);
	        }
	        // 11. Theo dõi những khóa đã chiếm
	        List<ReentrantLock> khoaDaGiu = new ArrayList<>();
	
	        try {
	
	            // 12. Chiếm các khóa theo thứ tự cố định
	            for (ReentrantLock khoa : danhSachKhoa) {
	                khoa.lock();
	                khoaDaGiu.add(khoa);
	            }
	
	            // 13. Đọc lại hóa đơn khi đã có khóa
	            HoaDon hoaDonHienTai = layChiTietDon(maDonHopLe);
	            // Kiểm tra lại quyền sở hữu
	            if (!hoaDonHienTai.getKhachHang().equals(khachHang)) {
	                throw new BookingNotAllowedException(
	                        "Khách hàng không có quyền hủy đơn này!");
	            }
	
	            // 14. Kiểm tra lại trạng thái hóa đơn
	            if (hoaDonHienTai.getTrangThai()
	                    != TrangThaiHoaDon.CHUA_THANH_TOAN) {
	                throw new BookingNotAllowedException(
	                        "Chỉ được hủy đơn chưa thanh toán!");
	            }
	
	            // 15. Kiểm tra danh sách vé không thay đổi
	            List<VeXemPhim> veHienTai =
	                    hoaDonHienTai.getDanhSachVe();
	
	            if (veHienTai.size() != danhSachVe.size()) {
	                throw new BookingNotAllowedException(
	                        "Danh sách vé đã thay đổi, vui lòng thử lại!");
	            }
	
	            Set<String> maVeBanDau = new HashSet<>();
	
	            for (VeXemPhim ve : danhSachVe) {
	                maVeBanDau.add(ve.getMaVe());
	            }
	
	            for (VeXemPhim ve : veHienTai) {
	                if (!maVeBanDau.contains(ve.getMaVe())) {
	                    throw new BookingNotAllowedException(
	                            "Danh sách vé đã thay đổi, vui lòng thử lại!");
	                }
	            }
	            // 16. Kiểm tra điều kiện thời gian
	            LocalDateTime hienTai = LocalDateTime.now();
	            for (VeXemPhim ve : veHienTai) {
	                if (ve.kiemTraVeDaDat()) {
	                    SuatChieu suatChieu = ve.getSuatChieu();
	                    if (suatChieu == null
	                            || suatChieu.getThoiGianBatDau() == null
	                            || !suatChieu.getThoiGianBatDau().isAfter(hienTai)) {
	                        throw new BookingNotAllowedException(
	                                "Không thể hủy vé khi suất chiếu "+ "đã bắt đầu hoặc thời gian không hợp lệ!");
	                    }
	                }
	            }
		         //17. Kiểm tra hóa đơn vẫn tồn tại trong Repository
		            if (!hoaDonRepository.existsById(
		                    hoaDonHienTai.getMaHoaDon())) {
		                throw new EntityNotFoundException("Hóa đơn không còn tồn tại trong Repository!");
		            }
		            //18. Kiểm tra tất cả vé còn hiệu lực đều tồn tại
		            //19. trước khi bắt đầu thay đổi trạng thái
		            for (VeXemPhim ve : veHienTai) {
		                if (ve.kiemTraVeDaDat()
		                        && !veRepository.existsById(ve.getMaVe())) {
		                    throw new EntityNotFoundException(
		                            "Không tìm thấy vé để cập nhật: " + ve.getMaVe());
		                }
		            }
		         // Ghi nhận trạng thái ban đầu để rollback nếu một lần cập nhật thất bại.
		            List<VeRollback> cacVeDaHuy = new ArrayList<>();
		            TrangThaiHoaDon trangThaiBanDau = hoaDonHienTai.getTrangThai();
		            try {
		                for (VeXemPhim ve : veHienTai) {
		                    if (ve.kiemTraVeDaDat()) {
		                        VeXemPhim.RollbackToken token = ve.huyVeVaTaoRollbackToken();
		                        // Ghi nhận token trước khi cập nhật Repository.
		                        cacVeDaHuy.add(new VeRollback(ve, token));
		                        veRepository.update(ve.getMaVe(), ve);
		                    }
		                }
		                hoaDonHienTai.capNhatTrangThai(TrangThaiHoaDon.DA_HUY);
		                hoaDonRepository.update( hoaDonHienTai.getMaHoaDon(), hoaDonHienTai);
		            } catch (EntityNotFoundException | RuntimeException loiGoc) {
		                khoiPhucCacVeSauRollback(cacVeDaHuy, loiGoc);
		                khoiPhucHoaDonSauRollback(hoaDonHienTai, trangThaiBanDau, loiGoc);

		                throw loiGoc;
		            }
	
		        } finally {
		            //22. Giải phóng khóa ghế
		            for (int i = khoaDaGiu.size() - 1; i >= 0; i--) {
		                khoaDaGiu.get(i).unlock();
		            }
		        }
	
        } finally {
            //23. Giải phóng khóa hóa đơn
            khoaHoaDon.unlock();
        }
        }
        //24. Chỉ phát sự kiện sau khi toàn bộ khóa phối hợp, khóa hóa đơn và khóa ghế đã được giải phóng.
        phatSuKienAnToan(NotificationType.HUY_VE, maDonHopLe, khachHang.getEmail());
	}
    /**
     * Hủy riêng một vé thuộc hóa đơn chưa thanh toán.
     *
     * Tiền điều kiện:
     * - Khách hàng không được null.
     * - Mã vé phải hợp lệ và vé phải tồn tại.
     * - Vé thuộc khách hàng yêu cầu hủy.
     * - Vé đang ở trạng thái DA_DAT.
     * - Hóa đơn chứa vé ở trạng thái CHUA_THANH_TOAN.
     * - Suất chiếu của vé chưa bắt đầu.
     *
     * Hậu điều kiện:
     * - Vé được chuyển sang trạng thái DA_HUY.
     * - Nếu hóa đơn còn vé hiệu lực, trạng thái hóa đơn
     *   vẫn là CHUA_THANH_TOAN.
     * - Nếu không còn vé hiệu lực, hóa đơn chuyển sang DA_HUY.
     * - Khóa hóa đơn và khóa ghế luôn được giải phóng.
     * - Phát sự kiện HUY_VE sau khi lưu thành công và đã giải phóng mọi khóa
     *
     * Lưu ý:
	 * - InMemoryRepository không hỗ trợ transaction gồm nhiều thao tác.
	 * - BookingService thực hiện rollback thủ công cho các thay đổi đã thực hiện.
	 * - Nếu rollback tiếp tục thất bại, lỗi hoàn tác được lưu trong suppressed exceptions.
     * @param maVe mã vé cần hủy
     * @param khachHang khách hàng yêu cầu hủy
     * @throws EntityNotFoundException nếu không tìm thấy vé
     *         hoặc hóa đơn chứa vé
     * @throws BookingNotAllowedException nếu không đủ điều kiện hủy
     * @throws NullPointerException nếu khách hàng là null
     * @throws IllegalArgumentException nếu mã vé không hợp lệ
     */
    public void huyVe(String maVe, KhachHang khachHang)
            throws EntityNotFoundException, BookingNotAllowedException {
        // 1. Kiểm tra khách hàng
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        // 2. Chuẩn hóa mã vé
        String maVeHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maVe, "Mã vé");
        String maHoaDon;
        // Thứ tự khóa: BookingOperationCoordinator (Read Lock) -> KHOA_HOA_DON -> SeatLockManager
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
        // 3. Tìm vé
        VeXemPhim veBanDau = veRepository.findById(maVeHopLe)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy vé: " + maVeHopLe));
        // 4. Tìm hóa đơn chứa vé
        List<? extends HoaDon> danhSachHoaDon =
                hoaDonRepository.findAllBy(hoaDon ->
                        hoaDon.getDanhSachVe().stream().anyMatch(ve ->maVeHopLe.equals(ve.getMaVe())));
        if (danhSachHoaDon.isEmpty()) {
            throw new EntityNotFoundException("Không tìm thấy hóa đơn chứa vé: " + maVeHopLe);
        }
        // Mỗi vé chỉ được thuộc một hóa đơn
        if (danhSachHoaDon.size() != 1) {
            throw new BookingNotAllowedException("Dữ liệu vé thuộc nhiều hóa đơn không hợp lệ!");
        }
        maHoaDon = danhSachHoaDon.get(0).getMaHoaDon();
        // 5. Lấy khóa hóa đơn
        ReentrantLock khoaHoaDon = layKhoaHoaDon(maHoaDon);
        khoaHoaDon.lock();
        try {
            // 6. Đọc lại hóa đơn sau khi lấy khóa
            HoaDon hoaDon = layChiTietDon(maHoaDon);
            // 7. Kiểm tra hóa đơn thuộc khách hàng
            if (hoaDon.getKhachHang() == null
                    || !hoaDon.getKhachHang().equals(khachHang)) {
                throw new BookingNotAllowedException(
                        "Khách hàng không có quyền hủy vé này!");
            }
            // 8. Kiểm tra hóa đơn chưa thanh toán
            if (hoaDon.getTrangThai()
                    != TrangThaiHoaDon.CHUA_THANH_TOAN) {
                throw new BookingNotAllowedException(
                        "Chỉ được hủy vé thuộc hóa đơn chưa thanh toán!");
            }
            // 9. Kiểm tra vé vẫn thuộc hóa đơn
            boolean veThuocHoaDon = hoaDon.getDanhSachVe().stream()
                    .anyMatch(ve ->maVeHopLe.equals(ve.getMaVe()));
            if (!veThuocHoaDon) {
                throw new BookingNotAllowedException("Vé không còn thuộc hóa đơn này!");
            }
            // 10. Lấy khóa ghế tương ứng với vé
            ReentrantLock khoaGhe = SeatLockManager.layKhoa(
                    veBanDau.getSuatChieu().getMaSuatChieu(),
                    veBanDau.getGhe().getMaGhe());
            khoaGhe.lock();
            try {
                // 11. Đọc lại vé sau khi đã có khóa ghế
                VeXemPhim veHienTai =
                        veRepository.findById(maVeHopLe).orElseThrow(() ->
                                        new EntityNotFoundException("Vé không còn tồn tại: "+ maVeHopLe));
                // 12. Kiểm tra quyền sở hữu vé
                if (veHienTai.getKhachHang() == null
                        || !veHienTai.getKhachHang().equals(khachHang)) {
                    throw new BookingNotAllowedException("Khách hàng không có quyền hủy vé này!");
                }
                // 13. Kiểm tra trạng thái vé
                if (!veHienTai.kiemTraVeDaDat()) {
                    throw new BookingNotAllowedException("Chỉ được hủy vé đang ở trạng thái DA_DAT!");
                }
                // 14. Kiểm tra thời gian suất chiếu
                SuatChieu suatChieu = veHienTai.getSuatChieu();
                if (suatChieu == null
                        || suatChieu.getThoiGianBatDau() == null
                        || !suatChieu.getThoiGianBatDau().isAfter(LocalDateTime.now())) {
                    throw new BookingNotAllowedException("Không thể hủy vé khi suất chiếu đã bắt đầu!");
                }
                // 15. Kiểm tra dữ liệu Repository trước khi cập nhật
                if (!hoaDonRepository.existsById(maHoaDon)) {
                    throw new EntityNotFoundException("Hóa đơn không còn tồn tại!");
                }
                if (!veRepository.existsById(maVeHopLe)) {
                    throw new EntityNotFoundException("Vé không còn tồn tại trong Repository!");
                }
                // Ghi nhận trạng thái ban đầu trước khi thay đổi dữ liệu.
                TrangThaiHoaDon trangThaiBanDau =hoaDon.getTrangThai();
                	VeXemPhim.RollbackToken rollbackToken = null;
                	try {
                	    rollbackToken = veHienTai.huyVeVaTaoRollbackToken();
                	    veRepository.update(maVeHopLe, veHienTai);
                	    if (hoaDon.getSoLuongVeConHieuLuc() == 0) {
                	        hoaDon.capNhatTrangThai(TrangThaiHoaDon.DA_HUY);
                	    }
                	    hoaDonRepository.update(maHoaDon, hoaDon);
                	} catch (EntityNotFoundException | RuntimeException loiGoc) {
                	    if (rollbackToken != null) { khoiPhucVeSauRollback(veHienTai,rollbackToken, loiGoc);
                	    }
                	    khoiPhucHoaDonSauRollback( hoaDon, trangThaiBanDau,loiGoc );
                	    throw loiGoc;
                	}
            } finally {
                // 20. Luôn giải phóng khóa ghế
                khoaGhe.unlock();
            }
        } finally {
            // 21. Luôn giải phóng khóa hóa đơn
            khoaHoaDon.unlock();
        }
        }
        // Phát sự kiện hủy vé sau khi đã giải phóng toàn bộ khóa phối hợp, khóa hóa đơn và khóa ghế.
        phatSuKienAnToan(NotificationType.HUY_VE, maHoaDon, khachHang.getEmail());
    }
    // Tìm ghế trong danh sách ghế vật lý của phòng thuộc suất chiếu.
    private Ghe timGheTrongPhong(SuatChieu suatChieu, String maGhe) {
        if (suatChieu.getPhongChieu() == null)
            return null;
        for (Ghe ghe : suatChieu.getPhongChieu().getDanhSachGhe()) 
            if (maGhe.equals(ghe.getMaGhe())) 
                return ghe;
        return null;
    }

    /** Lấy tập mã ghế đang có vé hiệu lực bằng một lần quét Repository. */
    private Set<String> layMaGheDaDat(SuatChieu suatChieu) {
        String maSuatChieu = suatChieu.getMaSuatChieu();
        List<? extends VeXemPhim> cacVe = veRepository.findAllBy(ve -> ve.kiemTraVeDaDat() && ve.getSuatChieu() != null && maSuatChieu.equals(ve.getSuatChieu().getMaSuatChieu()));
        Set<String> ketQua = new HashSet<>();
        for (VeXemPhim ve : cacVe) if (ve.getGhe() != null) ketQua.add(ve.getGhe().getMaGhe());
        return ketQua;
    }

    /** Kiểm tra ghế có còn trống theo tập ghế đã đặt. */
    private boolean gheConTrong(Set<String> maGheDaDat, String maGhe) {
        return !maGheDaDat.contains(maGhe);
    }

    /** Ghi nhận lỗi rollback nhưng luôn giữ ngoại lệ nghiệp vụ ban đầu. */
    private void ghiNhanLoiHoanTac(Throwable loiGoc, Throwable loiHoanTac, String nguCanh) {
        if (loiHoanTac != loiGoc) loiGoc.addSuppressed(loiHoanTac);
        LOGGER.log(Level.SEVERE, nguCanh, loiHoanTac);
    }

    /**
     * Khôi phục một vé bằng token của đúng thao tác hủy vé.
     */
    private void khoiPhucVeSauRollback(VeXemPhim ve, VeXemPhim.RollbackToken token,Throwable loiGoc) {
        try {
            ve.khoiPhucTrangThaiSauRollback(token);
            veRepository.update(ve.getMaVe(), ve);
        } catch (EntityNotFoundException | RuntimeException loiHoanTac) {
            ghiNhanLoiHoanTac( loiGoc,loiHoanTac,"Không thể rollback vé " + ve.getMaVe());
        }
    }

    /**
     * Khôi phục các vé theo thứ tự ngược với thứ tự cập nhật.
     */
    private void khoiPhucCacVeSauRollback(List<VeRollback> danhSachVe,Throwable loiGoc) {
        for (int i = danhSachVe.size() - 1; i >= 0; i--) {
            VeRollback rollback = danhSachVe.get(i);
            khoiPhucVeSauRollback( rollback.ve(), rollback.token(), loiGoc);
        }
    }

    /** Khôi phục trạng thái hóa đơn nếu thao tác đã thay đổi trạng thái đó. */
    private void khoiPhucHoaDonSauRollback(HoaDon hoaDon, TrangThaiHoaDon trangThaiBanDau, Throwable loiGoc) {
        if (hoaDon.getTrangThai() == trangThaiBanDau) return;
        try {
            hoaDon.capNhatTrangThai(trangThaiBanDau);
            hoaDonRepository.update(hoaDon.getMaHoaDon(), hoaDon);
        } catch (EntityNotFoundException | RuntimeException loiHoanTac) {
            ghiNhanLoiHoanTac(loiGoc, loiHoanTac, "Không thể rollback hóa đơn " + hoaDon.getMaHoaDon());
        }
    }

    /** Xóa những vé đã lưu thành công khi thao tác tạo đơn thất bại. */
    private void xoaCacVeDaLuu(List<String> danhSachMaVe, Throwable loiGoc) {
        for (int i = danhSachMaVe.size() - 1; i >= 0; i--) {
            try {
            	if (!veRepository.deleteById(danhSachMaVe.get(i))) 
            		throw new IllegalStateException("Không tìm thấy vé cần xóa khi rollback: " + danhSachMaVe.get(i));
            } catch (RuntimeException loiHoanTac) {
                ghiNhanLoiHoanTac(loiGoc, loiHoanTac, "Không thể xóa vé khi rollback: " + danhSachMaVe.get(i));
            }
        }
    }
    /** Tạo snapshot khi bên gọi đang giữ khóa hóa đơn tương ứng. */
    private BookingSnapshot taoBookingSnapshot(HoaDon hoaDon) {
        Objects.requireNonNull(hoaDon, "Hóa đơn không được null!");
        List<VeXemPhim> veTrongDon = hoaDon.getDanhSachVe();
        if (veTrongDon.isEmpty()) throw new IllegalStateException("Hóa đơn không có vé!");
        String maSuatChieu = veTrongDon.get(0).getSuatChieu().getMaSuatChieu();
        List<TicketSnapshot> danhSachVe = new ArrayList<>();
        BigDecimal tongTien = BigDecimal.ZERO;
        for (VeXemPhim ve : veTrongDon) {
            if (!maSuatChieu.equals(ve.getSuatChieu().getMaSuatChieu())) throw new IllegalStateException("Hóa đơn chứa vé thuộc nhiều suất chiếu!");
            danhSachVe.add(new TicketSnapshot(ve.getMaVe(), ve.getGhe().getMaGhe(), ve.getGiaVe(), ve.getTrangThai().name()));
            if (ve.kiemTraVeDaDat()) tongTien = tongTien.add(ve.getGiaVe());
        }
        return new BookingSnapshot(hoaDon.getMaHoaDon(), maSuatChieu, hoaDon.getKhachHang().getId(), hoaDon.getNgayTao(), hoaDon.getTrangThai().name(), tongTien, danhSachVe);
    }
    /**
     * Phát sự kiện đặt hoặc hủy vé một cách an toàn.
     *
     * Nếu Publisher phát sinh lỗi trong quá trình xử lý sự kiện,
     * lỗi sẽ được ghi log và không làm thay đổi kết quả nghiệp vụ
     * đặt hoặc hủy vé đã hoàn tất.
     *
     * @param loai loại sự kiện cần phát
     * @param maHoaDon mã hóa đơn liên quan
     * @param email email khách hàng nhận thông báo
     */
    private void phatSuKienAnToan(NotificationType loai, String maHoaDon, String email) {
        try {
            eventPublisher.phatSuKien(new BookingEvent(loai, maHoaDon, email));
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Không thể phát sự kiện " + loai + " cho hóa đơn " + maHoaDon, e);
        }
    }
    
}
