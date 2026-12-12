/**
 * StockPulse Dashboard Controller
 */
(() => {
    let statusChart = null;

    async function loadDashboard() {
        const recentProductsBody = document.getElementById('recentProductsBody');
        const lowStockContainer = document.getElementById('lowStockContainer');
        const outStockContainer = document.getElementById('outStockContainer');
        const recentMovementsBody = document.getElementById('recentMovementsBody');

        try {
            const res = await StockPulse.apiFetch('api/dashboard');
            const stats = res.data;

            document.getElementById('statTotalProducts').textContent = StockPulse.formatNumber(stats.totalProducts);
            document.getElementById('statTotalUnits').textContent = StockPulse.formatNumber(stats.totalStockUnits);
            document.getElementById('statLowStock').textContent = StockPulse.formatNumber(stats.lowStockCount);
            document.getElementById('statOutStock').textContent = StockPulse.formatNumber(stats.outOfStockCount);
            document.getElementById('statInventoryValue').textContent = StockPulse.formatCurrency(stats.totalInventoryValue);

            const total = stats.totalProducts || 0;
            const healthy = stats.inStockCount || 0;
            const healthPct = total > 0 ? Math.round((healthy / total) * 100) : 100;
            const pctEl = document.getElementById('healthPercentageText');
            const detailEl = document.getElementById('healthSummaryDetail');
            const fillEl = document.getElementById('healthProgressFill');
            if (pctEl) pctEl.textContent = `${healthPct}% Healthy`;
            if (detailEl) detailEl.textContent = `${healthy} of ${total} products above threshold`;
            if (fillEl) fillEl.style.width = `${healthPct}%`;

            StockPulse.updateBadgeCount(stats.unreadNotificationCount || 0);

            renderStatusChart(stats.inStockCount || 0, stats.lowStockCount || 0, stats.outOfStockCount || 0);
            renderRecentProducts(recentProductsBody, stats.recentProducts || []);
            renderAlertList(lowStockContainer, stats.lowStockProducts || [], 'No low-stock products right now.', 'low');
            renderAlertList(outStockContainer, stats.outOfStockProducts || [], 'No out-of-stock products right now.', 'out');
            renderRecentMovements(recentMovementsBody, stats.recentMovements || []);
        } catch (err) {
            StockPulse.showToast(err.message || 'Failed to load dashboard data.', 'error');
        }
    }

    function renderStatusChart(inStock, lowStock, outStock) {
        const canvas = document.getElementById('inventoryStatusChart');
        if (!canvas || typeof Chart === 'undefined') return;

        if (statusChart) {
            statusChart.destroy();
        }

        const total = inStock + lowStock + outStock;
        statusChart = new Chart(canvas, {
            type: 'doughnut',
            data: {
                labels: ['In Stock', 'Low Stock', 'Out of Stock'],
                datasets: [{
                    data: total > 0 ? [inStock, lowStock, outStock] : [1, 0, 0],
                    backgroundColor: total > 0
                        ? ['#10b981', '#f59e0b', '#ef4444']
                        : ['#e2e8f0', '#f59e0b', '#ef4444'],
                    borderWidth: 2,
                    borderColor: '#ffffff',
                    hoverOffset: 6
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                cutout: '66%',
                plugins: {
                    legend: {
                        position: 'bottom',
                        labels: {
                            padding: 18,
                            usePointStyle: true,
                            font: { family: 'Inter', size: 12, weight: '600' }
                        }
                    },
                    tooltip: {
                        enabled: total > 0
                    }
                }
            }
        });
    }

    function renderRecentProducts(tbody, products) {
        if (!tbody) return;
        if (!products.length) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '5', className: 'state-box', textContent: 'No products found.' })
                ])
            );
            return;
        }

        const rows = products.map((p) => {
            const status = p.stockStatus || StockPulse.computeStatus(p.quantity, p.threshold);
            return StockPulse.el('tr', {}, [
                StockPulse.el('td', {}, [
                    StockPulse.el('div', { style: 'font-weight:600;', textContent: p.name }),
                    StockPulse.el('div', { style: 'font-size:0.76rem;color:#64748b;', textContent: p.sku })
                ]),
                StockPulse.el('td', { textContent: p.category }),
                StockPulse.el('td', { textContent: StockPulse.formatCurrency(p.price) }),
                StockPulse.el('td', { style: 'font-weight:600;', textContent: `${p.quantity} / ${p.threshold}` }),
                StockPulse.el('td', {}, [StockPulse.createStatusBadge(status)])
            ]);
        });
        tbody.replaceChildren(...rows);
    }

    function renderAlertList(container, items, emptyMessage, type) {
        if (!container) return;
        if (!items.length) {
            StockPulse.renderEmpty(container, emptyMessage);
            return;
        }

        const table = StockPulse.el('table', {}, [
            StockPulse.el('thead', {}, [
                StockPulse.el('tr', {}, [
                    StockPulse.el('th', { textContent: 'Product' }),
                    StockPulse.el('th', { textContent: 'Qty' }),
                    StockPulse.el('th', { textContent: 'Threshold' }),
                    StockPulse.el('th', { textContent: 'Action' })
                ])
            ]),
            StockPulse.el('tbody', {}, items.map((p) =>
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', {}, [
                        StockPulse.el('div', { style: 'font-weight:600;', textContent: p.name }),
                        StockPulse.el('div', { style: 'font-size:0.75rem;color:#64748b;', textContent: p.sku })
                    ]),
                    StockPulse.el('td', {}, [
                        StockPulse.el('span', {
                            className: type === 'out' ? 'badge badge-out-stock' : 'badge badge-low-stock',
                            textContent: String(p.quantity)
                        })
                    ]),
                    StockPulse.el('td', { textContent: String(p.threshold) }),
                    StockPulse.el('td', {}, [
                        StockPulse.el('a', {
                            href: `stock.html?productId=${encodeURIComponent(p.id)}`,
                            className: 'btn btn-outline btn-sm',
                            textContent: 'Restock'
                        })
                    ])
                ])
            ))
        ]);
        container.replaceChildren(StockPulse.el('div', { className: 'table-wrap' }, [table]));
    }

    function renderRecentMovements(tbody, movements) {
        if (!tbody) return;
        if (!movements.length) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '5', className: 'state-box', textContent: 'No stock movements recorded yet.' })
                ])
            );
            return;
        }

        const rows = movements.map((m) => {
            const isIn = m.movementType === 'IN';
            return StockPulse.el('tr', {}, [
                StockPulse.el('td', {}, [
                    StockPulse.el('div', { style: 'font-weight:600;', textContent: m.productName || `#${m.productId}` }),
                    StockPulse.el('div', { style: 'font-size:0.75rem;color:#64748b;', textContent: m.productSku || '' })
                ]),
                StockPulse.el('td', {}, [
                    StockPulse.el('span', {
                        className: isIn ? 'badge badge-in' : 'badge badge-out',
                        textContent: isIn ? 'STOCK IN' : 'STOCK OUT'
                    })
                ]),
                StockPulse.el('td', {
                    style: `font-weight:700;color:${isIn ? '#059669' : '#2563eb'};`,
                    textContent: `${isIn ? '+' : '-'}${m.quantity}`
                }),
                StockPulse.el('td', { textContent: `${m.previousQuantity} -> ${m.newQuantity}` }),
                StockPulse.el('td', { style: 'font-size:0.8rem;color:#64748b;', textContent: StockPulse.formatDateTime(m.createdAt) })
            ]);
        });
        tbody.replaceChildren(...rows);
    }

    document.addEventListener('DOMContentLoaded', () => {
        loadDashboard();
        const refreshBtn = document.getElementById('refreshDashboardBtn');
        if (refreshBtn) {
            refreshBtn.addEventListener('click', () => {
                loadDashboard();
                StockPulse.showToast('Dashboard refreshed.', 'success');
            });
        }
    });
})();
