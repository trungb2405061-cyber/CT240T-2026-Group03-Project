package com.ctu.datvephim.dto.response;
import com.ctu.datvephim.model.snapshot.TicketSnapshot;
import java.math.BigDecimal;
import java.util.Objects;

import com.ctu.datvephim.model.VeXemPhim;

/**
 * DTO phản hồi thông tin một vé đã đặt.
 */
public class BookedTicketResponse {

    private final String maVe;
    private final String maGhe;
    private final BigDecimal giaVe;
    private final String trangThai;

    /**
     * Khởi tạo DTO từ đối tượng VeXemPhim.
     *
     * @param ve vé xem phim
     */
    private BookedTicketResponse(VeXemPhim ve) {
        Objects.requireNonNull(ve,"Vé xem phim không được null!");
        this.maVe = ve.getMaVe();
        this.maGhe = ve.getGhe().getMaGhe();
        this.giaVe = ve.getGiaVe();
        this.trangThai = ve.getTrangThai().name();
    }
    private BookedTicketResponse(TicketSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "Snapshot vé không được null!");
        this.maVe = snapshot.maVe();
        this.maGhe = snapshot.maGhe();
        this.giaVe = snapshot.giaVe();
        this.trangThai = snapshot.trangThai();
    }

    public static BookedTicketResponse from(TicketSnapshot snapshot) {
        return new BookedTicketResponse(snapshot);
    }

    /**
     * Chuyển Model VeXemPhim thành DTO.
     *
     * @param ve vé cần chuyển đổi
     * @return BookedTicketResponse
     */
    public static BookedTicketResponse from(VeXemPhim ve) {
        return new BookedTicketResponse(ve);
    }

    public String getMaVe() {
        return maVe;
    }

    public String getMaGhe() {
        return maGhe;
    }

    public BigDecimal getGiaVe() {
        return giaVe;
    }

    public String getTrangThai() {
        return trangThai;
    }
}