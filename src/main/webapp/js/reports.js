/**
 * StockPulse Inventory Reports Controller
 */
(() => {
    let categoryChart = null;
    let latestStats = null;

    async function loadReports() {
        try {
            const res = await StockPulse.apiFetch('api/dashboard');
            const stats = res.data || {};
            latestStats = stats;

            document.getElementById('reportInventoryValue').textContent =
                StockPulse.formatCurrency(stats.totalInventoryValue);
            document.getElementById('reportTotalProducts').textContent =
                StockPulse.formatNumber(stats.totalProducts);
            document.getElementById('reportTotalUnits').textContent =
                StockPulse.formatNumber(stats.totalStockUnits);

            const mov = stats.movementSummary || {};
            document.getElementById('reportTotalMovements').textContent =
                StockPulse.formatNumber(mov.totalMovements || 0);
            document.getElementById('reportUnitsIn').textContent =
                `+${StockPulse.formatNumber(mov.totalInUnits || 0)}`;
            document.getElementById('reportUnitsOut').textContent =
                `-${StockPulse.formatNumber(mov.totalOutUnits || 0)}`;

            const categories = stats.categorySummary || [];
            renderCategoryTable(categories);
            renderCategoryChart(categories);
            renderAlertReportTable('reportLowStockBody', stats.lowStockProducts || [], 'No low-stock products.', 'low');
            renderAlertReportTable('reportOutStockBody', stats.outOfStockProducts || [], 'No out-of-stock products.', 'out');
        } catch (err) {
            StockPulse.showToast(err.message || 'Unable to load reports.', 'error');
        }
    }

    function renderCategoryTable(categories) {
        const tbody = document.getElementById('categorySummaryBody');
        if (!categories.length) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '4', className: 'state-box', textContent: 'No category data available.' })
                ])
            );
            return;
        }

        const rows = categories.map((c) =>
            StockPulse.el('tr', {}, [
                StockPulse.el('td', { style: 'font-weight:600;', textContent: c.category || 'General' }),
                StockPulse.el('td', { textContent: StockPulse.formatNumber(c.productCount) }),
                StockPulse.el('td', { textContent: StockPulse.formatNumber(c.totalUnits) }),
                StockPulse.el('td', { style: 'font-weight:700;', textContent: StockPulse.formatCurrency(c.totalValue) })
            ])
        );
        tbody.replaceChildren(...rows);
    }

    function renderCategoryChart(categories) {
        const canvas = document.getElementById('categoryValueChart');
        if (!canvas || typeof Chart === 'undefined') return;

        if (categoryChart) {
            categoryChart.destroy();
        }

        categoryChart = new Chart(canvas, {
            type: 'bar',
            data: {
                labels: categories.map((c) => c.category || 'General'),
                datasets: [{
                    label: 'Inventory Value ($)',
                    data: categories.map((c) => Number(c.totalValue || 0)),
                    backgroundColor: '#2563eb',
                    borderRadius: 6
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: { display: false }
                },
                scales: {
                    y: {
                        beginAtZero: true,
                        grid: { color: '#f1f5f9' }
                    },
                    x: {
                        grid: { display: false }
                    }
                }
            }
        });
    }

    function renderAlertReportTable(tbodyId, products, emptyMsg, type) {
        const tbody = document.getElementById(tbodyId);
        if (!products.length) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '5', className: 'state-box', textContent: emptyMsg })
                ])
            );
            return;
        }

        const rows = products.map((p) =>
            StockPulse.el('tr', {}, [
                StockPulse.el('td', {}, [
                    StockPulse.el('div', { style: 'font-weight:600;', textContent: p.name }),
                    StockPulse.el('div', { style: 'font-size:0.75rem;color:#64748b;', textContent: p.sku })
                ]),
                StockPulse.el('td', { textContent: p.category }),
                StockPulse.el('td', {}, [
                    StockPulse.el('span', {
                        className: type === 'out' ? 'badge badge-out-stock' : 'badge badge-low-stock',
                        textContent: String(p.quantity)
                    })
                ]),
                StockPulse.el('td', { textContent: String(p.threshold) }),
                StockPulse.el('td', { textContent: StockPulse.formatCurrency(p.price) })
            ])
        );
        tbody.replaceChildren(...rows);
    }

    document.addEventListener('DOMContentLoaded', () => {
        loadReports();
        const refreshBtn = document.getElementById('refreshReportsBtn');
        if (refreshBtn) {
            refreshBtn.addEventListener('click', () => {
                loadReports();
                StockPulse.showToast('Reports refreshed.', 'success');
            });
        }
        const printBtn = document.getElementById('printReportBtn');
        if (printBtn) {
            printBtn.addEventListener('click', () => window.print());
        }
        const exportBtn = document.getElementById('exportReportCsvBtn');
        if (exportBtn) {
            exportBtn.addEventListener('click', () => {
                const cats = latestStats?.categorySummary || [];
                if (!cats.length) {
                    StockPulse.showToast('No category data to export.', 'warning');
                    return;
                }
                StockPulse.downloadCsv(
                    'stockpulse-category-report.csv',
                    ['Category', 'Products', 'Total Units', 'Total Value'],
                    cats.map((c) => [c.category || 'General', c.productCount, c.totalUnits, c.totalValue])
                );
                StockPulse.showToast('Category report CSV exported.', 'success');
            });
        }
    });
})();
