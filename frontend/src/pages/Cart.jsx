import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, money } from '../api.js';
import { useCart } from '../cart.jsx';
import { Alert, ProductArt } from '../components.jsx';

export default function Cart() {
  const cart = useCart();
  const navigate = useNavigate();
  const [form, setForm] = useState({ customerName: '', customerEmail: '', shippingAddress: '' });
  const [placing, setPlacing] = useState(false);
  const [error, setError] = useState('');

  if (cart.lines.length === 0) {
    return (
      <div className="empty">
        <h2>Your cart is empty</h2>
        <Link to="/" className="btn btn-primary">Browse products</Link>
      </div>
    );
  }

  const update = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  const placeOrder = async (e) => {
    e.preventDefault();
    setError('');
    setPlacing(true);
    try {
      // order-service prices each line from product-service and reserves stock in inventory-service,
      // then publishes ORDER_PLACED to Kafka so payment-service opens a payment.
      const order = await api.placeOrder({
        ...form,
        items: cart.lines.map((l) => ({ skuCode: l.skuCode, quantity: l.quantity })),
      });
      cart.clear();
      navigate(`/pay/${order.id}`);
    } catch (err) {
      setError(err.message);
      setPlacing(false);
    }
  };

  return (
    <div className="two-col">
      <section className="card">
        <h2>Cart</h2>
        <ul className="lines">
          {cart.lines.map((l) => (
            <li key={l.skuCode} className="line">
              <ProductArt name={l.name} imageUrl={l.imageUrl} size="sm" />
              <div className="line-info">
                <strong>{l.name}</strong>
                <span className="muted">{money(l.price)} each</span>
              </div>
              <div className="qty">
                <button className="btn btn-ghost" onClick={() => cart.setQuantity(l.skuCode, l.quantity - 1)} aria-label="Decrease">−</button>
                <span>{l.quantity}</span>
                <button className="btn btn-ghost" onClick={() => cart.setQuantity(l.skuCode, l.quantity + 1)} aria-label="Increase">+</button>
              </div>
              <span className="line-total">{money(l.price * l.quantity)}</span>
              <button className="btn btn-link" onClick={() => cart.remove(l.skuCode)}>Remove</button>
            </li>
          ))}
        </ul>
        <div className="total-row">
          <span>Total</span>
          <strong>{money(cart.total)}</strong>
        </div>
        <p className="muted small">Final prices are confirmed by the store when you place the order.</p>
      </section>

      <form className="card" onSubmit={placeOrder}>
        <h2>Delivery details</h2>
        <label>
          Full name
          <input required value={form.customerName} onChange={update('customerName')} autoComplete="name" />
        </label>
        <label>
          Email
          <input required type="email" value={form.customerEmail} onChange={update('customerEmail')} autoComplete="email" />
        </label>
        <label>
          Shipping address
          <textarea required rows={3} value={form.shippingAddress} onChange={update('shippingAddress')} autoComplete="street-address" />
        </label>
        <Alert>{error}</Alert>
        <button className="btn btn-primary btn-block" disabled={placing}>
          {placing ? 'Placing order…' : `Place order · ${money(cart.total)}`}
        </button>
      </form>
    </div>
  );
}
