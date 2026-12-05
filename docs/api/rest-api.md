# Đặc tả REST API

## 1. Quy ước chung

- Base URL mặc định: http://localhost:8080
- Định dạng trao đổi dữ liệu: JSON.
- Content-Type: application/json đối với request có JSON Body.
- Xác thực: Authorization: Bearer <accessToken>.
- Ngày: YYYY-MM-DD.
- Ngày giờ: định dạng LocalDateTime ISO 8601.
- Giá tiền được biểu diễn bằng giá trị số và xử lý bằng BigDecimal tại backend.
- Các API trả danh sách có thể trả về mảng rỗng.
- HTTP 204 không có Response Body.

### Quyền truy cập

| Ký hiệu | Ý nghĩa |
| --- | --- |
| PUBLIC | Không bắt buộc đăng nhập |
| AUTH | Tài khoản đã xác thực |
| KH | Vai trò KHACH_HANG |
| QL | Vai trò QUAN_LY |

## 2. Danh sách API

### 2.1. Tra cứu phim, suất chiếu và ghế

| ID | Method | Endpoint | Quyền | Request | Response | Thành công | Lỗi chính |
| --- | --- | --- | --- | --- | --- | --- | --- |
| API01 | GET | `/api/movies` | PUBLIC | Query keyword tùy chọn | MovieResponse[] | 200 | 400 |
| API02 | GET | `/api/movies/{maPhim}` | PUBLIC | Path maPhim | MovieDetailResponse | 200 | 400, 404 |
| API03 | GET | `/api/movies/{maPhim}/showtimes` | PUBLIC | Path maPhim, query sort | SuatChieuResponse[] | 200 | 400, 404 |
| API04 | GET | `/api/showtimes/available` | PUBLIC | Query sort tùy chọn | SuatChieuResponse[] | 200 | 400 |
| API05 | GET | `/api/showtimes/{maSuatChieu}` | PUBLIC | Path maSuatChieu | SuatChieuResponse | 200 | 400, 404 |
| API06 | GET | `/api/showtimes/{maSuatChieu}/seats` | PUBLIC | Path maSuatChieu | SeatResponse[] | 200 | 400, 404, 409 |

Quy tắc:

- API phim công khai chỉ cung cấp phim đang kinh doanh.
- keyword không bắt buộc; nếu được truyền thì không được rỗng hoặc chỉ chứa khoảng trắng.
- sort chấp nhận time hoặc price, không phân biệt hoa thường và được chuẩn hóa khoảng trắng.
- Không truyền sort thì mặc định sắp xếp theo thời gian.
- Truy vấn sơ đồ ghế không có nghĩa là giữ ghế cho khách hàng.

Ví dụ:

```http
GET /api/movies?keyword=demo
GET /api/showtimes/available?sort=price
GET /api/showtimes/SC001/seats
```

Các mã định danh trong ví dụ chỉ mang tính minh họa.

### 2.2. Xác thực và tài khoản

| ID | Method | Endpoint | Quyền | Request Body | Response | Thành công | Lỗi chính |
| --- | --- | --- | --- | --- | --- | --- | --- |
| API07 | POST | `/api/auth/register` | PUBLIC | RegisterRequest | AccountResponse | 201 | 400, 409 |
| API08 | POST | `/api/auth/login` | PUBLIC | LoginRequest | LoginResponse | 200 | 400, 401 |
| API09 | POST | `/api/auth/logout` | AUTH | Không | Không | 204 | 401 |
| API10 | GET | `/api/users/me` | AUTH | Không | AccountResponse | 200 | 401 |
| API11 | PUT | `/api/users/me` | AUTH | UpdateProfileRequest | AccountResponse | 200 | 400, 401, 404, 409 |
| API12 | PUT | `/api/users/me/password` | AUTH | ChangePasswordRequest | Không | 204 | 400, 401, 404 |

Quy tắc:

- API đăng ký công khai chỉ tạo tài khoản khách hàng.
- Email phải hợp lệ và không được trùng tài khoản khác.
- Mật khẩu có ít nhất 8 ký tự.
- Mật khẩu mới phải khác mật khẩu hiện tại.
- Tài khoản hiện tại được xác định từ thông tin xác thực, không lấy mã tài khoản tùy ý từ Request Body.
- Response không trả mật khẩu hoặc giá trị băm mật khẩu.
- Token có thời hạn mặc định 2 giờ.
- Thay đổi thông tin xác thực có thể vô hiệu hóa token thuộc phiên bản xác thực cũ.
- Sau khi đăng xuất, token đã bị thu hồi không được sử dụng lại cho API bảo vệ.

Ví dụ LoginRequest:

```json
{
  "email": "customer@example.com",
  "matKhau": "YOUR_DEMO_PASSWORD"
}
```

Ví dụ LoginResponse:

```json
{
  "accessToken": "TOKEN_MINH_HOA",
  "tokenType": "Bearer",
  "expiresIn": 7200,
  "maTaiKhoan": "KH001",
  "vaiTro": "KHACH_HANG"
}
```

### 2.3. Đặt vé và quản lý đơn

| ID | Method | Endpoint | Quyền | Request | Response | Thành công | Lỗi chính |
| --- | --- | --- | --- | --- | --- | --- | --- |
| API13 | POST | `/api/bookings` | KH | CreateBookingRequest | BookingResponse | 201 | 400, 401, 403, 404, 409 |
| API14 | GET | `/api/bookings/me` | KH | Không | BookingResponse[] | 200 | 401, 403 |
| API15 | GET | `/api/bookings/{maDon}` | KH | Path maDon | BookingResponse | 200 | 400, 401, 403, 404 |
| API16 | POST | `/api/bookings/{maDon}/cancel` | KH | Path maDon | BookingResponse | 200 | 400, 401, 403, 404, 409 |

Tiền điều kiện đặt vé:

- Khách hàng đã xác thực và có tài khoản hoạt động.
- Suất chiếu hợp lệ, chưa bắt đầu và đáp ứng điều kiện đặt vé.
- Phim đang kinh doanh và phòng chiếu hoạt động.
- Danh sách ghế không rỗng và không trùng mã.
- Các ghế thuộc đúng phòng chiếu và chưa có vé hiệu lực.

Hậu điều kiện:

- Tạo hóa đơn và các vé tương ứng.
- Giá vé bằng giá cơ bản của suất chiếu cộng phụ phí ghế.
- Hóa đơn mới ở trạng thái CHUA_THANH_TOAN.
- Sự kiện thành công được phát sau khi hoàn tất nghiệp vụ và giải phóng khóa.

Bất biến:

- Mỗi ghế trong một suất chiếu chỉ có tối đa một vé còn hiệu lực.
- Tổng tiền hóa đơn phù hợp với dữ liệu vé.

Xử lý đồng thời:

- Trạng thái ghế được kiểm tra lại trong vùng khóa.
- Khi có tranh chấp, yêu cầu không thể đặt ghế nhận HTTP 409.
- Khi lưu trữ thất bại, thực hiện rollback trong phạm vi hỗ trợ.

Hủy đơn:

- Chỉ khách hàng sở hữu đơn được phép hủy.
- Hóa đơn phải đáp ứng điều kiện hủy, trong đó có trạng thái chưa thanh toán.
- Trạng thái hóa đơn và vé được cập nhật nhất quán.
- Không tiết lộ đơn thuộc người khác; API trả HTTP 404 khi kiểm tra quyền sở hữu không đạt.

Ví dụ CreateBookingRequest:

```json
{
  "maSuatChieu": "SC001",
  "danhSachMaGhe": ["G01", "G02"]
}
```

Ví dụ BookingResponse:

```json
{
  "maDon": "HD001",
  "maSuatChieu": "SC001",
  "maKhachHang": "KH001",
  "ngayTao": "2026-12-05T09:00:00",
  "trangThai": "CHUA_THANH_TOAN",
  "tongTien": 150000,
  "danhSachVe": [
    {
      "maVe": "V001",
      "maGhe": "G01",
      "giaVe": 70000,
      "trangThai": "DA_DAT"
    },
    {
      "maVe": "V002",
      "maGhe": "G02",
      "giaVe": 80000,
      "trangThai": "DA_DAT"
    }
  ]
}
```

Các giá trị trong JSON là ví dụ, không phải mã đơn hoặc dữ liệu được tạo sẵn trong Repository.

### 2.4. Quản lý phim

Tất cả API trong nhóm này yêu cầu vai trò QUAN_LY.

| ID | Method | Endpoint | Request | Response | Thành công | Lỗi nghiệp vụ chính |
| --- | --- | --- | --- | --- | --- | --- |
| API17 | GET | `/api/admin/movies` | Không | AdminMovieResponse[] | 200 | - |
| API18 | GET | `/api/admin/movies/{maPhim}` | Path maPhim | AdminMovieResponse | 200 | 400, 404 |
| API19 | POST | `/api/admin/movies` | CreateMovieRequest | AdminMovieResponse | 201 | 400, 409 |
| API20 | PUT | `/api/admin/movies/{maPhim}` | UpdateMovieRequest | AdminMovieResponse | 200 | 400, 404, 409 |
| API21 | POST | `/api/admin/movies/{maPhim}/deactivate` | Path maPhim | AdminMovieResponse | 200 | 400, 404, 409 |
| API22 | POST | `/api/admin/movies/{maPhim}/activate` | Path maPhim | AdminMovieResponse | 200 | 400, 404, 409 |

Quy tắc:

- Mã phim là định danh duy nhất.
- Tên phim, đạo diễn, quốc gia và ngày phát hành là các thông tin bắt buộc.
- Thời lượng phim phải lớn hơn 0.
- Phim mới ở trạng thái đang kinh doanh.
- Không thay đổi thời lượng hoặc ngừng kinh doanh nếu vi phạm các ràng buộc suất chiếu liên quan.
- Cập nhật phim phải giữ nguyên định danh, thống kê đánh giá và trạng thái kinh doanh.
- Ảnh bìa là dữ liệu tùy chọn.
- Ảnh được gửi bằng Base64 trong trường JSON hinhAnh.
- Chỉ chấp nhận JPEG hoặc PNG hợp lệ.
- Dung lượng ảnh sau giải mã tối đa 512000 byte (500 KiB).
- Chiều rộng và chiều cao tối đa 2048 pixel.
- Khi cập nhật không cung cấp ảnh mới hoặc hinhAnh là null, giữ lại ảnh hiện tại.

Ví dụ CreateMovieRequest:

```json
{
  "maPhim": "P-DEMO-NEW",
  "tenPhim": "Phim minh hoa",
  "ngayPhatHanh": "2026-12-01",
  "thoiLuong": 120,
  "tenDaoDien": "Dao dien minh hoa",
  "quocGia": "Viet Nam",
  "moTa": "Du lieu thu nghiem",
  "theLoai": [
    {
      "maTheLoai": "TL01",
      "tenTheLoai": "Hanh dong",
      "moTa": ""
    }
  ],
  "dienVien": ["Dien vien A"],
  "hinhAnh": null
}
```

UpdateMovieRequest sử dụng các trường tương tự, không có maPhim. Mã phim lấy từ Path Variable.

Khi truyền ảnh, giá trị hinhAnh là chuỗi Base64 thuần, không bao gồm tiền tố data:image/...;base64,.

### 2.5. Quản lý phòng chiếu và ghế

Tất cả API trong nhóm này yêu cầu vai trò QUAN_LY.

| ID | Method | Endpoint | Request | Response | Thành công | Lỗi nghiệp vụ chính |
| --- | --- | --- | --- | --- | --- | --- |
| API23 | GET | `/api/admin/rooms` | Không | AdminRoomResponse[] | 200 | - |
| API24 | GET | `/api/admin/rooms/{maPhong}` | Path maPhong | AdminRoomResponse | 200 | 400, 404 |
| API25 | POST | `/api/admin/rooms` | CreateRoomRequest | AdminRoomResponse | 201 | 400, 409 |
| API26 | PUT | `/api/admin/rooms/{maPhong}` | UpdateRoomRequest | AdminRoomResponse | 200 | 400, 404, 409 |
| API27 | PUT | `/api/admin/rooms/{maPhong}/status` | UpdateRoomStatusRequest | AdminRoomResponse | 200 | 400, 404, 409 |
| API28 | GET | `/api/admin/rooms/{maPhong}/seats` | Path maPhong | AdminSeatResponse[] | 200 | 400, 404 |
| API29 | POST | `/api/admin/rooms/{maPhong}/seats` | CreateSeatRequest | AdminSeatResponse | 201 | 400, 404, 409 |
| API30 | PUT | `/api/admin/rooms/{maPhong}/seats/{maGhe}` | UpdateSeatRequest | AdminSeatResponse | 200 | 400, 404, 409 |
| API31 | DELETE | `/api/admin/rooms/{maPhong}/seats/{maGhe}` | Path maPhong, maGhe | Không | 204 | 400, 404, 409 |

Quy tắc:

- Mã phòng và mã ghế phải hợp lệ.
- Ghế phải thuộc đúng phòng được chỉ định.
- Phụ phí ghế không được âm.
- Việc thay đổi phòng và ghế phải tuân thủ ràng buộc của suất chiếu và vé có liên quan.
- Không cho phép thao tác quản lý làm mất tính nhất quán của dữ liệu đặt vé.

Trạng thái phòng:

- HOAT_DONG
- BAO_TRI
- NGUNG_HOAT_DONG

Loại ghế:

- GHE_THUONG
- GHE_VIP
- GHE_DOI

Ví dụ CreateRoomRequest:

```json
{
  "maPhongChieu": "PC-DEMO",
  "tenPhongChieu": "Phong demo"
}
```

Ví dụ CreateSeatRequest:

```json
{
  "maGhe": "G-DEMO-A1",
  "soGhe": "A1",
  "loaiGhe": "GHE_VIP",
  "phuPhi": 20000
}
```

Ví dụ UpdateRoomStatusRequest:

```json
{
  "trangThai": "BAO_TRI"
}
```

### 2.6. Quản lý suất chiếu

Tất cả API trong nhóm này yêu cầu vai trò QUAN_LY.

| ID | Method | Endpoint | Request | Response | Thành công | Lỗi nghiệp vụ chính |
| --- | --- | --- | --- | --- | --- | --- |
| API32 | GET | `/api/admin/showtimes` | Không | SuatChieuResponse[] | 200 | - |
| API33 | GET | `/api/admin/showtimes/{maSuatChieu}` | Path maSuatChieu | SuatChieuResponse | 200 | 400, 404 |
| API34 | POST | `/api/admin/showtimes` | CreateShowtimeRequest | SuatChieuResponse | 201 | 400, 404, 409 |
| API35 | PUT | `/api/admin/showtimes/{maSuatChieu}/time` | UpdateShowtimeTimeRequest | SuatChieuResponse | 200 | 400, 404, 409 |
| API36 | PUT | `/api/admin/showtimes/{maSuatChieu}/price` | UpdateShowtimePriceRequest | SuatChieuResponse | 200 | 400, 404, 409 |
| API37 | PUT | `/api/admin/showtimes/{maSuatChieu}/room` | UpdateShowtimeRoomRequest | SuatChieuResponse | 200 | 400, 404, 409 |
| API38 | PUT | `/api/admin/showtimes/{maSuatChieu}/status` | UpdateShowtimeStatusRequest | SuatChieuResponse | 200 | 400, 404, 409 |
| API39 | POST | `/api/admin/showtimes/{maSuatChieu}/cancel` | Path maSuatChieu | SuatChieuResponse | 200 | 400, 404, 409 |

Quy tắc:

- Phim và phòng chiếu phải tồn tại.
- Thời gian bắt đầu của suất chiếu mới phải ở tương lai.
- Thời gian kết thúc phải sau thời gian bắt đầu.
- Khoảng thời gian chiếu không được ngắn hơn thời lượng phim.
- Giá vé cơ bản phải lớn hơn 0.
- Lịch chiếu không được trùng với suất chiếu khác theo ràng buộc nghiệp vụ.
- Thay đổi lịch, phòng, giá hoặc trạng thái phải tuân thủ các điều kiện bảo vệ vé hiện có.
- Suất chiếu mới ở trạng thái SAP_CHIEU.
- Hủy suất chiếu sử dụng endpoint cancel, không sử dụng cập nhật trạng thái DA_HUY trực tiếp.

Trạng thái suất chiếu:

- SAP_CHIEU
- DANG_CHIEU
- DA_KET_THUC
- DA_HUY

Ví dụ CreateShowtimeRequest:

```json
{
  "maSuatChieu": "SC-DEMO-NEW",
  "maPhim": "P-DEMO-NEW",
  "maPhongChieu": "PC-DEMO",
  "thoiGianBatDau": "2026-12-10T19:00:00",
  "thoiGianKetThuc": "2026-12-10T21:00:00",
  "giaVeCoBan": 80000
}
```

Khi kiểm thử thực tế, thay ngày giờ bằng thời điểm trong tương lai và sử dụng mã phim, phòng đang tồn tại.

### 2.7. Đánh giá phim

| ID | Method | Endpoint | Quyền | Request | Response | Thành công | Lỗi chính |
| --- | --- | --- | --- | --- | --- | --- | --- |
| API40 | GET | `/api/movies/{maPhim}/reviews` | PUBLIC | Path maPhim | ReviewResponse[] | 200 | 400, 404 |
| API41 | POST | `/api/movies/{maPhim}/reviews` | KH | ReviewRequest | ReviewResponse | 201 | 400, 401, 403, 404, 409 |
| API42 | PUT | `/api/reviews/{maDanhGia}` | KH | ReviewRequest | Không | 204 | 400, 401, 403, 404, 409 |
| API43 | DELETE | `/api/reviews/{maDanhGia}` | KH | Path maDanhGia | Không | 204 | 400, 401, 403, 404, 409 |

Quy tắc:

- Điểm đánh giá là số nguyên từ 1 đến 5.
- Nội dung nhận xét có thể để trống.
- Khách hàng phải có vé chưa bị hủy của phim và suất chiếu đã kết thúc mới được tạo đánh giá.
- Mỗi khách hàng không được tạo nhiều đánh giá trùng cho cùng phim.
- Khách hàng chỉ được sửa hoặc xóa đánh giá của mình.
- Truy cập đánh giá của người khác để sửa hoặc xóa trả HTTP 404.
- Sau khi thêm, sửa hoặc xóa đánh giá, thống kê của phim được cập nhật.
- Trường cuaToi trong Response phụ thuộc vào tài khoản hiện tại.

Ví dụ ReviewRequest:

```json
{
  "diem": 5,
  "noiDung": "Phim hay, noi dung hap dan"
}
```

## 3. Cấu trúc Request DTO

### 3.1. Xác thực và tài khoản

| DTO | Trường dữ liệu |
| --- | --- |
| RegisterRequest | hoTen, email, matKhau, soDienThoai, ngaySinh, diaChi, gioiTinh |
| LoginRequest | email, matKhau |
| UpdateProfileRequest | hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh |
| ChangePasswordRequest | matKhauCu, matKhauMoi |

### 3.2. Đặt vé

| DTO | Trường dữ liệu |
| --- | --- |
| CreateBookingRequest | maSuatChieu, danhSachMaGhe (mảng chuỗi) |

### 3.3. Phim

| DTO | Trường dữ liệu |
| --- | --- |
| CreateMovieRequest | maPhim, tenPhim, ngayPhatHanh, thoiLuong, tenDaoDien, quocGia, moTa, theLoai, dienVien, hinhAnh |
| UpdateMovieRequest | tenPhim, ngayPhatHanh, thoiLuong, tenDaoDien, quocGia, moTa, theLoai, dienVien, hinhAnh |
| MovieGenreRequest | maTheLoai, tenTheLoai, moTa |

theLoai là mảng MovieGenreRequest, dienVien là mảng chuỗi và hinhAnh là chuỗi Base64 hoặc null.

### 3.4. Phòng và ghế

| DTO | Trường dữ liệu |
| --- | --- |
| CreateRoomRequest | maPhongChieu, tenPhongChieu |
| UpdateRoomRequest | tenPhongChieu |
| UpdateRoomStatusRequest | trangThai |
| CreateSeatRequest | maGhe, soGhe, loaiGhe, phuPhi |
| UpdateSeatRequest | loaiGhe, phuPhi |

### 3.5. Suất chiếu

| DTO | Trường dữ liệu |
| --- | --- |
| CreateShowtimeRequest | maSuatChieu, maPhim, maPhongChieu, thoiGianBatDau, thoiGianKetThuc, giaVeCoBan |
| UpdateShowtimeTimeRequest | thoiGianBatDau, thoiGianKetThuc |
| UpdateShowtimePriceRequest | giaVeCoBan |
| UpdateShowtimeRoomRequest | maPhongChieu |
| UpdateShowtimeStatusRequest | trangThai |

### 3.6. Đánh giá

| DTO | Trường dữ liệu |
| --- | --- |
| ReviewRequest | diem (số nguyên), noiDung (chuỗi) |

## 4. Cấu trúc Response DTO

| DTO | Trường dữ liệu |
| --- | --- |
| AccountResponse | maTaiKhoan, hoTen, email, soDienThoai, ngaySinh, diaChi, gioiTinh, vaiTro, trangThaiTaiKhoan, diemTichLuy |
| LoginResponse | accessToken, tokenType, expiresIn, maTaiKhoan, vaiTro |
| MovieResponse | maPhim, tenPhim, ngayPhatHanh, thoiLuong, tenDaoDien, quocGia, moTa, hinhAnh, theLoai, dienVien, xepHang, soLuongDanhGia |
| MovieDetailResponse | maPhim, tenPhim, ngayPhatHanh, thoiLuong, tenDaoDien, quocGia, moTa, hinhAnh, theLoai, dienVien, xepHang, soLuongDanhGia |
| AdminMovieResponse | maPhim, tenPhim, ngayPhatHanh, thoiLuong, tenDaoDien, quocGia, moTa, theLoai, dienVien, dangKinhDoanh, xepHang, soLuongDanhGia, hinhAnh |
| AdminRoomResponse | maPhongChieu, tenPhongChieu, trangThai, soLuongGhe |
| AdminSeatResponse | maGhe, soGhe, maPhongChieu, loaiGhe, phuPhi |
| SuatChieuResponse | maSuatChieu, maPhim, tenPhim, maPhongChieu, tenPhongChieu, thoiGianBatDau, thoiGianKetThuc, giaVeCoBan, trangThai |
| SeatResponse | maGhe, soGhe, loaiGhe, phuPhi, giaVeDuKien, trangThai |
| BookingResponse | maDon, maSuatChieu, maKhachHang, ngayTao, trangThai, tongTien, danhSachVe |
| BookedTicketResponse | maVe, maGhe, giaVe, trangThai |
| ReviewResponse | maDanhGia, maPhim, tenKhachHang, diem, noiDung, ngayDanhGia, cuaToi |
| ApiErrorResponse | status, error, message, path |

Lưu ý:

- MovieResponse và MovieDetailResponse trả danh sách tên thể loại.
- AdminMovieResponse trả danh sách GenreItem gồm maTheLoai, tenTheLoai và moTa.
- danhSachVe trong BookingResponse là mảng BookedTicketResponse.
- trangThai trong SeatResponse nhận TRONG hoặc DA_DAT.
- hinhAnh được biểu diễn bằng chuỗi Base64 hoặc null trong JSON.
- diemTichLuy trong AccountResponse phụ thuộc loại tài khoản.

## 5. Hợp đồng xử lý lỗi

Các phản hồi lỗi được chuẩn hóa bằng ApiErrorResponse.

Ví dụ:

```json
{
  "status": 409,
  "error": "SEAT_UNAVAILABLE",
  "message": "Ghe da duoc dat",
  "path": "/api/bookings"
}
```

Nội dung message trong ví dụ là minh họa; thông báo thực tế do backend cung cấp.

| HTTP Status | Error Code | Ý nghĩa |
| --- | --- | --- |
| 400 | INVALID_PARAMETER | Dữ liệu hoặc tham số không hợp lệ |
| 401 | INVALID_CREDENTIALS | Xác thực thông tin đăng nhập thất bại |
| 401 | UNAUTHENTICATED | Chưa xác thực hoặc token không hợp lệ |
| 403 | FORBIDDEN | Không có quyền sử dụng chức năng |
| 404 | NOT_FOUND | Không tìm thấy tài nguyên hoặc không thuộc quyền sở hữu |
| 405 | METHOD_NOT_ALLOWED | HTTP Method không được hỗ trợ |
| 409 | DUPLICATE_RESOURCE | Dữ liệu bị trùng |
| 409 | SEAT_UNAVAILABLE | Ghế không còn khả dụng |
| 409 | BOOKING_NOT_ALLOWED | Vi phạm điều kiện nghiệp vụ đặt vé |
| 409 | REVIEW_NOT_ALLOWED | Không đáp ứng điều kiện đánh giá |
| 409 | SCHEDULE_CONFLICT | Xung đột lịch chiếu |
| 409 | ADMIN_OPERATION_NOT_ALLOWED | Vi phạm ràng buộc quản lý |
| 500 | INTERNAL_ERROR | Lỗi hệ thống ngoài dự kiến |

Các lỗi HTTP khác do framework xử lý có thể sử dụng mã HTTP_ERROR.

Đối với các API yêu cầu xác thực hoặc vai trò cụ thể, HTTP 401 và 403 có thể được trả về trước khi thực thi Controller.

Bảng endpoint liệt kê những mã lỗi nghiệp vụ chính, không liệt kê mọi lỗi HTTP có thể phát sinh từ framework hoặc môi trường vận hành.

## 6. Kiểm tra API bằng PowerShell

### Tra cứu phim

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/movies"
```

### Đăng nhập

```powershell
$body = @{
    email = "manager.demo@example.com"
    matKhau = $env:CT240_DEMO_MANAGER_PASSWORD
} | ConvertTo-Json

$session = Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8080/api/auth/login" `
    -ContentType "application/json" `
    -Body $body

$headers = @{
    Authorization = "Bearer $($session.accessToken)"
}
```

### Truy cập API quản lý

```powershell
Invoke-RestMethod `
    -Uri "http://localhost:8080/api/admin/movies" `
    -Headers $headers
```

Không lưu hoặc chụp ảnh giá trị accessToken, mật khẩu hay Authorization Header.

## 7. Đối chiếu mã nguồn

Các thành phần triển khai được lưu tại:

- src/main/java/com/ctu/datvephim/controller/
- src/main/java/com/ctu/datvephim/dto/request/
- src/main/java/com/ctu/datvephim/dto/response/
- src/main/java/com/ctu/datvephim/service/
- src/main/java/com/ctu/datvephim/config/SecurityConfig.java
- src/main/java/com/ctu/datvephim/exception/handler/GlobalExceptionHandler.java

Chi tiết tiền điều kiện, hậu điều kiện và ngoại lệ của các phương thức nghiệp vụ được mô tả trong JavaDoc.

## 8. Kiểm thử

Xem [Bảng Test Cases](../testing/CT240T-Group03-TestCases.xlsx) và [Tổng hợp kiểm thử](../testing/test-summary.md).