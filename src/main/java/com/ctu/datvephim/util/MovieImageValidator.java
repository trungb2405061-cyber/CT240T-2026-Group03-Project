package com.ctu.datvephim.util;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import com.ctu.datvephim.exception.ValidationException;

/**
 * Kiểm tra tính hợp lệ của dữ liệu ảnh bìa phim (JPEG/PNG).
 *
 * Bảo vệ bộ nhớ và an toàn dữ liệu theo thứ tự:
 * 1. Giới hạn kích thước mảng byte tối đa 500 KB trước khi giải mã ảnh.
 * 2. Kiểm tra chữ ký byte đầu (magic bytes) thật của JPEG hoặc PNG, không tin vào đuôi file hay MIME Type.
 * 3. Đọc kích thước ảnh qua {@link ImageReader} và giới hạn tối đa 2048 x 2048 pixel trước khi giải mã toàn bộ pixel.
 * 4. Giải mã nội dung ảnh thật để bảo đảm tệp không bị hỏng hoặc giả mạo.
 */
public final class MovieImageValidator {

    /** Kích thước ảnh tối đa cho phép: 500 KB (512.000 byte). */
    public static final int MAX_IMAGE_BYTES = 500 * 1024;

    /** Chiều rộng và chiều cao tối đa cho phép: 2048 pixel. */
    public static final int MAX_IMAGE_DIMENSION = 2048;

    private MovieImageValidator() {
    }

    /**
     * Kiểm tra dữ liệu ảnh bìa phim.
     *
     * Nếu {@code hinhAnh == null}, phương thức chấp nhận (không bắt buộc tải ảnh).
     *
     * @param hinhAnh mảng byte ảnh cần kiểm tra
     * @throws ValidationException nếu dữ liệu rỗng, vượt quá 500 KB, không phải JPEG/PNG thật,
     *                             vượt quá 2048 x 2048 pixel hoặc bị hỏng
     */
    public static void kiemTraHinhAnh(byte[] hinhAnh) throws ValidationException {
        if (hinhAnh == null) {
            return;
        }
        if (hinhAnh.length == 0) {
            throw new ValidationException("Dữ liệu ảnh bìa không được để trống!");
        }
        if (hinhAnh.length > MAX_IMAGE_BYTES) {
            throw new ValidationException("Kích thước ảnh bìa vượt quá giới hạn tối đa 500 KB!");
        }

        boolean laJpeg = laMagicJpeg(hinhAnh);
        boolean laPng = laMagicPng(hinhAnh);
        if (!laJpeg && !laPng) {
            throw new ValidationException("Định dạng ảnh bìa không hợp lệ, chỉ hỗ trợ JPEG hoặc PNG!");
        }

        try (ImageInputStream inputStream = ImageIO.createImageInputStream(new ByteArrayInputStream(hinhAnh))) {
            if (inputStream == null) {
                throw new ValidationException("Không thể đọc dữ liệu ảnh bìa!");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(inputStream);
            if (!readers.hasNext()) {
                throw new ValidationException("Định dạng ảnh bìa không hợp lệ, chỉ hỗ trợ JPEG hoặc PNG!");
            }

            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName() == null
                        ? ""
                        : reader.getFormatName().toLowerCase(Locale.ROOT);
                boolean dinhDangKhop = (laJpeg && ("jpeg".equals(format) || "jpg".equals(format)))
                        || (laPng && "png".equals(format));
                if (!dinhDangKhop) {
                    throw new ValidationException("Định dạng ảnh bìa không hợp lệ, chỉ hỗ trợ JPEG hoặc PNG!");
                }

                reader.setInput(inputStream, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION) {
                    throw new ValidationException("Kích thước ảnh bìa vượt quá giới hạn tối đa 2048 x 2048 pixel!");
                }

                BufferedImage image = reader.read(0);
                if (image == null) {
                    throw new ValidationException("Nội dung ảnh bìa không hợp lệ hoặc bị hỏng!");
                }
            } finally {
                reader.dispose();
            }
        } catch (ValidationException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw new ValidationException("Nội dung ảnh bìa không hợp lệ hoặc bị hỏng!");
        }
    }

    /**
     * Kiểm tra chữ ký đầu của ảnh JPEG (FF D8 FF).
     */
    public static boolean laMagicJpeg(byte[] data) {
        return data != null
                && data.length >= 3
                && (data[0] & 0xFF) == 0xFF
                && (data[1] & 0xFF) == 0xD8
                && (data[2] & 0xFF) == 0xFF;
    }

    /**
     * Kiểm tra chữ ký đầu của ảnh PNG (89 50 4E 47 0D 0A 1A 0A).
     */
    public static boolean laMagicPng(byte[] data) {
        return data != null
                && data.length >= 8
                && (data[0] & 0xFF) == 0x89
                && data[1] == 0x50
                && data[2] == 0x4E
                && data[3] == 0x47
                && data[4] == 0x0D
                && data[5] == 0x0A
                && data[6] == 0x1A
                && data[7] == 0x0A;
    }
}
