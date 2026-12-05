package com.ctu.datvephim.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.service.AuthService.KetQuaXacThuc;

/**
 * Quản lý phiên đăng nhập bằng Bearer Token ngẫu nhiên lưu trong bộ nhớ.
 *
 * Token được sinh bằng SecureRandom và chỉ lưu giá trị băm SHA-256.
 * Mỗi phiên chứa mã tài khoản, phiên bản xác thực và thời điểm hết hạn.
 * Token chỉ hợp lệ khi tài khoản còn hoạt động và phiên bản xác thực khớp.
 * Phiên hết hạn được dọn khi cấp token mới hoặc khi được kiểm tra.
 * Thay đổi mật khẩu hoặc trạng thái tài khoản làm mất hiệu lực các phiên cũ.
 */
public class SessionTokenService {

    /** Thời hạn mặc định của token phiên đăng nhập: 2 giờ (7200 giây). */
    public static final Duration THOI_HAN_MAC_DINH = Duration.ofHours(2);

    private static final int DO_DAI_TOKEN_BYTES = 32;
    private static final String BEARER_PREFIX = "bearer ";

    private final IGenericRepository<NguoiDung, String> nguoiDungRepository;
    private final Clock clock;
    private final Duration thoiHanToken;
    private final SecureRandom secureRandom = new SecureRandom();
    private final ConcurrentHashMap<String, ThongTinPhien> danhSachPhien = new ConcurrentHashMap<>();

    /**
     * Khởi tạo dịch vụ quản lý phiên với đồng hồ hệ thống và thời hạn mặc định 2 giờ.
     *
     * @param nguoiDungRepository Repository người dùng dùng chung
     */
    public SessionTokenService(IGenericRepository<NguoiDung, String> nguoiDungRepository) {
        this(nguoiDungRepository, Clock.systemUTC(), THOI_HAN_MAC_DINH);
    }

    /**
     * Khởi tạo dịch vụ quản lý phiên với đồng hồ và thời hạn tùy chỉnh (hỗ trợ kiểm thử hết hạn token).
     *
     * @param nguoiDungRepository Repository người dùng dùng chung
     * @param clock đồng hồ cung cấp thời điểm hiện tại
     * @param thoiHanToken thời hạn hiệu lực của mỗi token, phải dương
     */
    public SessionTokenService(
            IGenericRepository<NguoiDung, String> nguoiDungRepository,
            Clock clock,
            Duration thoiHanToken) {
        this.nguoiDungRepository = Objects.requireNonNull(
                nguoiDungRepository, "Repository người dùng không được null!");
        this.clock = Objects.requireNonNull(clock, "Clock không được null!");
        this.thoiHanToken = Objects.requireNonNull(thoiHanToken, "Thời hạn token không được null!");
        if (thoiHanToken.isZero() || thoiHanToken.isNegative()) {
            throw new IllegalArgumentException("Thời hạn token phải lớn hơn 0!");
        }
    }

    /**
     * Cấp token cho tài khoản đã được tin cậy bởi mã nội bộ.
     * Không sử dụng phương thức này trong API đăng nhập.
     */
    public String taoToken(NguoiDung nguoiDung) {
        Objects.requireNonNull(nguoiDung, "Người dùng không được null!");
        synchronized (nguoiDung) {
            if (!nguoiDung.isTaiKhoanHoatDong()
                    || nguoiDungRepository.findById(nguoiDung.getId()).orElse(null) != nguoiDung) {
                throw new IllegalStateException("Không thể cấp token cho tài khoản không hợp lệ!");
            }
            return taoTokenNoiBo(nguoiDung, nguoiDung.getPhienBanXacThuc());
        }
    }

    /**
     * Cấp token từ một kết quả xác thực đã được xác minh.
     *
     * Kiểm tra lại tài khoản hiện hành, trạng thái hoạt động, email và phiên bản xác thực dưới Monitor Lock của tài khoản.
     * Chỉ cấp token nếu kết quả xác thực vẫn còn hợp lệ.
     *
     * @param ketQua kết quả xác thực đăng nhập
     * @return token mới được cấp
     * @throws AuthenticationException nếu thông tin xác thực không còn hợp lệ
     */
    public String taoTokenSauXacThuc(KetQuaXacThuc ketQua) throws AuthenticationException {
        NguoiDung nguoiDung = ketQua.nguoiDung();
        synchronized (nguoiDung) {
            if (nguoiDungRepository.findById(nguoiDung.getId()).orElse(null) != nguoiDung
                    || !nguoiDung.isTaiKhoanHoatDong()
                    || nguoiDung.getPhienBanXacThuc() != ketQua.phienBanXacThuc()
                    || !Objects.equals(nguoiDung.getEmail(), ketQua.email())) {
                throw new AuthenticationException("Thông tin xác thực đã thay đổi, vui lòng đăng nhập lại!");
            }
            return taoTokenNoiBo(nguoiDung, ketQua.phienBanXacThuc());
        }
    }

    /**
     * Sinh và lưu token khi đang giữ Monitor Lock của tài khoản.
     */
    private String taoTokenNoiBo(NguoiDung nguoiDung, long phienBan) {
        donDepPhienHetHan();
        Instant hetHanLuc = clock.instant().plus(thoiHanToken);
        ThongTinPhien phien = new ThongTinPhien(nguoiDung.getId(), phienBan, hetHanLuc);
        String token, tokenHash;
        do {
            token = sinhChuoiNgauNhien();
            tokenHash = bamSha256(token);
        } while (danhSachPhien.putIfAbsent(tokenHash, phien) != null);
        return token;
    }

    /**
     * Kiểm tra hiệu lực của token đăng nhập.
     *
     * Phiên phải tồn tại, chưa hết hạn và gắn với tài khoản hiện hành đang hoạt động. 
     * Phiên bản xác thực của token phải khớp với phiên bản hiện tại của tài khoản.
     *
     * Token không còn hợp lệ được loại bỏ khi phát hiện.
     *
     * Kết quả xác thực phản ánh thời điểm kiểm tra.
     * Phương thức không bảo đảm tài khoản không bị thay đổi sau khi đã trả kết quả.
     *
     * @param token token cần kiểm tra
     * @return Optional chứa tài khoản hợp lệ hoặc Optional rỗng
     */
    public Optional<NguoiDung> xacThucToken(String token) {
        if (token == null || token.isBlank())
            return Optional.empty();

        String tokenHash = bamSha256(token.trim());
        ThongTinPhien phien = danhSachPhien.get(tokenHash);
        if (phien == null)
            return Optional.empty();

        NguoiDung nguoiDung = nguoiDungRepository.findById(phien.maTaiKhoan()).orElse(null);
        if (nguoiDung == null) {
            danhSachPhien.remove(tokenHash, phien);
            return Optional.empty();
        }

        synchronized (nguoiDung) {
            if (danhSachPhien.get(tokenHash) != phien || !phien.hetHanLuc().isAfter(clock.instant())
                    || !nguoiDung.isTaiKhoanHoatDong()
                    || nguoiDung.getPhienBanXacThuc() != phien.phienBanXacThuc()
                    || nguoiDungRepository.findById(phien.maTaiKhoan()).orElse(null) != nguoiDung) {
                danhSachPhien.remove(tokenHash, phien);
                return Optional.empty();
            }
            return Optional.of(nguoiDung);
        }
    }

    /**
     * Thu hồi một token cụ thể (ví dụ khi người dùng đăng xuất).
     *
     * @param token chuỗi token cần thu hồi
     */
    public void thuHoiToken(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        danhSachPhien.remove(bamSha256(token.trim()));
    }

    /**
     * Vô hiệu hóa toàn bộ phiên đăng nhập hiện tại của tài khoản.
     *
     * Thay đổi phiên bản xác thực và loại bỏ các token của tài khoản trong phạm vi đồng bộ phù hợp.
     *
     * @param maTaiKhoan mã tài khoản cần thu hồi phiên
     */
    public void thuHoiTatCaTokenCuaTaiKhoan(String maTaiKhoan) {
        if (maTaiKhoan == null || maTaiKhoan.isBlank())
            return;

        String maHopLe = maTaiKhoan.trim();
        nguoiDungRepository.findById(maHopLe).ifPresent(nguoiDung -> {
            synchronized (nguoiDung) {
                nguoiDung.voHieuHoaPhien();
                danhSachPhien.entrySet().removeIf(entry ->
                        maHopLe.equals(entry.getValue().maTaiKhoan()));
            }
        });
    }
    
    /**
     * Loại bỏ các token thuộc phiên bản xác thực đã lỗi thời.
     *
     * Không thu hồi những token mới có phiên bản xác thực khớp với phiên bản hiện tại của tài khoản.
     *
     * @param maTaiKhoan mã tài khoản cần dọn dẹp phiên
     */
    public void donDepTokenLoiThoi(String maTaiKhoan) {
        if (maTaiKhoan == null || maTaiKhoan.isBlank())
            return;

        String maHopLe = maTaiKhoan.trim();
        nguoiDungRepository.findById(maHopLe).ifPresent(nguoiDung -> {
            synchronized (nguoiDung) {
                long phienBan = nguoiDung.getPhienBanXacThuc();
                danhSachPhien.entrySet().removeIf(entry ->
                        maHopLe.equals(entry.getValue().maTaiKhoan())
                        && entry.getValue().phienBanXacThuc() != phienBan);
            }
        });
    }

    /**
     * Lấy thời hạn hiệu lực của token tính bằng giây.
     *
     * @return thời hạn token theo giây (mặc định 7200)
     */
    public long getThoiHanGiay() {
        return thoiHanToken.toSeconds();
    }

    /**
     * Trích xuất chuỗi token từ giá trị HTTP Header {@code Authorization: Bearer <token>}.
     *
     * @param authorizationHeader giá trị header Authorization
     * @return Optional chứa token nếu đúng định dạng Bearer, ngược lại trả rỗng
     */
    public static Optional<String> trichXuatBearerToken(String authorizationHeader) {
        if (authorizationHeader == null) {
            return Optional.empty();
        }
        String giaTri = authorizationHeader.trim();
        if (giaTri.length() <= BEARER_PREFIX.length()) {
            return Optional.empty();
        }
        if (!giaTri.substring(0, BEARER_PREFIX.length()).toLowerCase(Locale.ROOT).equals(BEARER_PREFIX)) {
            return Optional.empty();
        }
        String token = giaTri.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty() || token.contains(" ")) {
            return Optional.empty();
        }
        return Optional.of(token);
    }

    private void donDepPhienHetHan() {
        Instant bayGio = clock.instant();
        danhSachPhien.entrySet().removeIf(entry -> !entry.getValue().hetHanLuc().isAfter(bayGio));
    }

    private String sinhChuoiNgauNhien() {
        byte[] bytes = new byte[DO_DAI_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String bamSha256(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Không khả dụng thuật toán SHA-256!", e);
        }
    }

    /**
     * Thông tin tối thiểu của một phiên đăng nhập.
     */
    private record ThongTinPhien(String maTaiKhoan, long phienBanXacThuc, Instant hetHanLuc) {}
}
