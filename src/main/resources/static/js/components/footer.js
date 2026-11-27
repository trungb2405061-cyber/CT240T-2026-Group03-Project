/**
 * Hiển thị Footer dùng chung cho toàn bộ website.
 */
export function renderFooter() {

    const footer = document.getElementById('app-footer')

    if (!footer) {
        return
    }

    footer.className = 'site-footer'
    footer.replaceChildren()

    const container = document.createElement('div')

    container.className = 'container'

    const title = document.createElement('p')

    title.textContent = 'Cinema Booking'

    const description = document.createElement('p')

    description.textContent =
        'Đồ án môn CT240 – Nguyên lý xây dựng phần mềm'

    container.append(
        title,
        description
    )

    footer.append(container)
}