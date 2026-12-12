/**
 * StockPulse Stock IN / Stock OUT Controller
 */
(() => {
    let productsMap = new Map();

    async function loadProductsAndMovements(preselectId = null) {
        try {
            const [prodRes, moveRes] = await Promise.all([
                StockPulse.apiFetch('api/products?sortBy=name&sortDir=asc'),
                StockPulse.apiFetch('api/stock')
            ]);

            const products = prodRes?.data?.products || [];
            productsMap = new Map(products.map((p) => [String(p.id), p]));

            populateProductSelect('stockInProduct', products, preselectId);
            populateProductSelect('stockOutProduct', products, preselectId);

            updateProductPreview('stockInProduct', 'stockInPreview', 'stockInQty', 'IN');
            updateProductPreview('stockOutProduct', 'stockOutPreview', 'stockOutQty', 'OUT');

            renderMovementsTable(moveRes?.data || []);
        } catch (err) {
            StockPulse.showToast(err.message || 'Failed to load stock data.', 'error');
        }
    }

    function populateProductSelect(selectId, products, preselectId) {
        const select = document.getElementById(selectId);
        const currentValue = preselectId || select.value;
        const options = [StockPulse.el('option', { value: '', textContent: '-- Select a product --' })];

        products.forEach((p) => {
            options.push(
                StockPulse.el('option', {
                    value: String(p.id),
                    textContent: `${p.name} (${p.sku}) — Available: ${p.quantity}`
                })
            );
        });

        select.replaceChildren(...options);
        if (currentValue && productsMap.has(String(currentValue))) {
            select.value = String(currentValue);
        }
    }

    function updateProductPreview(selectId, previewId, qtyInputId = null, mode = null) {
        const select = document.getElementById(selectId);
        const box = document.getElementById(previewId);
        const product = productsMap.get(select.value);

        if (!product) {
            box.replaceChildren(
                StockPulse.el('span', { style: 'color:#64748b;font-size:0.85rem;', textContent: 'Select a product to view available stock and threshold.' })
            );
            return;
        }

        const rawDelta = qtyInputId ? Number(document.getElementById(qtyInputId).value) : 0;
        const hasDelta = Number.isInteger(rawDelta) && rawDelta > 0 && mode;
        const projectedQty = mode === 'IN' ? product.quantity + rawDelta : product.quantity - rawDelta;
        const invalidOut = mode === 'OUT' && hasDelta && projectedQty < 0;

        const status = hasDelta && !invalidOut
            ? StockPulse.computeStatus(projectedQty, product.threshold)
            : (product.stockStatus || StockPulse.computeStatus(product.quantity, product.threshold));

        const children = [
            StockPulse.el('div', {}, [
                StockPulse.el('div', { style: 'font-size:0.78rem;color:#64748b;', textContent: 'Available Quantity' }),
                StockPulse.el('div', { style: 'font-size:1.15rem;font-weight:700;', textContent: `${product.quantity} units` })
            ]),
            StockPulse.el('div', {}, [
                StockPulse.el('div', { style: 'font-size:0.78rem;color:#64748b;', textContent: 'Threshold' }),
                StockPulse.el('div', { style: 'font-size:1rem;font-weight:600;', textContent: `${product.threshold} units` })
            ])
        ];

        if (hasDelta) {
            children.push(
                StockPulse.el('div', {}, [
                    StockPulse.el('div', { style: 'font-size:0.78rem;color:#64748b;', textContent: 'Projected Stock' }),
                    StockPulse.el('div', {
                        style: `font-size:1.1rem;font-weight:700;color:${invalidOut ? '#dc2626' : '#0f172a'};`,
                        textContent: invalidOut ? 'Insufficient Stock' : `${projectedQty} units`
                    })
                ])
            );
        }

        children.push(
            invalidOut
                ? StockPulse.el('span', { className: 'badge badge-out-stock', textContent: 'EXCEEDS STOCK' })
                : StockPulse.createStatusBadge(status)
        );

        box.replaceChildren(...children);
    }

    function showBanner(elementId, message, type) {
        const box = document.getElementById(elementId);
        box.textContent = message;
        box.className = `alert-banner ${type} show`;
    }

    function hideBanner(elementId) {
        const box = document.getElementById(elementId);
        box.textContent = '';
        box.className = 'alert-banner';
    }

    async function handleStockSubmit(event, movementType, selectId, qtyInputId, alertId, btnId) {
        event.preventDefault();
        hideBanner(alertId);

        const productId = Number(document.getElementById(selectId).value);
        const quantity = Number(document.getElementById(qtyInputId).value);

        if (!productId) {
            showBanner(alertId, 'Please select a product.', 'error');
            return;
        }
        if (!Number.isInteger(quantity) || quantity <= 0) {
            showBanner(alertId, 'Please enter a positive whole number greater than zero.', 'error');
            return;
        }

        const selected = productsMap.get(String(productId));
        if (movementType === 'OUT' && selected && quantity > selected.quantity) {
            showBanner(
                alertId,
                `Insufficient stock for ${selected.name}. Available: ${selected.quantity}, Requested: ${quantity}.`,
                'error'
            );
            return;
        }

        const btn = document.getElementById(btnId);
        btn.disabled = true;

        try {
            const res = await StockPulse.apiFetch('api/stock', {
                method: 'POST',
                body: JSON.stringify({ productId, movementType, quantity })
            });

            document.getElementById(qtyInputId).value = '';
            const updatedProduct = res?.data?.product;
            const successMsg = updatedProduct
                ? `${res.message}. ${updatedProduct.name} new stock: ${updatedProduct.quantity}.`
                : res.message;

            showBanner(alertId, successMsg, 'success');
            StockPulse.showToast(successMsg, 'success');

            const generatedNotification = res?.data?.notification;
            if (generatedNotification) {
                const toastType = generatedNotification.notificationType === 'OUT_OF_STOCK' ? 'error' : 'warning';
                StockPulse.showToast(generatedNotification.message, toastType);
            }

            await Promise.all([
                loadProductsAndMovements(String(productId)),
                StockPulse.refreshUnreadBadge()
            ]);
        } catch (err) {
            showBanner(alertId, err.message || 'Stock operation failed.', 'error');
            StockPulse.showToast(err.message || 'Stock operation failed.', 'error');
        } finally {
            btn.disabled = false;
        }
    }

    function renderMovementsTable(movements) {
        const tbody = document.getElementById('stockMovementsBody');
        if (!movements.length) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '6', className: 'state-box', textContent: 'No stock movements recorded yet.' })
                ])
            );
            return;
        }

        const rows = movements.slice(0, 15).map((m) => {
            const isIn = m.movementType === 'IN';
            return StockPulse.el('tr', {}, [
                StockPulse.el('td', {}, [
                    StockPulse.el('div', { style: 'font-weight:600;', textContent: m.productName || `#${m.productId}` }),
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
                StockPulse.el('td', { style: 'font-size:0.82rem;color:#64748b;', textContent: StockPulse.formatDateTime(m.createdAt) })
            ]);
        });
        tbody.replaceChildren(...rows);
    }

    document.addEventListener('DOMContentLoaded', () => {
        const params = new URLSearchParams(window.location.search);
        const preselectId = params.get('productId');

        document.getElementById('stockInProduct').addEventListener('change', () => {
            hideBanner('stockInAlert');
            updateProductPreview('stockInProduct', 'stockInPreview', 'stockInQty', 'IN');
        });
        document.getElementById('stockInQty').addEventListener('input', () => {
            updateProductPreview('stockInProduct', 'stockInPreview', 'stockInQty', 'IN');
        });
        document.getElementById('stockOutProduct').addEventListener('change', () => {
            hideBanner('stockOutAlert');
            updateProductPreview('stockOutProduct', 'stockOutPreview', 'stockOutQty', 'OUT');
        });
        document.getElementById('stockOutQty').addEventListener('input', () => {
            updateProductPreview('stockOutProduct', 'stockOutPreview', 'stockOutQty', 'OUT');
        });

        document.getElementById('stockInForm').addEventListener('submit', (e) =>
            handleStockSubmit(e, 'IN', 'stockInProduct', 'stockInQty', 'stockInAlert', 'stockInSubmitBtn')
        );
        document.getElementById('stockOutForm').addEventListener('submit', (e) =>
            handleStockSubmit(e, 'OUT', 'stockOutProduct', 'stockOutQty', 'stockOutAlert', 'stockOutSubmitBtn')
        );

        loadProductsAndMovements(preselectId);
    });
})();
