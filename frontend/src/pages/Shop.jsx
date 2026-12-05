import { useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, money } from '../api.js';
import { useCart } from '../cart.jsx';
import { Alert, ProductArt, Spinner } from '../components.jsx';

const ALL = 'All';

export default function Shop() {
  const [products, setProducts] = useState(null);
  const [stock, setStock] = useState({});
  const [error, setError] = useState('');
  const [justAdded, setJustAdded] = useState('');
  const [params, setParams] = useSearchParams();
  const category = params.get('category') ?? ALL;
  const cart = useCart();

  useEffect(() => {
    // Products and stock live in different services; fetch both in parallel through the gateway.
    Promise.all([api.products(), api.inventory()])
      .then(([p, inv]) => {
        setProducts(p);
        setStock(Object.fromEntries(inv.map((i) => [i.skuCode, i.quantity])));
      })
      .catch((e) => setError(e.message));
  }, []);

  // Category buttons come from the data, so a new category in product-service shows up automatically.
  const categories = useMemo(() => {
    if (!products) return [];
    const counts = new Map();
    for (const p of products) counts.set(p.category, (counts.get(p.category) ?? 0) + 1);
    return [[ALL, products.length], ...counts];
  }, [products]);

  const visible = useMemo(
    () => (products ?? []).filter((p) => category === ALL || p.category === category),
    [products, category],
  );

  const chooseCategory = (c) => setParams(c === ALL ? {} : { category: c }, { replace: true });

  const add = (product) => {
    cart.add(product);
    setJustAdded(product.skuCode);
    setTimeout(() => setJustAdded((s) => (s === product.skuCode ? '' : s)), 1200);
  };

  if (error) return <Alert>{error}</Alert>;
  if (!products) return <Spinner label="Loading products…" />;

  return (
    <>
      <section className="hero">
        <h1>{category === ALL ? "Today's picks" : category}</h1>
        <p>Pick something, check out, and pay with a test card on the demo payment gateway.</p>
      </section>

      <div className="chips" role="tablist" aria-label="Categories">
        {categories.map(([name, count]) => (
          <button
            key={name}
            role="tab"
            aria-selected={category === name}
            className={`chip ${category === name ? 'chip-active' : ''}`}
            onClick={() => chooseCategory(name)}
          >
            {name} <span className="chip-count">{count}</span>
          </button>
        ))}
      </div>

      {visible.length === 0 && <p className="muted">No products in this category.</p>}

      <div className="grid">
        {visible.map((p) => {
          const available = stock[p.skuCode] ?? 0;
          const inCart = cart.quantityOf(p.skuCode);
          const canAdd = inCart < available;
          return (
            <article key={p.id} className="card product">
              <ProductArt name={p.name} imageUrl={p.imageUrl} />
              <div className="product-body">
                <span className="category-tag">{p.category}</span>
                <h3>{p.name}</h3>
                <p className="muted">{p.description}</p>
                <div className="product-foot">
                  <span className="price">{money(p.price)}</span>
                  <StockLabel available={available} />
                </div>
                <button className="btn btn-primary btn-block" disabled={!canAdd} onClick={() => add(p)}>
                  {available === 0
                    ? 'Out of stock'
                    : !canAdd
                      ? 'All stock in cart'
                      : justAdded === p.skuCode
                        ? 'Added ✓'
                        : 'Add to cart'}
                </button>
              </div>
            </article>
          );
        })}
      </div>
    </>
  );
}

function StockLabel({ available }) {
  if (available === 0) return <span className="stock stock-out">Sold out</span>;
  if (available <= 5) return <span className="stock stock-low">Only {available} left</span>;
  return <span className="stock stock-ok">In stock</span>;
}
