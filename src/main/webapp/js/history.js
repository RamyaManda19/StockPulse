/**
 * StockPulse Stock Movement History Controller
 */
(() => {
    let allMovements = [];

    async function loadHistory() {
        const tbody = document.getElementById('historyTableBody');
        tbody.replaceChildren(
            StockPulse.el('tr', {}, [
                StockPulse.el('td', { colspan: '6', className: 'state-box', textContent: 'Loading stock history...' })
            ])
        );

        try {
            const res = await StockPulse.apiFetch('api/stock');
            allMovements = res.data || [];
            applyFilters();
        } catch (err) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '6', className: 'state-box', style: 'color:#dc2626;', textContent: err.message })
                ])
            );
        }
    }

    let filteredMovements = [];

    function applyFilters() {
        const search = document.getElementById('historySearchInput').value.trim().toLowerCase();
        const typeFilter = document.getElementById('historyTypeFilter').value;

        filteredMovements = allMovements.filter((m) => {
            if (typeFilter !== 'ALL' && m.movementType !== typeFilter) return false;
            if (search) {
                const nameMatch = (m.productName || '').toLowerCase().includes(search);
                const skuMatch = (m.productSku || '').toLowerCase().includes(search);
                return nameMatch || skuMatch;
            }
            return true;
        });

        renderTable(filteredMovements);
    }

    function renderTable(movements) {
        const tbody = document.getElementById('historyTableBody');
        const countLabel = document.getElementById('historyCountLabel');
        if (countLabel) {
            countLabel.textContent = `${movements.length} record${movements.length === 1 ? '' : 's'}`;
        }

        if (!movements.length) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '6', className: 'state-box', textContent: 'No stock movement records found.' })
                ])
            );
            return;
        }

        const rows = movements.map((m) => {
            const isIn = m.movementType === 'IN';
            return StockPulse.el('tr', {}, [
                StockPulse.el('td', {}, [
                    StockPulse.el('div', { style: 'font-weight:600;', textContent: m.productName || `Product #${m.productId}` }),
                    StockPulse.el('div', { style: 'font-size:0.76rem;color:#64748b;', textContent: m.productSku || '' })
                ]),
                StockPulse.el('td', {}, [
                    StockPulse.el('span', {
                        className: isIn ? 'badge badge-in' : 'badge badge-out',
                        textContent: isIn ? 'STOCK IN' : 'STOCK OUT'
                    })
                ]),
                StockPulse.el('td', { textContent: String(m.previousQuantity) }),
                StockPulse.el('td', {
                    style: `font-weight:700;color:${isIn ? '#059669' : '#2563eb'};`,
                    textContent: `${isIn ? '+' : '-'}${m.quantity}`
                }),
                StockPulse.el('td', { style: 'font-weight:700;', textContent: String(m.newQuantity) }),
                StockPulse.el('td', { style: 'font-size:0.84rem;color:#64748b;', textContent: StockPulse.formatDateTime(m.createdAt) })
            ]);
        });
        tbody.replaceChildren(...rows);
    }

    document.addEventListener('DOMContentLoaded', () => {
        document.getElementById('historySearchInput').addEventListener('input', applyFilters);
        document.getElementById('historyTypeFilter').addEventListener('change', applyFilters);
        document.getElementById('refreshHistoryBtn').addEventListener('click', loadHistory);
        const exportBtn = document.getElementById('exportHistoryCsvBtn');
        if (exportBtn) {
            exportBtn.addEventListener('click', () => {
                if (!filteredMovements.length) {
                    StockPulse.showToast('No movement records to export.', 'warning');
                    return;
                }
                StockPulse.downloadCsv(
                    'stockpulse-stock-history.csv',
                    ['Product', 'SKU', 'Movement Type', 'Previous Qty', 'Changed Qty', 'New Qty', 'Date'],
                    filteredMovements.map((m) => [
                        m.productName || `#${m.productId}`,
                        m.productSku || '',
                        m.movementType,
                        m.previousQuantity,
                        m.quantity,
                        m.newQuantity,
                        m.createdAt
                    ])
                );
                StockPulse.showToast('Stock history CSV exported.', 'success');
            });
        }
        loadHistory();
    });
})();
