/**
 * Tạo liên kết dùng cho thanh điều hướng.
 */
function createLink(label, href, className) {

    const link = document.createElement('a')

    link.textContent = label
    link.href = href
    link.className = className

    const currentPath = window.location.pathname

    const relatedPages = {

        '/pages/movies.html': [
            '/',
            '/index.html',
            '/pages/movies.html',
            '/pages/movie-detail.html',
        ],

        '/pages/showtimes.html': [
            '/pages/showtimes.html',
            '/pages/showtime-detail.html',
            '/pages/seats.html',
        ],

        '/pages/bookings.html': [
            '/pages/bookings.html',
            '/pages/booking-detail.html',
        ],

        '/pages/admin/index.html': [
            '/pages/admin/index.html',
            '/pages/admin/movies.html',
            '/pages/admin/rooms.html',
            '/pages/admin/seats.html',
            '/pages/admin/showtimes.html',
        ],
    }

    const activePages = relatedPages[href] || [href]

    if (activePages.includes(currentPath)) {

        link.classList.add('active')

        link.setAttribute(
            'aria-current',
            currentPath === href ? 'page' : 'location'
        )
    }

    return link
}

/**
 * Hiển thị Header dùng chung.
 *
 * session:
 * - null: chưa đăng nhập
 * - Object: phiên đăng nhập hợp lệ do module xác thực cung cấp
 *
 * onLogout: hàm xử lý đăng xuất, bổ sung trong Đợt 2.
 */
export function renderHeader({
    session = null,
    onLogout = null,
} = {}) {

    const header = document.getElementById('app-header')

    if (!header) {
        return
    }

    header.className = 'site-header'
    header.replaceChildren()

    // Khung nội dung Header.
    const container = document.createElement('div')

    container.className = 'container header-content'

    // ========================================
    // LOGO
    // ========================================

    const brand = document.createElement('a')

    brand.href = '/'
    brand.className = 'brand'

    const brandIcon = document.createElement('span')

    brandIcon.className = 'brand-icon'
    brandIcon.textContent = '🎬'
    brandIcon.setAttribute('aria-hidden', 'true')

    const brandName = document.createElement('span')

    brandName.textContent = 'Cinema Booking'

    brand.append(brandIcon, brandName)

    // ========================================
    // MENU CHÍNH
    // ========================================

    const nav = document.createElement('nav')

    nav.className = 'main-nav'
    nav.setAttribute('aria-label', 'Điều hướng chính')

    nav.append(
        createLink(
            'Trang chủ',
            '/pages/movies.html',
            'nav-link'
        ),

        createLink(
            'Suất chiếu',
            '/pages/showtimes.html',
            'nav-link'
        )
    )

    // Chỉ tài khoản khách hàng có menu Lịch sử đặt vé.
    if (session?.vaiTro === 'KHACH_HANG') {

        nav.append(
            createLink(
                'Lịch sử đặt vé',
                '/pages/bookings.html',
                'nav-link'
            )
        )
    }

    // Chỉ tài khoản quản lý có menu khu vực Quản lý.
    if (session?.vaiTro === 'QUAN_LY') {

        nav.append(
            createLink(
                'Quản lý',
                '/pages/admin/index.html',
                'nav-link'
            )
        )
    }

    // ========================================
    // KHU VỰC TÀI KHOẢN
    // ========================================

    const actions = document.createElement('div')

    actions.className = 'header-actions'

    if (!session) {

        // Người dùng chưa đăng nhập.
        actions.append(
            createLink(
                'Đăng nhập',
                '/pages/login.html',
                'btn btn-outline'
            ),

            createLink(
                'Đăng ký',
                '/pages/register.html',
                'btn btn-primary'
            )
        )

    } else {

        // Người dùng đã đăng nhập.
        const roleLabel = document.createElement('span')

        roleLabel.className = 'header-role'

        roleLabel.textContent =
            session.vaiTro === 'QUAN_LY'
                ? 'Quản lý'
                : 'Khách hàng'

        actions.append(
            roleLabel,

            createLink(
                'Hồ sơ',
                '/pages/profile.html',
                'btn btn-outline'
            )
        )

        // Hàm đăng xuất thực tế được cung cấp ở Đợt 2.
        if (typeof onLogout === 'function') {

            const logoutButton =
                document.createElement('button')

            logoutButton.type = 'button'
            logoutButton.className = 'btn btn-primary'
            logoutButton.textContent = 'Đăng xuất'

            logoutButton.addEventListener(
                'click',
                onLogout
            )

            actions.append(logoutButton)
        }
    }


    // Gắn các thành phần vào Header.
    container.append(
        brand,
        nav,
        actions
    )

    header.append(container)
}