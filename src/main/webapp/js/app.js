/**
 * StockPulse Shared Frontend Utilities & Layout Helpers
 */
const StockPulse = (() => {
    /**
     * Performs a JSON fetch against backend Java Servlet endpoints.
     */
    async function apiFetch(url, options = {}) {
        const config = {
            headers: {
                'Accept': 'application/json',
                ...(options.body ? { 'Content-Type': 'application/json' } : {}),
                ...(options.headers || {})
            },
            ...options
        };

        const response = await fetch(url, config);
        let payload = null;
        const text = await response.text();
        if (text) {
            try {
                payload = JSON.parse(text);
            } catch {
                payload = { success: false, message: 'Unexpected server response format.' };
            }
        }

        if (!response.ok || (payload && payload.success === false)) {
            const message = (payload && payload.message) ? payload.message : `Request failed (HTTP ${response.status})`;
            const error = new Error(message);
            error.status = response.status;
            error.payload = payload;
            throw error;
        }
        return payload;
    }

    /**
     * DOM-safe element factory to prevent XSS when rendering dynamic data.
     */
    function el(tag, attrs = {}, children = []) {
        const node = document.createElement(tag);
        for (const [key, value] of Object.entries(attrs)) {
            if (value === null || value === undefined) continue;
            if (key === 'className') {
                node.className = value;
            } else if (key === 'textContent') {
                node.textContent = value;
            } else if (key.startsWith('on') && typeof value === 'function') {
                node.addEventListener(key.slice(2).toLowerCase(), value);
            } else {
                node.setAttribute(key, String(value));
            }
        }
        const list = Array.isArray(children) ? children : [children];
        for (const child of list) {
            if (child === null || child === undefined) continue;
            if (typeof child === 'string' || typeof child === 'number') {
                node.appendChild(document.createTextNode(String(child)));
            } else {
                node.appendChild(child);
            }
        }
        return node;
    }

    function formatCurrency(amount) {
        const num = Number(amount || 0);
        return new Intl.NumberFormat('en-US', {
            style: 'currency',
            currency: 'USD',
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        }).format(num);
    }

    function formatNumber(val) {
        return new Intl.NumberFormat('en-US').format(Number(val || 0));
    }

    function formatDateTime(isoString) {
        if (!isoString) return '—';
        const date = new Date(isoString);
        if (Number.isNaN(date.getTime())) return String(isoString);
        return new Intl.DateTimeFormat('en-US', {
            year: 'numeric',
            month: 'short',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit'
        }).format(date);
    }

    function createStatusBadge(status) {
        if (status === 'OUT_OF_STOCK') {
            return el('span', { className: 'badge badge-out-stock', textContent: 'OUT OF STOCK' });
        }
        if (status === 'LOW_STOCK') {
            return el('span', { className: 'badge badge-low-stock', textContent: 'LOW STOCK' });
        }
        return el('span', { className: 'badge badge-in-stock', textContent: 'IN STOCK' });
    }

    function computeStatus(quantity, threshold) {
        if (Number(quantity) <= 0) return 'OUT_OF_STOCK';
        if (Number(quantity) <= Number(threshold)) return 'LOW_STOCK';
        return 'IN_STOCK';
    }

    function showToast(message, type = 'success') {
        let container = document.getElementById('toastContainer');
        if (!container) {
            container = el('div', { id: 'toastContainer', className: 'toast-container' });
            document.body.appendChild(container);
        }
        const toast = el('div', { className: `toast ${type}`, textContent: message });
        container.appendChild(toast);
        setTimeout(() => {
            toast.remove();
        }, 4200);
    }

    function renderLoading(container, message = 'Loading data...') {
        container.replaceChildren(
            el('div', { className: 'state-box' }, [
                el('div', { className: 'spinner' }),
                el('p', { textContent: message })
            ])
        );
    }

    function renderEmpty(container, message) {
        container.replaceChildren(
            el('div', { className: 'state-box' }, [
                el('p', { textContent: message })
            ])
        );
    }

    function renderError(container, message) {
        container.replaceChildren(
            el('div', { className: 'state-box' }, [
                el('p', { style: 'color:#dc2626;font-weight:600;', textContent: message })
            ])
        );
    }

    async function refreshUnreadBadge() {
        try {
            const res = await apiFetch('api/notifications?filter=unread');
            const count = res?.data?.unreadCount ?? 0;
            updateBadgeCount(count);
        } catch {
            // Silently ignore badge refresh failures during initial navigation
        }
    }

    function updateBadgeCount(count) {
        const navBadge = document.getElementById('sidebarNotifBadge');
        const bellBadge = document.getElementById('topbarNotifBadge');
        [navBadge, bellBadge].forEach((badge) => {
            if (!badge) return;
            badge.textContent = count > 99 ? '99+' : String(count);
            if (count > 0) {
                badge.classList.remove('hidden');
            } else {
                badge.classList.add('hidden');
            }
        });
    }

    function initNavigation() {
        const sidebar = document.getElementById('sidebar');
        const overlay = document.getElementById('sidebarOverlay');
        const toggleBtn = document.getElementById('menuToggleBtn');

        if (toggleBtn && sidebar && overlay) {
            const closeMenu = () => {
                sidebar.classList.remove('open');
                overlay.classList.remove('open');
            };
            toggleBtn.addEventListener('click', () => {
                sidebar.classList.toggle('open');
                overlay.classList.toggle('open');
            });
            overlay.addEventListener('click', closeMenu);
        }

        const globalSearch = document.getElementById('globalSearchInput');
        if (globalSearch) {
            globalSearch.addEventListener('keydown', (e) => {
                if (e.key === 'Enter') {
                    const q = globalSearch.value.trim();
                    const isProductsPage = window.location.pathname.endsWith('products.html');
                    if (isProductsPage) {
                        const pageSearch = document.getElementById('productSearchInput');
                        if (pageSearch) {
                            pageSearch.value = q;
                            pageSearch.dispatchEvent(new Event('input'));
                        }
                    } else {
                        const target = q ? `products.html?search=${encodeURIComponent(q)}` : 'products.html';
                        window.location.href = target;
                    }
                }
            });
        }

        refreshUnreadBadge();
    }

    function downloadCsv(filename, headers, rows) {
        const escapeCell = (val) => {
            const s = String(val ?? '');
            return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
        };
        const lines = [
            headers.map(escapeCell).join(','),
            ...rows.map((r) => r.map(escapeCell).join(','))
        ];
        const blob = new Blob([lines.join('\r\n')], { type: 'text/csv;charset=utf-8;' });
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = filename;
        document.body.appendChild(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(url);
    }

    document.addEventListener('DOMContentLoaded', initNavigation);

    return {
        apiFetch,
        el,
        formatCurrency,
        formatNumber,
        formatDateTime,
        createStatusBadge,
        computeStatus,
        showToast,
        renderLoading,
        renderEmpty,
        renderError,
        refreshUnreadBadge,
        updateBadgeCount,
        downloadCsv
    };
})();
