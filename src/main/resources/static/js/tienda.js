(() => {
    const featured = document.getElementById('lista-destacados');
    const catalog = document.getElementById('lista-productos');
    const search = document.getElementById('buscar-productos');
    const category = document.getElementById('filtrar-categoria');
    const result = document.getElementById('resultado-catalogo');
    if (!featured && !catalog) return;
    let products = [];
    const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
    const money = v => Number(v || 0).toLocaleString('es-PE', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    function card(p) {
        const image = p.imagenUrl || '';
        const category = p.categoria?.nombreCategoria || 'Juguetes';
        const stock = Number(p.stockActual || 0);
        return `<article class="product-card" id="producto-${p.idProducto}">
            <div class="product-image-wrap">${image ? `<img src="${esc(image)}" alt="${esc(p.nombreJuguete)}" loading="lazy" 
            onerror="this.remove();this.parentElement.querySelector('.product-image-placeholder').hidden=false;">` : ''}
            <span class="product-image-placeholder" ${image ? 'hidden' : ''} aria-hidden="true">🧸</span></div>
            <div class="product-info"><span class="product-category">${esc(category)}</span><h3>${esc(p.nombreJuguete)}
            </h3><p class="product-description">${esc(p.descripcionPedagogica || 'Un juguete para crear nuevas aventuras.')}
            </p><div class="product-bottom"><span class="product-price">S/ ${money(p.precio)}</span><span class="product-stock">${stock > 0 ? 'Disponible: ' + stock : 'Agotado'}</span></div></div>
        </article>`;
    }
    const empty = m => `<div class="empty-state"><span class="empty-emoji">🧸</span>${esc(m)}</div>`;
    function fillCategories() {
        if (!category) return;
        const cats = [...new Map(products.filter(p => p.categoria).
            map(p => [p.categoria.idCategoria, p.categoria.nombreCategoria])).entries()].
            sort((a, b) => a[1].localeCompare(b[1], 'es'));
        category.innerHTML = '<option value="">Todas las categorías</option>' + cats.map(([id, n]) => `<option value="${id}">${esc(n)}</option>`).join('');
    }
    function render() {
        if (featured) featured.innerHTML = products.length ? products.slice(0, 4).map(card).join('') : empty('Aún no hay productos publicados.');
        if (catalog) {
            const q = (search?.value || '').trim().toLocaleLowerCase('es');
            const c = category?.value || '';
            const f = products.filter(p => {
                const h = `${p.nombreJuguete || ''} ${p.descripcionPedagogica || ''} ${p.categoria?.nombreCategoria || ''}`.
                    toLocaleLowerCase('es'); return h.includes(q) && (!c || String(p.categoria?.idCategoria) === c);
            });
            catalog.innerHTML = f.length ? f.map(card).join('') : empty('No encontramos productos con esos filtros.'); if (result)
                result.textContent = `${f.length} producto${f.length === 1 ? '' : 's'} encontrado${f.length === 1 ? '' : 's'}`;
        }
    }
    fetch('/api/productos').then(r => {
        if (!r.ok) throw new Error();
        return r.json();
    }).then(data => {
        products = Array.isArray(data) ? data : []; fillCategories(); render();
    })
        .catch(() => {
            if (featured) featured.innerHTML = empty('No se pudo cargar el catálogo.');
            if (catalog) catalog.innerHTML = empty('No se pudo cargar el catálogo.');
        });
    search?.addEventListener('input', render); category?.addEventListener('change', render);
})();
