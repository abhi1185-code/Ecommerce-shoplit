import { useEffect, useState } from 'react';
import { api, money } from '../api.js';
import { useCart } from '../cart.jsx';
import { Alert, ProductArt, Spinner } from '../components.jsx';

export default function Shop() {
  const [products, setProducts] = useState(null);
  const [stock, setStock] = useState({});
  const [error, setError] = useState('');
  const [justAdded, setJustAdded] = useState('');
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
        <h1>Today's picks</h1>
        <p>Pick something, check out, and pay with a test card on the demo payment gateway.</p>
      </section>

      <div className="grid">
        {products.map((p) => {
          const available = stock[p.skuCode] ?? 0;
          const inCart = cart.quantityOf(p.skuCode);
          const canAdd = inCart < available;
          return (
            <article key={p.id} className="card product">
              <ProductArt name={p.name} />
              <div className="product-body">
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
