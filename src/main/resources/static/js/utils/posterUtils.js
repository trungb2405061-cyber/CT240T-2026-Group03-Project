/**
 * Tiện ích kiểm tra và hiển thị ảnh bìa phim (JPEG / PNG) an toàn trên trình duyệt.
 *
 * - Chỉ tạo data URL từ dữ liệu Base64 mang chữ ký JPEG hoặc PNG thật.
 * - Không chấp nhận HTML, SVG hoặc URL tùy ý.
 * - Kiểm tra kích thước (tối đa 500 KB) và số pixel (tối đa 2048 x 2048) trước khi gửi backend.
 */

export const MAX_POSTER_BYTES = 500 * 1024
export const MAX_POSTER_DIMENSION = 2048

const BASE64_PATTERN = /^[A-Za-z0-9+/]*={0,2}$/

function detectMimeFromBytes(bytes) {
    if (!bytes || bytes.length < 3) {
        return null
    }
    if (bytes[0] === 0xFF && bytes[1] === 0xD8 && bytes[2] === 0xFF) {
        return 'image/jpeg'
    }
    if (
        bytes.length >= 8
        && bytes[0] === 0x89
        && bytes[1] === 0x50
        && bytes[2] === 0x4E
        && bytes[3] === 0x47
        && bytes[4] === 0x0D
        && bytes[5] === 0x0A
        && bytes[6] === 0x1A
        && bytes[7] === 0x0A
    ) {
        return 'image/png'
    }
    return null
}

/**
 * Xác định MIME hợp lệ (image/jpeg hoặc image/png) từ chuỗi Base64 và tạo data URL an toàn.
 * Trả về null nếu dữ liệu rỗng, sai Base64 hoặc không phải JPEG/PNG thật.
 *
 * @param {string|null|undefined} base64
 * @returns {string|null}
 */
export function buildPosterDataUrl(base64) {
    if (typeof base64 !== 'string') {
        return null
    }
    const cleaned = base64.replace(/\s+/g, '')
    if (!cleaned || cleaned.length % 4 !== 0 || !BASE64_PATTERN.test(cleaned)) {
        return null
    }

    try {
        const sample = atob(cleaned.slice(0, 16))
        const headerBytes = new Uint8Array(sample.length)
        for (let i = 0; i < sample.length; i += 1) {
            headerBytes[i] = sample.charCodeAt(i)
        }
        const mime = detectMimeFromBytes(headerBytes)
        if (!mime) {
            return null
        }
        return `data:${mime};base64,${cleaned}`
    } catch {
        return null
    }
}

/**
 * Tạo node placeholder khi phim chưa có ảnh hoặc ảnh không hiển thị được.
 */
export function createPosterPlaceholder(label = 'Chưa có ảnh', compact = false) {
    const box = document.createElement('div')
    box.className = compact
        ? 'poster-placeholder poster-placeholder-compact'
        : 'poster-placeholder'

    const badge = document.createElement('span')
    badge.className = 'poster-placeholder-badge'
    badge.textContent = 'POSTER'

    box.append(badge)

    if (!compact && label) {
        const text = document.createElement('span')
        text.className = 'poster-placeholder-text'
        text.textContent = label
        box.append(text)
    }

    return box
}

/**
 * Gắn ảnh bìa (hoặc placeholder) vào một khung chứa có sẵn.
 * Nếu trình duyệt không giải mã được ảnh, tự động chuyển về placeholder.
 */
export function renderPosterInto(container, base64, altText = 'Ảnh bìa phim', options = {}) {
    const { placeholderLabel = 'Chưa có ảnh', compact = false } = options
    container.replaceChildren()

    const dataUrl = buildPosterDataUrl(base64)
    if (!dataUrl) {
        container.append(createPosterPlaceholder(placeholderLabel, compact))
        return false
    }

    const img = document.createElement('img')
    img.className = 'poster-image'
    img.src = dataUrl
    img.alt = altText || 'Ảnh bìa phim'
    img.loading = 'lazy'
    img.addEventListener('error', () => {
        container.replaceChildren(createPosterPlaceholder(placeholderLabel, compact))
    }, { once: true })

    container.append(img)
    return true
}

function readFileAsArrayBuffer(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader()
        reader.onload = () => resolve(reader.result)
        reader.onerror = () => reject(new Error('Không thể đọc tệp ảnh đã chọn.'))
        reader.readAsArrayBuffer(file)
    })
}

function readFileAsDataUrl(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader()
        reader.onload = () => resolve(String(reader.result || ''))
        reader.onerror = () => reject(new Error('Không thể tạo bản xem trước ảnh.'))
        reader.readAsDataURL(file)
    })
}

function loadImageDimensions(dataUrl) {
    return new Promise((resolve, reject) => {
        const img = new Image()
        img.onload = () => resolve({ width: img.naturalWidth, height: img.naturalHeight })
        img.onerror = () => reject(new Error('Nội dung tệp ảnh không hợp lệ hoặc bị hỏng.'))
        img.src = dataUrl
    })
}

/**
 * Kiểm tra tệp ảnh người dùng chọn (kích thước, magic bytes JPEG/PNG, chiều rộng/cao)
 * và chuyển sang chuỗi Base64 thuần dùng để gửi trong JSON.
 *
 * @param {File} file
 * @returns {Promise<{ base64: string, previewUrl: string, mime: string, width: number, height: number }>}
 */
export async function readAndValidatePosterFile(file) {
    if (!file) {
        throw new Error('Vui lòng chọn một tệp ảnh.')
    }
    if (file.size <= 0) {
        throw new Error('Tệp ảnh rỗng, vui lòng chọn tệp khác.')
    }
    if (file.size > MAX_POSTER_BYTES) {
        throw new Error('Kích thước ảnh vượt quá giới hạn tối đa 500 KB.')
    }

    const buffer = await readFileAsArrayBuffer(file)
    const bytes = new Uint8Array(buffer)
    const mime = detectMimeFromBytes(bytes)
    if (!mime) {
        throw new Error('Định dạng ảnh không hợp lệ. Chỉ hỗ trợ ảnh JPEG hoặc PNG.')
    }

    const rawDataUrl = await readFileAsDataUrl(file)
    const commaIndex = rawDataUrl.indexOf(',')
    if (commaIndex < 0) {
        throw new Error('Không thể chuyển đổi ảnh sang Base64.')
    }
    const base64 = rawDataUrl.slice(commaIndex + 1).trim()
    const safeDataUrl = buildPosterDataUrl(base64)
    if (!safeDataUrl) {
        throw new Error('Dữ liệu ảnh không hợp lệ.')
    }

    const { width, height } = await loadImageDimensions(safeDataUrl)
    if (width <= 0 || height <= 0 || width > MAX_POSTER_DIMENSION || height > MAX_POSTER_DIMENSION) {
        throw new Error(`Kích thước ảnh vượt quá giới hạn ${MAX_POSTER_DIMENSION} × ${MAX_POSTER_DIMENSION} pixel.`)
    }

    return { base64, previewUrl: safeDataUrl, mime, width, height }
}
