/**
 * StockPulse Products Management Controller
 */
(() => {
    let productsCache = [];
    let deleteTargetId = null;
    let searchTimer = null;

    function getFilterParams() {
        const search = document.getElementById('productSearchInput').value.trim();
        const category = document.getElementById('categoryFilter').value;
        const status = document.getElementById('statusFilter').value;
        const sortValue = document.getElementById('sortSelect').value;
        const [sortBy, sortDir] = sortValue.split(':');

        const params = new URLSearchParams();
        if (search) params.set('search', search);
        if (category && category !== 'ALL') params.set('category', category);
        if (status && status !== 'ALL') params.set('status', status);
        if (sortBy) params.set('sortBy', sortBy);
        if (sortDir) params.set('sortDir', sortDir);
        return params.toString();
    }

    async function loadProducts() {
        const tbody = document.getElementById('productsTableBody');
        tbody.replaceChildren(
            StockPulse.el('tr', {}, [
                StockPulse.el('td', { colspan: '8', className: 'state-box', textContent: 'Loading products...' })
            ])
        );

        try {
            const query = getFilterParams();
            const url = query ? `api/products?${query}` : 'api/products';
            const res = await StockPulse.apiFetch(url);
            const data = res.data || {};
            productsCache = data.products || [];
            populateCategories(data.categories || []);
            renderProductsTable(productsCache);
        } catch (err) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '8', className: 'state-box', style: 'color:#dc2626;', textContent: err.message })
                ])
            );
        }
    }

    function populateCategories(categories) {
        const select = document.getElementById('categoryFilter');
        const current = select.value;
        const options = [StockPulse.el('option', { value: 'ALL', textContent: 'All Categories' })];
        categories.forEach((cat) => {
            options.push(StockPulse.el('option', { value: cat, textContent: cat }));
        });
        select.replaceChildren(...options);
        if (categories.includes(current)) {
            select.value = current;
        }
    }

    function renderProductsTable(products) {
        const tbody = document.getElementById('productsTableBody');
        const countLabel = document.getElementById('productCountLabel');
        if (countLabel) {
            countLabel.textContent = `${products.length} product${products.length === 1 ? '' : 's'}`;
        }

        if (!products.length) {
            tbody.replaceChildren(
                StockPulse.el('tr', {}, [
                    StockPulse.el('td', { colspan: '8', className: 'state-box', textContent: 'No products match the current filters.' })
                ])
            );
            return;
        }

        const rows = products.map((p) => {
            const status = p.stockStatus || StockPulse.computeStatus(p.quantity, p.threshold);
            return StockPulse.el('tr', {}, [
                StockPulse.el('td', { style: 'font-weight:600;color:#64748b;', textContent: `#${p.id}` }),
                StockPulse.el('td', {}, [
                    StockPulse.el('div', { style: 'font-weight:600;', textContent: p.name }),
                    StockPulse.el('div', {
                        style: 'font-size:0.75rem;color:#64748b;max-width:240px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;',
                        textContent: p.description || 'No description'
                    })
                ]),
                StockPulse.el('td', {}, [
                    StockPulse.el('code', {
                        style: 'background:#f1f5f9;padding:3px 7px;border-radius:6px;font-size:0.8rem;',
                        textContent: p.sku
                    })
                ]),
                StockPulse.el('td', {}, [
                    StockPulse.el('span', { className: 'category-pill', textContent: p.category })
                ]),
                StockPulse.el('td', { style: 'font-weight:600;', textContent: StockPulse.formatCurrency(p.price) }),
                StockPulse.el('td', {}, [
                    StockPulse.el('span', { style: 'font-weight:700;', textContent: String(p.quantity) }),
                    StockPulse.el('span', { style: 'color:#64748b;font-size:0.78rem;', textContent: ` (min ${p.threshold})` })
                ]),
                StockPulse.el('td', {}, [StockPulse.createStatusBadge(status)]),
                StockPulse.el('td', {}, [
                    StockPulse.el('div', { className: 'td-actions' }, [
                        StockPulse.el('button', {
                            type: 'button',
                            className: 'btn btn-outline btn-sm',
                            textContent: 'View',
                            onClick: () => openViewModal(p.id)
                        }),
                        StockPulse.el('a', {
                            href: `stock.html?productId=${encodeURIComponent(p.id)}`,
                            className: 'btn btn-success btn-sm',
                            textContent: 'Stock'
                        }),
                        StockPulse.el('button', {
                            type: 'button',
                            className: 'btn btn-primary btn-sm',
                            textContent: 'Edit',
                            onClick: () => openEditModal(p.id)
                        }),
                        StockPulse.el('button', {
                            type: 'button',
                            className: 'btn btn-danger btn-sm',
                            textContent: 'Delete',
                            onClick: () => openDeleteModal(p)
                        })
                    ])
                ])
            ]);
        });
        tbody.replaceChildren(...rows);
    }

    function openAddModal() {
        document.getElementById('productModalTitle').textContent = 'Add New Product';
        document.getElementById('productForm').reset();
        document.getElementById('productId').value = '';
        document.getElementById('productThreshold').value = '10';
        document.getElementById('productQuantity').value = '0';
        hideFormAlert();
        updateLiveStatusPreview();
        document.getElementById('productModalBackdrop').classList.add('open');
    }

    async function openEditModal(id) {
        hideFormAlert();
        try {
            const res = await StockPulse.apiFetch(`api/products?id=${encodeURIComponent(id)}`);
            const p = res.data;
            document.getElementById('productModalTitle').textContent = `Edit Product (#${p.id})`;
            document.getElementById('productId').value = p.id;
            document.getElementById('productName').value = p.name || '';
            document.getElementById('productSku').value = p.sku || '';
            document.getElementById('productCategory').value = p.category || '';
            document.getElementById('productPrice').value = p.price ?? 0;
            document.getElementById('productQuantity').value = p.quantity ?? 0;
            document.getElementById('productThreshold').value = p.threshold ?? 10;
            document.getElementById('productDescription').value = p.description || '';
            updateLiveStatusPreview();
            document.getElementById('productModalBackdrop').classList.add('open');
        } catch (err) {
            StockPulse.showToast(err.message || 'Unable to load product details.', 'error');
        }
    }

    async function openViewModal(id) {
        try {
            const res = await StockPulse.apiFetch(`api/products?id=${encodeURIComponent(id)}`);
            const p = res.data;
            const status = p.stockStatus || StockPulse.computeStatus(p.quantity, p.threshold);

            const grid = document.getElementById('viewProductGrid');
            grid.replaceChildren(
                detailCell('Product ID', `#${p.id}`),
                detailCell('SKU / Code', p.sku),
                detailCell('Product Name', p.name),
                detailCell('Category', p.category),
                detailCell('Unit Price', StockPulse.formatCurrency(p.price)),
                detailCell('Current Quantity', `${p.quantity} units`),
                detailCell('Low Stock Threshold', `${p.threshold} units`),
                StockPulse.el('div', { className: 'detail-item' }, [
                    StockPulse.el('div', { className: 'detail-label', textContent: 'Stock Status' }),
                    StockPulse.el('div', { className: 'detail-value' }, [StockPulse.createStatusBadge(status)])
                ]),
                detailCell('Created Date', StockPulse.formatDateTime(p.createdAt)),
                detailCell('Last Updated', StockPulse.formatDateTime(p.updatedAt)),
                StockPulse.el('div', { className: 'detail-item full' }, [
                    StockPulse.el('div', { className: 'detail-label', textContent: 'Description' }),
                    StockPulse.el('div', { className: 'detail-value', style: 'font-weight:400;', textContent: p.description || 'No description provided.' })
                ])
            );

            const quickStockBtn = document.getElementById('viewQuickStockLink');
            if (quickStockBtn) {
                quickStockBtn.href = `stock.html?productId=${encodeURIComponent(p.id)}`;
            }
            document.getElementById('viewModalBackdrop').classList.add('open');
        } catch (err) {
            StockPulse.showToast(err.message || 'Failed to load product.', 'error');
        }
    }

    function detailCell(label, value) {
        return StockPulse.el('div', { className: 'detail-item' }, [
            StockPulse.el('div', { className: 'detail-label', textContent: label }),
            StockPulse.el('div', { className: 'detail-value', textContent: value })
        ]);
    }

    function openDeleteModal(product) {
        deleteTargetId = product.id;
        document.getElementById('deleteConfirmText').textContent =
            `Are you sure you want to delete "${product.name}" (SKU: ${product.sku})? This will also remove its stock movement history and notifications.`;
        document.getElementById('deleteModalBackdrop').classList.add('open');
    }

    function closeAllModals() {
        document.getElementById('productModalBackdrop').classList.remove('open');
        document.getElementById('viewModalBackdrop').classList.remove('open');
        document.getElementById('deleteModalBackdrop').classList.remove('open');
        deleteTargetId = null;
    }

    function showFormAlert(message) {
        const box = document.getElementById('productFormAlert');
        box.textContent = message;
        box.className = 'alert-banner error show';
    }

    function hideFormAlert() {
        const box = document.getElementById('productFormAlert');
        box.textContent = '';
        box.className = 'alert-banner';
    }

    function updateLiveStatusPreview() {
        const qty = Number(document.getElementById('productQuantity').value || 0);
        const threshold = Number(document.getElementById('productThreshold').value || 0);
        const preview = document.getElementById('liveStatusPreview');
        if (!preview) return;
        const status = StockPulse.computeStatus(qty, threshold);
        preview.replaceChildren(StockPulse.createStatusBadge(status));
    }

    async function handleProductSubmit(e) {
        e.preventDefault();
        hideFormAlert();

        const id = document.getElementById('productId').value.trim();
        const name = document.getElementById('productName').value.trim();
        const sku = document.getElementById('productSku').value.trim();
        const category = document.getElementById('productCategory').value.trim() || 'General';
        const price = Number(document.getElementById('productPrice').value);
        const quantity = Number(document.getElementById('productQuantity').value);
        const threshold = Number(document.getElementById('productThreshold').value);
        const description = document.getElementById('productDescription').value.trim();

        if (!name) {
            showFormAlert('Product name is required.');
            return;
        }
        if (!sku) {
            showFormAlert('SKU / Product Code is required.');
            return;
        }
        if (Number.isNaN(price) || price < 0) {
            showFormAlert('Price must be zero or greater.');
            return;
        }
        if (!Number.isInteger(quantity) || quantity < 0) {
            showFormAlert('Quantity must be a whole number of 0 or greater.');
            return;
        }
        if (!Number.isInteger(threshold) || threshold < 0) {
            showFormAlert('Threshold must be a whole number of 0 or greater.');
            return;
        }

        const saveBtn = document.getElementById('saveProductBtn');
        saveBtn.disabled = true;

        try {
            const payload = { name, sku, category, description, price, quantity, threshold };
            const isEdit = Boolean(id);
            const url = isEdit ? `api/products?id=${encodeURIComponent(id)}` : 'api/products';
            const res = await StockPulse.apiFetch(url, {
                method: isEdit ? 'PUT' : 'POST',
                body: JSON.stringify(payload)
            });

            closeAllModals();
            StockPulse.showToast(res.message || 'Product saved.', 'success');

            const generatedNotification = res?.data?.notification;
            if (generatedNotification) {
                const type = generatedNotification.notificationType === 'OUT_OF_STOCK' ? 'error' : 'warning';
                StockPulse.showToast(generatedNotification.message, type);
            }

            await Promise.all([loadProducts(), StockPulse.refreshUnreadBadge()]);
        } catch (err) {
            showFormAlert(err.message || 'Failed to save product.');
        } finally {
            saveBtn.disabled = false;
        }
    }

    async function confirmDelete() {
        if (!deleteTargetId) return;
        const btn = document.getElementById('confirmDeleteBtn');
        btn.disabled = true;
        try {
            const res = await StockPulse.apiFetch(`api/products?id=${encodeURIComponent(deleteTargetId)}`, {
                method: 'DELETE'
            });
            closeAllModals();
            StockPulse.showToast(res.message || 'Product deleted.', 'success');
            await Promise.all([loadProducts(), StockPulse.refreshUnreadBadge()]);
        } catch (err) {
            StockPulse.showToast(err.message || 'Unable to delete product.', 'error');
        } finally {
            btn.disabled = false;
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        const urlParams = new URLSearchParams(window.location.search);
        const initialSearch = urlParams.get('search');
        const initialStatus = urlParams.get('status');
        if (initialSearch) {
            document.getElementById('productSearchInput').value = initialSearch;
            const globalInput = document.getElementById('globalSearchInput');
            if (globalInput) globalInput.value = initialSearch;
        }
        if (initialStatus && ['IN_STOCK', 'LOW_STOCK', 'OUT_OF_STOCK'].includes(initialStatus.toUpperCase())) {
            document.getElementById('statusFilter').value = initialStatus.toUpperCase();
        }

        document.getElementById('addProductBtn').addEventListener('click', openAddModal);
        document.getElementById('productForm').addEventListener('submit', handleProductSubmit);
        document.getElementById('confirmDeleteBtn').addEventListener('click', confirmDelete);

        document.getElementById('productQuantity').addEventListener('input', updateLiveStatusPreview);
        document.getElementById('productThreshold').addEventListener('input', updateLiveStatusPreview);

        document.getElementById('productSearchInput').addEventListener('input', () => {
            clearTimeout(searchTimer);
            searchTimer = setTimeout(loadProducts, 250);
        });
        document.getElementById('categoryFilter').addEventListener('change', loadProducts);
        document.getElementById('statusFilter').addEventListener('change', loadProducts);
        document.getElementById('sortSelect').addEventListener('change', loadProducts);
        document.getElementById('resetFiltersBtn').addEventListener('click', () => {
            document.getElementById('productSearchInput').value = '';
            document.getElementById('categoryFilter').value = 'ALL';
            document.getElementById('statusFilter').value = 'ALL';
            document.getElementById('sortSelect').value = 'created_at:desc';
            loadProducts();
        });

        document.querySelectorAll('[data-close-modal]').forEach((btn) => {
            btn.addEventListener('click', closeAllModals);
        });

        document.querySelectorAll('.modal-backdrop').forEach((backdrop) => {
            backdrop.addEventListener('click', (e) => {
                if (e.target === backdrop) closeAllModals();
            });
        });

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') closeAllModals();
        });

        loadProducts();
    });
})();
