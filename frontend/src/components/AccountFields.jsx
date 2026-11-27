/**
 * Các trường thông tin cá nhân dùng chung cho đăng ký và cập nhật hồ sơ.
 */
export default function AccountFields({
  values,
  onChange,
}) {
  return (
    <div className="account-fields">

      <div className="form-group">
        <label
          htmlFor="hoTen"
          className="form-label"
        >
          Họ và tên *
        </label>

        <input
          id="hoTen"
          name="hoTen"
          type="text"
          className="form-control"
          autoComplete="name"
          placeholder="Nhập họ và tên"
          value={values.hoTen}
          onChange={(event) =>
            onChange('hoTen', event.target.value)
          }
          required
        />
      </div>

      <div className="form-group">
        <label
          htmlFor="email"
          className="form-label"
        >
          Email *
        </label>

        <input
          id="email"
          name="email"
          type="email"
          className="form-control"
          autoComplete="email"
          placeholder="example@email.com"
          value={values.email}
          onChange={(event) =>
            onChange('email', event.target.value)
          }
          required
        />
      </div>

      <div className="form-group">
        <label
          htmlFor="soDienThoai"
          className="form-label"
        >
          Số điện thoại *
        </label>

        <input
          id="soDienThoai"
          name="soDienThoai"
          type="tel"
          className="form-control"
          autoComplete="tel"
          placeholder="0912345678"
          value={values.soDienThoai}
          onChange={(event) =>
            onChange(
              'soDienThoai',
              event.target.value,
            )
          }
          required
        />
      </div>

      <div className="form-group">
        <label
          htmlFor="ngaySinh"
          className="form-label"
        >
          Ngày sinh
        </label>

        <input
          id="ngaySinh"
          name="ngaySinh"
          type="date"
          className="form-control"
          autoComplete="bday"
          value={values.ngaySinh}
          onChange={(event) =>
            onChange(
              'ngaySinh',
              event.target.value,
            )
          }
        />
      </div>

      <div className="form-group">
        <label
          htmlFor="gioiTinh"
          className="form-label"
        >
          Giới tính
        </label>

        <input
          id="gioiTinh"
          name="gioiTinh"
          type="text"
          className="form-control"
          placeholder="Nhập giới tính nếu muốn"
          value={values.gioiTinh}
          onChange={(event) =>
            onChange(
              'gioiTinh',
              event.target.value,
            )
          }
        />
      </div>

      <div className="form-group">
        <label
          htmlFor="diaChi"
          className="form-label"
        >
          Địa chỉ
        </label>

        <input
          id="diaChi"
          name="diaChi"
          type="text"
          className="form-control"
          autoComplete="street-address"
          placeholder="Nhập địa chỉ liên hệ"
          value={values.diaChi}
          onChange={(event) =>
            onChange(
              'diaChi',
              event.target.value,
            )
          }
        />
      </div>

    </div>
  )
}
