/**
 * StockPulse Notifications Controller
 */
(() => {
    let currentFilter = 'all';

    async function loadNotifications() {
        const listContainer = document.getElementById('notificationsContainer');
        StockPulse.renderLoading(listContainer, 'Loading stock alerts...');

        try {
            const url = currentFilter === 'all'
                ? 'api/notifications'
                : `api/notifications?filter=${encodeURIComponent(currentFilter)}`;
            const res = await StockPulse.apiFetch(url);
            const data = res.data || {};
            const notifications = data.notifications || [];
            const unreadCount = data.unreadCount ?? 0;

            StockPulse.updateBadgeCount(unreadCount);
            document.getElementById('unreadSummaryText').textContent =
                `${unreadCount} unread alert${unreadCount === 1 ? '' : 's'}`;

            const markAllBtn = document.getElementById('markAllReadBtn');
            markAllBtn.disabled = unreadCount === 0;

            renderNotifications(listContainer, notifications);
        } catch (err) {
            StockPulse.renderError(listContainer, err.message || 'Unable to load notifications.');
        }
    }

    function createAlertIcon(isOut) {
        const ns = 'http://www.w3.org/2000/svg';
        const svg = document.createElementNS(ns, 'svg');
        svg.setAttribute('width', '20');
        svg.setAttribute('height', '20');
        svg.setAttribute('viewBox', '0 0 24 24');
        svg.setAttribute('fill', 'none');
        svg.setAttribute('stroke', 'currentColor');
        svg.setAttribute('stroke-width', '2.1');
        svg.setAttribute('stroke-linecap', 'round');
        svg.setAttribute('stroke-linejoin', 'round');

        if (isOut) {
            const c = document.createElementNS(ns, 'circle');
            c.setAttribute('cx', '12'); c.setAttribute('cy', '12'); c.setAttribute('r', '10');
            const l1 = document.createElementNS(ns, 'line');
            l1.setAttribute('x1', '12'); l1.setAttribute('y1', '8'); l1.setAttribute('x2', '12'); l1.setAttribute('y2', '12');
            const l2 = document.createElementNS(ns, 'line');
            l2.setAttribute('x1', '12'); l2.setAttribute('y1', '16'); l2.setAttribute('x2', '12.01'); l2.setAttribute('y2', '16');
            svg.append(c, l1, l2);
        } else {
            const path = document.createElementNS(ns, 'path');
            path.setAttribute('d', 'M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z');
            const l1 = document.createElementNS(ns, 'line');
            l1.setAttribute('x1', '12'); l1.setAttribute('y1', '9'); l1.setAttribute('x2', '12'); l1.setAttribute('y2', '13');
            const l2 = document.createElementNS(ns, 'line');
            l2.setAttribute('x1', '12'); l2.setAttribute('y1', '17'); l2.setAttribute('x2', '12.01'); l2.setAttribute('y2', '17');
            svg.append(path, l1, l2);
        }

        return StockPulse.el('div', { className: `notif-icon-box ${isOut ? 'out' : 'low'}` }, [svg]);
    }

    function renderNotifications(container, notifications) {
        if (!notifications.length) {
            const emptyMsg = currentFilter === 'unread'
                ? 'All caught up! No unread stock alerts.'
                : 'No notifications found for this filter.';
            StockPulse.renderEmpty(container, emptyMsg);
            return;
        }

        const cards = notifications.map((n) => {
            const isOut = n.notificationType === 'OUT_OF_STOCK';
            const cardClasses = [
                'notification-card',
                isOut ? 'type-out' : 'type-low',
                n.read ? 'is-read' : ''
            ].filter(Boolean).join(' ');

            const typeBadge = StockPulse.el('span', {
                className: isOut ? 'badge badge-out-stock' : 'badge badge-low-stock',
                textContent: isOut ? 'OUT OF STOCK' : 'LOW STOCK'
            });

            const readBadge = StockPulse.el('span', {
                className: n.read ? 'badge badge-read' : 'badge badge-unread',
                textContent: n.read ? 'Read' : 'Unread'
            });

            const actionArea = n.read
                ? StockPulse.el('a', {
                    href: `stock.html?productId=${encodeURIComponent(n.productId)}`,
                    className: 'btn btn-outline btn-sm',
                    textContent: 'Restock'
                })
                : StockPulse.el('div', { className: 'td-actions' }, [
                    StockPulse.el('button', {
                        type: 'button',
                        className: 'btn btn-primary btn-sm',
                        textContent: 'Mark as Read',
                        onClick: () => markNotificationRead(n.id)
                    }),
                    StockPulse.el('a', {
                        href: `stock.html?productId=${encodeURIComponent(n.productId)}`,
                        className: 'btn btn-outline btn-sm',
                        textContent: 'Restock'
                    })
                ]);

            return StockPulse.el('div', { className: cardClasses }, [
                createAlertIcon(isOut),
                StockPulse.el('div', { className: 'notification-body' }, [
                    StockPulse.el('div', { className: 'notification-top' }, [
                        typeBadge,
                        readBadge,
                        StockPulse.el('strong', { style: 'font-size:0.9rem;', textContent: n.productName || `Product #${n.productId}` }),
                        StockPulse.el('span', { style: 'font-size:0.78rem;color:#64748b;', textContent: n.productSku ? `(${n.productSku})` : '' })
                    ]),
                    StockPulse.el('div', { className: 'notification-msg', textContent: n.message }),
                    StockPulse.el('div', { className: 'notification-meta' }, [
                        StockPulse.el('span', { textContent: `Current Quantity: ${n.currentQuantity ?? '—'}` }),
                        StockPulse.el('span', { textContent: `Threshold: ${n.productThreshold ?? '—'}` }),
                        StockPulse.el('span', { textContent: `Created: ${StockPulse.formatDateTime(n.createdAt)}` })
                    ])
                ]),
                actionArea
            ]);
        });

        container.replaceChildren(...cards);
    }

    async function markNotificationRead(id) {
        try {
            const res = await StockPulse.apiFetch(`api/notifications?id=${encodeURIComponent(id)}`, {
                method: 'PUT'
            });
            StockPulse.showToast(res.message || 'Notification marked as read.', 'success');
            await loadNotifications();
        } catch (err) {
            StockPulse.showToast(err.message || 'Failed to update notification.', 'error');
        }
    }

    async function markAllRead() {
        const btn = document.getElementById('markAllReadBtn');
        btn.disabled = true;
        try {
            const res = await StockPulse.apiFetch('api/notifications?action=markAllRead', {
                method: 'PUT'
            });
            StockPulse.showToast(res.message || 'All notifications marked as read.', 'success');
            await loadNotifications();
        } catch (err) {
            StockPulse.showToast(err.message || 'Failed to mark notifications as read.', 'error');
        } finally {
            btn.disabled = false;
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        document.querySelectorAll('[data-notif-filter]').forEach((btn) => {
            btn.addEventListener('click', () => {
                document.querySelectorAll('[data-notif-filter]').forEach((b) => {
                    b.classList.remove('btn-primary');
                    b.classList.add('btn-outline');
                });
                btn.classList.remove('btn-outline');
                btn.classList.add('btn-primary');
                currentFilter = btn.getAttribute('data-notif-filter');
                loadNotifications();
            });
        });

        document.getElementById('markAllReadBtn').addEventListener('click', markAllRead);
        loadNotifications();
    });
})();
