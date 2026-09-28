public class TaiKhoan{
    private String maTaiKhoan;
    private String tenDangNhap;
    private String matKhau;
    private String loaiTaiKhoan;
    private Date ngayTao;
    private String trangThai;
    private String tenHienThi;
    public TaiKhoan(){
        super();
    }
    public TaiKhoan(String maTaiKhoan, String tenDangNhap, String matKhau, String loaiTaiKhoan, Date ngayTao, String trangThai, String tenHienThi){
        super();
        this.maTaiKhoan = maTaiKhoan;
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
        this.loaiTaiKhoan = loaiTaiKhoan;
        this.ngayTao = ngayTao;
        this.trangThai = trangThai;
        this.tenHienThi = tenHienThi;
    }
    public String getTenDangNhap(){
        return tenDangNhap;
    }
    public String getMaTaiKhoan(){
        return maTaiKhoan;
    }
    public String getMatKhau(){
        return matKhau;
    }
    public String getLoaiTaiKhoan(){
        return loaiTaiKhoan;
    }
    public Date getNgayTao(){
        return ngayTao;
    }
    public String getTrangThai(){
        return trangThai;
    }
    public String getTenHienThi(){
        return tenHienThi;
    }
}