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

/**
 * Dịch vụ quản lý phiên đăng nhập bằng Bearer Token ngẫu nhiên lưu trong bộ nhớ.
 *
 * Quy ước bảo mật:
 * - Sinh token ngẫu nhiên 32 byte bằng {@link SecureRandom} (mã hóa Base64 URL-safe), không phải JWT.
 * - Chỉ lưu giá trị băm SHA-256 của token làm khóa trong {@link ConcurrentHashMap}, không lưu token gốc.
 * - Mỗi phiên chỉ lưu mã tài khoản và thời điểm hết hạn (mặc định 2 giờ = 7200 giây), không lưu mật khẩu.
 * - Tự động dọn dẹp phiên hết hạn khi tạo phiên mới và thu hồi sạch phiên của tài khoản bị khóa/xóa.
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
     * Tạo mới một Bearer Token cho người dùng đang hoạt động và lưu bản băm SHA-256 của token.
     *
     * @param nguoiDung người dùng đã xác thực thành công
     * @return chuỗi Bearer Token ngẫu nhiên (chỉ trả về một lần cho client)
     * @throws NullPointerException nếu nguoiDung là null
     * @throws IllegalStateException nếu tài khoản không ở trạng thái hoạt động
     */
    public String taoToken(NguoiDung nguoiDung) {
        Objects.requireNonNull(nguoiDung, "Người dùng không được null!");
        if (!nguoiDung.isTaiKhoanHoatDong()) {
            throw new IllegalStateException("Không thể cấp token cho tài khoản không hoạt động!");
        }

        donDepPhienHetHan();
        Instant hetHanLuc = clock.instant().plus(thoiHanToken);
        ThongTinPhien thongTinPhien = new ThongTinPhien(nguoiDung.getId(), hetHanLuc);

        String token;
        String tokenHash;
        do {
            token = sinhChuoiNgauNhien();
            tokenHash = bamSha256(token);
        } while (danhSachPhien.putIfAbsent(tokenHash, thongTinPhien) != null);

        return token;
    }

    /**
     * Xác thực Bearer Token và trả về đối tượng người dùng hiện tại nếu phiên còn hợp lệ.
     *
     * Token hết hạn sẽ bị xóa khỏi bộ nhớ; tài khoản đã bị xóa hoặc bị khóa/ngừng hoạt động
     * sẽ bị từ chối và toàn bộ token của tài khoản đó sẽ bị thu hồi ngay lập tức.
     *
     * @param token chuỗi token lấy từ header Authorization
     * @return Optional chứa người dùng hợp lệ, hoặc Optional rỗng nếu token không hợp lệ/hết hạn
     */
    public Optional<NguoiDung> xacThucToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        String tokenHash = bamSha256(token.trim());
        ThongTinPhien phien = danhSachPhien.get(tokenHash);
        if (phien == null) {
            return Optional.empty();
        }

        if (!phien.hetHanLuc().isAfter(clock.instant())) {
            danhSachPhien.remove(tokenHash, phien);
            return Optional.empty();
        }

        Optional<NguoiDung> nguoiDungOpt = nguoiDungRepository.findById(phien.maTaiKhoan());
        if (nguoiDungOpt.isEmpty() || !nguoiDungOpt.get().isTaiKhoanHoatDong()) {
            thuHoiTatCaTokenCuaTaiKhoan(phien.maTaiKhoan());
            return Optional.empty();
        }

        return nguoiDungOpt;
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
     * Thu hồi toàn bộ token đang hoạt động của một tài khoản (ví dụ sau khi đổi mật khẩu hoặc khóa tài khoản).
     *
     * @param maTaiKhoan mã tài khoản cần thu hồi tất cả phiên
     */
    public void thuHoiTatCaTokenCuaTaiKhoan(String maTaiKhoan) {
        if (maTaiKhoan == null || maTaiKhoan.isBlank()) {
            return;
        }
        String maHopLe = maTaiKhoan.trim();
        danhSachPhien.entrySet().removeIf(entry -> maHopLe.equals(entry.getValue().maTaiKhoan()));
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
     * Thông tin tối thiểu lưu cho mỗi phiên đăng nhập (không chứa mật khẩu hoặc hash mật khẩu).
     */
    private record ThongTinPhien(String maTaiKhoan, Instant hetHanLuc) {
    }
}
