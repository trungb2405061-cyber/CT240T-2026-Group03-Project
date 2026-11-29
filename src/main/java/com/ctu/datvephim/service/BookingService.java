package com.ctu.datvephim.service;

import java.util.concurrent.ConcurrentHashMap;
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
 * Xử lý nghiệp vụ đặt vé, kiểm tra ghế, tra cứu lịch sử và hủy đơn đặt vé xem phim.
 *
 * Dữ liệu được quản lý thông qua các Repository của suất chiếu, vé xem phim và đơn đặt vé.
 * Sau khi đặt hoặc hủy vé thành công, dịch vụ phát một BookingEvent qua BookingEventPublisher (Observer Pattern).
 *  Dịch vụ không biết có những Listener nào và không gửi thông báo trực tiếp.
 */
public class BookingService {
	private static final Logger LOGGER = Logger.getLogger(BookingService.class.getName());
	// Quản lý khóa cho từng hóa đơn.
	// static giúp nhiều BookingService trong cùng JVM
	// sử dụng chung một đối tượng khóa.
	private static final ConcurrentHashMap<String, ReentrantLock>
	        KHOA_HOA_DON = new ConcurrentHashMap<>();

	/**
	 * Lấy khóa tương ứng với mã hóa đơn.
	 *
	 * @param maHoaDon mã hóa đơn
	 * @return khóa dùng chung cho hóa đơn đó
	 */
	private static ReentrantLock layKhoaHoaDon(String maHoaDon) {
	    Objects.requireNonNull(
	            maHoaDon, "Mã hóa đơn không được null!");

	    return KHOA_HOA_DON.computeIfAbsent(
	            maHoaDon, key -> new ReentrantLock());
	}
    private final IGenericRepository<HoaDon, String> hoaDonRepository;
    private final IGenericRepository<VeXemPhim, String> veRepository;
    private final IGenericRepository<SuatChieu, String> suatChieuRepository;
    private final BookingEventPublisher eventPublisher;
    private final BookingOperationCoordinator coordinator;
    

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
	 * 1. Tạo đơn đặt vé cho một hoặc nhiều ghế của cùng suất chiếu.
	 *
	 * Tiền điều kiện:
	 * - Khách hàng tồn tại và tài khoản đang hoạt động.
	 * - Suất chiếu đáp ứng các điều kiện đặt vé.
	 * - Danh sách ghế không null, không rỗng và không trùng mã.
	 * - Các ghế thuộc phòng chiếu và còn trống.
	 *
	 * Hậu điều kiện:
	 * - Nếu thành công, tạo hóa đơn và các vé tương ứng.
	 * - Giá vé bằng giá suất chiếu cộng phụ phí ghế.
	 * - Các ghế được khóa trong quá trình kiểm tra và lưu.
	 * - Nếu lưu thất bại, yêu cầu rollback các vé đã lưu.
	 * - Luôn giải phóng các khóa đã chiếm.
	 * - Phát sự kiện DAT_VE_THANH_CONG sau khi lưu thành công và đã giải phóng mọi khóa.
	 *
	 * @param khachHang khách hàng đặt vé
	 * @param maSuatChieu mã suất chiếu
	 * @param danhSachMaGhe danh sách mã ghế cần đặt
	 * @return hóa đơn vừa tạo
	 * @throws EntityNotFoundException nếu không tìm thấy suất chiếu hoặc ghế
	 * @throws BookingNotAllowedException nếu không đủ điều kiện đặt vé
	 * @throws SeatUnavailableException nếu ghế đã được đặt
	 * @throws DuplicateKeyException nếu khóa dữ liệu bị trùng
	 * @throws IllegalArgumentException nếu danh sách ghế không hợp lệ
	 */
	public HoaDon taoDonDatVe(
	        KhachHang khachHang,
	        String maSuatChieu,
	        List<String> danhSachMaGhe)
	        throws EntityNotFoundException,
	               BookingNotAllowedException,
	               SeatUnavailableException,
	               DuplicateKeyException {
	
	    // 1. Kiểm tra khách hàng
	    Objects.requireNonNull(
	            khachHang, "Khách hàng không được null!");
	
	    if (!khachHang.isTaiKhoanHoatDong()) {
	        throw new BookingNotAllowedException(
	                "Tài khoản khách hàng không hoạt động!");
	    }
	
	    // 2. Kiểm tra danh sách ghế đầu vào
	    if (danhSachMaGhe == null || danhSachMaGhe.isEmpty()) {
	        throw new IllegalArgumentException(
	                "Danh sách ghế không được rỗng!");
	    }
	
	    // 3. Kiểm tra mã suất chiếu
	    String maSuatHopLe =
	            ValidationUtils.kiemTraChuoiBatBuoc(
	                    maSuatChieu, "Mã suất chiếu");

	    HoaDon hoaDon;
	    // Thứ tự khóa: BookingOperationCoordinator (Read Lock) -> SeatLockManager (đã sắp xếp)
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        // 4. Tìm suất chiếu
	        SuatChieu suatChieu =
	                suatChieuRepository.findById(maSuatHopLe).orElseThrow(() ->
	                                new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));

	        // 5. Kiểm tra điều kiện đặt vé
	        kiemTraDieuKienDatVe(suatChieu);

	        // 6. Chuẩn hóa, kiểm tra mã ghế trùng và sắp xếp để tránh deadlock
	        Set<String> maGheDaChon = new HashSet<>();
	        List<String> danhSachMaHopLe = new ArrayList<>();

	        for (String maGhe : danhSachMaGhe) {
	            String maGheHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
	            if (!maGheDaChon.add(maGheHopLe)) {
	                throw new IllegalArgumentException("Ghế bị chọn trùng: " + maGheHopLe);
	            }
	            danhSachMaHopLe.add(maGheHopLe);
	        }
	        Collections.sort(danhSachMaHopLe);

	        // 7. Lấy các đối tượng khóa ghế theo thứ tự đã sắp xếp
	        List<ReentrantLock> danhSachKhoa = new ArrayList<>();
	        for (String maGhe : danhSachMaHopLe) {
	            ReentrantLock khoa = SeatLockManager.layKhoa(maSuatHopLe, maGhe);
	            danhSachKhoa.add(khoa);
	        }

	        // 8. Theo dõi các khóa ghế đã chiếm
	        List<ReentrantLock> khoaDaGiu = new ArrayList<>();
	        try {
	            // 9. Chiếm tất cả khóa ghế theo thứ tự cố định
	            for (ReentrantLock khoa : danhSachKhoa) {
	                khoa.lock();
	                khoaDaGiu.add(khoa);
	            }
	            // 10. Kiểm tra lại điều kiện khi đã có khóa
	            kiemTraDieuKienDatVe(suatChieu);
	            PhongChieu phongChieu = suatChieu.getPhongChieu();
	            LocalDateTime thoiDiemDat = LocalDateTime.now();
	            // 11. Kiểm tra từng ghế khi đang giữ khóa
	            List<Ghe> gheDaChon = new ArrayList<>();
	            for (String maGhe : danhSachMaHopLe) {
	                Ghe ghe = timGheTrongPhong(suatChieu, maGhe);
	                if (ghe == null) {
	                    throw new EntityNotFoundException("Không tìm thấy ghế trong phòng chiếu: " + maGhe);
	                }
	                if (!phongChieu.equals(ghe.getPhongChieu())) {
	                    throw new BookingNotAllowedException("Ghế không thuộc phòng của suất chiếu!");
	                }
	                // Quan trọng: kiểm tra ghế sau khi chiếm khóa
	                if (!gheConTrong(suatChieu, maGhe)) {
	                    throw new SeatUnavailableException("Ghế đã được đặt: " + maGhe);
	                }
	                gheDaChon.add(ghe);
	            }
	            // 12. Tạo hóa đơn trong bộ nhớ
	            hoaDon = new HoaDon(UUID.randomUUID().toString(), thoiDiemDat, khachHang, TrangThaiHoaDon.CHUA_THANH_TOAN);
	            // 13. Tạo các vé trong bộ nhớ
	            List<VeXemPhim> veMoi = new ArrayList<>();
	            for (Ghe ghe : gheDaChon) {
	                BigDecimal giaVe = suatChieu.getGiaVe().add(ghe.getPhuPhi());
	                VeXemPhim ve = new VeXemPhim(UUID.randomUUID().toString(), suatChieu, ghe, thoiDiemDat, khachHang, giaVe);
	                hoaDon.themVe(ve);
	                veMoi.add(ve);
	            }
	            // 14. Lưu dữ liệu khi vẫn đang giữ khóa
	            List<String> maVeDaLuu = new ArrayList<>();
	            try {
	                for (VeXemPhim ve : veMoi) {
	                    veRepository.save(ve.getMaVe(), ve);
	                    maVeDaLuu.add(ve.getMaVe());
	                }
	                hoaDonRepository.save(hoaDon.getMaHoaDon(), hoaDon);
	            } catch (DuplicateKeyException e) {
	                xoaCacVeDaLuu(maVeDaLuu);
	                throw e;
	            } catch (RuntimeException e) {
	                xoaCacVeDaLuu(maVeDaLuu);
	                throw e;
	            }
	        } finally {
	            // 15. Giải phóng tất cả khóa ghế đã chiếm theo thứ tự ngược lại
	            for (int i = khoaDaGiu.size() - 1; i >= 0; i--) {
	                khoaDaGiu.get(i).unlock();
	            }
	        }
	    }

	    // 16. Phát sự kiện sau khi đã giải phóng toàn bộ khóa phối hợp và khóa ghế.
	    phatSuKienAnToan(NotificationType.DAT_VE_THANH_CONG, hoaDon.getMaHoaDon(), khachHang.getEmail());
	    return hoaDon;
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
	            ValidationUtils.kiemTraChuoiBatBuoc(
	                    maSuatChieu, "Mã suất chiếu");
	
	    String maGheHopLe =
	            ValidationUtils.kiemTraChuoiBatBuoc(
	                    maGhe, "Mã ghế");
	
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        SuatChieu suatChieu =
	                suatChieuRepository.findById(maSuatHopLe)
	                        .orElseThrow(() ->
	                                new EntityNotFoundException(
	                                        "Không tìm thấy suất chiếu: "
	                                                + maSuatHopLe));
	
	        // Kiểm tra các điều kiện nghiệp vụ của suất chiếu
	        kiemTraDieuKienDatVe(suatChieu);
	
	        // Kiểm tra ghế có tồn tại trong phòng chiếu không
	        if (timGheTrongPhong(suatChieu, maGheHopLe) == null)
	            throw new EntityNotFoundException(
	                    "Không tìm thấy ghế trong phòng chiếu: "
	                            + maGheHopLe);
	
	        // Kiểm tra ghế có còn trống không
	        return gheConTrong(suatChieu, maGheHopLe);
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
	        throws EntityNotFoundException,
	               BookingNotAllowedException {
	
	    // Kiểm tra mã suất chiếu đầu vào
	    String maSuatHopLe =
	            ValidationUtils.kiemTraChuoiBatBuoc(
	                    maSuatChieu, "Mã suất chiếu");
	
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        // Tìm suất chiếu
	        SuatChieu suatChieu =
	                suatChieuRepository.findById(maSuatHopLe)
	                        .orElseThrow(() ->
	                                new EntityNotFoundException(
	                                        "Không tìm thấy suất chiếu: "
	                                                + maSuatHopLe));
	
	        // Kiểm tra điều kiện đặt vé bằng phương thức chung
	        kiemTraDieuKienDatVe(suatChieu);
	
	        // Lấy phòng chiếu
	        PhongChieu phongChieu = suatChieu.getPhongChieu();
	
	        // Danh sách dùng để chứa các ghế còn trống
	        List<Ghe> danhSachGheTrong = new ArrayList<>();
	
	        // Duyệt qua từng ghế trong phòng chiếu
	        for (Ghe ghe : phongChieu.getDanhSachGhe()) {
	
	            if (gheConTrong(suatChieu, ghe.getMaGhe())) {
	                danhSachGheTrong.add(ghe);
	            }
	        }
	
	        // Trả về danh sách không cho phép chỉnh sửa
	        return Collections.unmodifiableList(danhSachGheTrong);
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
     * - Repository hiện tại chưa hỗ trợ giao dịch nguyên tử.
     * - Nếu cập nhật dữ liệu thất bại giữa chừng, phương thức
     *   chưa bảo đảm hoàn tác toàn bộ thay đổi.
     *
     * @param maDon mã hóa đơn cần hủy
     * @param khachHang khách hàng yêu cầu hủy
     * @throws EntityNotFoundException nếu không tìm thấy hóa đơn
     * @throws BookingNotAllowedException nếu không đủ điều kiện hủy
     * @throws NullPointerException nếu khách hàng là null
     * @throws IllegalArgumentException nếu mã đơn không hợp lệ
     */
    public void huyDonDatVe(String maDon, KhachHang khachHang)
            throws EntityNotFoundException, BookingNotAllowedException {

        // 1. Kiểm tra khách hàng
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");

        // 2. Kiểm tra và chuẩn hóa mã hóa đơn
        String maDonHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDon, "Mã đơn đặt vé");

        // Thứ tự khóa: BookingOperationCoordinator (Read Lock) -> KHOA_HOA_DON -> SeatLockManager (đã sắp xếp)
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
	        // 9. Sắp xếp vé theo mã suất chiếu, sau đó theo mã ghế
	        danhSachVe.sort((ve1, ve2) -> {
	            String maSuat1 =ve1.getSuatChieu().getMaSuatChieu();
	            String maSuat2 =ve2.getSuatChieu().getMaSuatChieu();
	            int ketQua = maSuat1.compareTo(maSuat2);
	
	            if (ketQua != 0) {
	                return ketQua;
	            }
	            return ve1.getGhe().getMaGhe().compareTo(ve2.getGhe().getMaGhe());
	        });
	
	        // 10. Xác định các khóa cần sử dụng
	        List<ReentrantLock> danhSachKhoa =new ArrayList<>();
	
	        for (VeXemPhim ve : danhSachVe) {
	            ReentrantLock khoa = SeatLockManager.layKhoa(
	                    ve.getSuatChieu().getMaSuatChieu(),
	                    ve.getGhe().getMaGhe());
	
	            if (!danhSachKhoa.contains(khoa)) {
	                danhSachKhoa.add(khoa);
	            }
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
	            // 20. Hủy các vé đang được đặt
	            for (VeXemPhim ve : veHienTai) {
	                if (ve.kiemTraVeDaDat()) {ve.huyVe();
	                    veRepository.update(ve.getMaVe(), ve);
	                }
	            }
	
	            // 21. Cập nhật trạng thái hóa đơn
	            hoaDonHienTai.capNhatTrangThai(TrangThaiHoaDon.DA_HUY);
	            hoaDonRepository.update(
	                    hoaDonHienTai.getMaHoaDon(),
	                    hoaDonHienTai);
	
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
     * - Repository hiện tại chưa hỗ trợ transaction.
     * - Nếu cập nhật dữ liệu thất bại, chưa bảo đảm
     *   rollback hoàn toàn các thay đổi trên đối tượng.
     *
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
                // 16. Hủy vé
                veHienTai.huyVe();
                // 17. Cập nhật vé vào Repository
                veRepository.update(maVeHopLe, veHienTai);
                // 18. Cập nhật trạng thái hóa đơn
                if (hoaDon.getSoLuongVeConHieuLuc() == 0) {
                    hoaDon.capNhatTrangThai(TrangThaiHoaDon.DA_HUY);
                }
                // 19. Lưu trạng thái hóa đơn
                hoaDonRepository.update(maHoaDon, hoaDon);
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

    // Kiểm tra ghế chưa có vé đang được đặt trong suất chiếu.
    private boolean gheConTrong(SuatChieu suatChieu, String maGhe) {
        String maSuatChieu = suatChieu.getMaSuatChieu();
        List<? extends VeXemPhim> veTrung = veRepository.findAllBy(
        		ve -> ve.kiemTraVeDaDat() && maSuatChieu.equals(ve.getSuatChieu().getMaSuatChieu()) && maGhe.equals(ve.getGhe().getMaGhe()));
        return veTrung.isEmpty();
    }

    // Xóa các vé đã lưu trong lần đặt vé đang bị thất bại.
    private void xoaCacVeDaLuu(List<String> danhSachMaVe) {
        for (String maVe : danhSachMaVe) 
            veRepository.deleteById(maVe);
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
