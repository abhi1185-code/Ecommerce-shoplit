import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, money } from '../api.js';
import { Alert, Spinner, StatusPill } from '../components.jsx';

export default function Orders() {
  const [orders, setOrders] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.orders()
      .then((list) => setOrders([...list].sort((a, b) => b.id - a.id)))
      .catch((e) => setError(e.message));
  }, []);

  if (error) return <Alert>{error}</Alert>;
  if (!orders) return <Spinner label="Loading orders…" />;
  if (orders.length === 0) {
    return (
      <div className="empty">
        <h2>No orders yet</h2>
        <Link to="/" className="btn btn-primary">Start shopping</Link>
      </div>
    );
  }

  return (
    <section className="card">
      <h2>My orders</h2>
      <table className="table">
        <thead>
          <tr><th>Order</th><th>Placed</th><th>Items</th><th className="num">Total</th><th>Status</th><th /></tr>
        </thead>
        <tbody>
          {orders.map((o) => (
            <tr key={o.id}>
              <td><Link to={`/orders/${o.id}`}>{o.orderNumber}</Link></td>
              <td className="muted">{new Date(o.createdAt).toLocaleString()}</td>
              <td>{o.lines.reduce((n, l) => n + l.quantity, 0)}</td>
              <td className="num">{money(o.totalAmount)}</td>
              <td><StatusPill status={o.status} /></td>
              <td>{o.status === 'PENDING_PAYMENT' && <Link to={`/pay/${o.id}`}>Pay</Link>}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
