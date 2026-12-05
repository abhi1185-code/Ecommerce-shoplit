import { useEffect, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { api, money } from '../api.js';
import { Alert, Spinner, StatusPill } from '../components.jsx';

export default function OrderDetail() {
  const { orderId } = useParams();
  const [params] = useSearchParams();
  const justPaid = params.get('paid') === '1';
  const [order, setOrder] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let stopped = false;
    let tries = 0;
    // Right after paying, the order flips to PAID only once order-service consumes PAYMENT_COMPLETED
    // from Kafka, so keep refreshing for a little while.
    const load = async () => {
      try {
        const o = await api.order(orderId);
        if (stopped) return;
        setOrder(o);
        if (justPaid && o.status === 'PENDING_PAYMENT' && tries++ < 20) setTimeout(load, 700);
      } catch (e) {
        if (!stopped) setError(e.message);
      }
    };
    load();
    return () => {
      stopped = true;
    };
  }, [orderId, justPaid]);

  if (error) return <Alert>{error}</Alert>;
  if (!order) return <Spinner label="Loading order…" />;

  const confirming = justPaid && order.status === 'PENDING_PAYMENT';

  return (
    <div className="narrow">
      {order.status === 'PAID' && justPaid && (
        <div className="success-banner">
          <div className="check">✓</div>
          <div>
            <h2>Payment successful</h2>
            <p>Thanks, {order.customerName}! A confirmation would be sent to {order.customerEmail}.</p>
          </div>
        </div>
      )}
      {confirming && <Spinner label="Payment approved — confirming your order…" />}

      <section className="card">
        <div className="order-head">
          <div>
            <h2>Order {order.orderNumber}</h2>
            <p className="muted small">Placed {new Date(order.createdAt).toLocaleString()}</p>
          </div>
          <StatusPill status={order.status} />
        </div>

        <ul className="summary-lines">
          {order.lines.map((l) => (
            <li key={l.skuCode}>
              <span>{l.productName} × {l.quantity} <span className="muted">@ {money(l.unitPrice)}</span></span>
              <span>{money(l.lineTotal)}</span>
            </li>
          ))}
          <li className="summary-total">
            <span>Total</span>
            <span>{money(order.totalAmount)}</span>
          </li>
        </ul>

        <dl className="meta">
          <dt>Ship to</dt>
          <dd>{order.customerName}, {order.shippingAddress}</dd>
          {order.paymentReference && (
            <>
              <dt>Payment ref</dt>
              <dd><code>{order.paymentReference}</code></dd>
            </>
          )}
        </dl>

        <div className="actions">
          {order.status === 'PENDING_PAYMENT' && !confirming && (
            <Link className="btn btn-primary" to={`/pay/${order.id}`}>Pay now</Link>
          )}
          <Link className="btn btn-ghost" to="/">Continue shopping</Link>
        </div>
      </section>
    </div>
  );
}
