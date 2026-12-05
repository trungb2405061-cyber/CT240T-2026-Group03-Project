package com.ctu.datvephim.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;

/**
 * Định nghĩa hợp đồng lưu trữ và truy xuất đối tượng theo mã định danh.
 *
 * Sử dụng Generics để tái sử dụng cùng một giao diện cho nhiều loại thực thể. Tầng Service phụ thuộc vào hợp đồng này thay vì một cách lưu trữ cụ thể.
 *
 * Mã định danh và đối tượng cần lưu không được null.
 * Các lớp triển khai phải tuân thủ hợp đồng của từng thao tác.
 * Khả năng đồng bộ, tính nhất quán của truy vấn và quyền thay đổi đối tượng trả về phụ thuộc vào lớp triển khai.
 *
 * @param <T> kiểu đối tượng được quản lý
 * @param <ID> kiểu mã định danh của đối tượng
 */
public interface IGenericRepository<T, ID> {
    /**
     * Lưu một đối tượng mới theo mã định danh.
     *
     * @param id mã định danh
     * @param entity đối tượng cần lưu
     * @throws IllegalArgumentException nếu id hoặc entity là null
     * @throws DuplicateKeyException nếu id đã tồn tại
     */
    void save(ID id, T entity) throws DuplicateKeyException;

    /**
     * Cập nhật đối tượng đã tồn tại theo mã định danh.
     *
     * @param id mã định danh
     * @param entity dữ liệu cần cập nhật
     * @throws IllegalArgumentException nếu id hoặc entity là null
     * @throws EntityNotFoundException nếu id không tồn tại
     */
    void update(ID id, T entity) throws EntityNotFoundException;

    /**
     * Tìm đối tượng theo mã định danh.
     *
     * @param id mã định danh cần tìm
     * @return Optional chứa đối tượng nếu tìm thấy, ngược lại trả rỗng
     * @throws IllegalArgumentException nếu id là null
     */
    Optional<T> findById(ID id);

    /**
     * Truy xuất danh sách các đối tượng đang được lưu.
     *
     * @return danh sách đối tượng, có thể rỗng
     */
    List<T> findAll();

    /**
     * Kiểm tra sự tồn tại của một mã định danh.
     *
     * @param id mã định danh cần kiểm tra
     * @return true nếu tồn tại, ngược lại trả false
     * @throws IllegalArgumentException nếu id là null
     */
    boolean existsById(ID id);

    /**
     * Xóa đối tượng theo mã định danh.
     *
     * @param id mã định danh cần xóa
     * @return true nếu xóa thành công, false nếu không tìm thấy
     * @throws IllegalArgumentException nếu id là null
     */
    boolean deleteById(ID id);

    /**
     * Đếm số đối tượng đang được lưu trữ.
     *
     * @return số lượng đối tượng tại thời điểm thống kê
     */
    long count();

    /**
     * Tìm các đối tượng thỏa mãn điều kiện truy vấn.
     *
     * Sử dụng Predicate với lower-bounded wildcard để tiếp nhận điều kiện dành cho kiểu T hoặc kiểu cha của T.
     *
     * @param dieuKien điều kiện lọc đối tượng
     * @return danh sách đối tượng phù hợp, có thể rỗng
     * @throws NullPointerException nếu điều kiện là null
     */
    List<? extends T> findAllBy(Predicate<? super T> dieuKien);
}
