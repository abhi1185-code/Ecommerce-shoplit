import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, money } from '../api.js';
import { Alert, Spinner } from '../components.jsx';

const TEST_CARDS = [
  { number: '4242 4242 4242 4242', label: 'Succeeds' },
  { number: '4000 0000 0000 0002', label: 'Declined' },
  { number: '4000 0000 0000 9995', label: 'Insufficient funds' },
];

const nextYear = new Date().getFullYear() + 1;

/**
 * The mock "DemoPay" hosted checkout. The payment record is created asynchronously by payment-service
 * when it consumes ORDER_PLACED from Kafka, so we poll until it exists.
 */
export default function Payment() {
  const { orderId } = useParams();
  const navigate = useNavigate();
  const [order, setOrder] = useState(null);
  const [payment, setPayment] = useState(null);
  const [error, setError] = useState('');
  const [declined, setDeclined] = useState('');
  const [paying, setPaying] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [card, setCard] = useState({
    cardholderName: '',
    cardNumber: '',
    expiry: `12/${String(nextYear).slice(-2)}`,
    cvv: '',
  });

  useEffect(() => {
    api.order(orderId).then(setOrder).catch((e) => setError(e.message));
  }, [orderId]);

  useEffect(() => {
    let cancelled = false;
    let tries = 0;
    const poll = async () => {
      try {
        const p = await api.paymentForOrder(orderId);
        if (!cancelled) setPayment(p);
      } catch (e) {
        if (cancelled) return;
        if (e.status === 404 && tries++ < 30) {
          setTimeout(poll, 700); // event still in flight
        } else {
          setError(e.status === 404 ? 'Payment was not set up for this order. Is Kafka running?' : e.message);
        }
      }
    };
    poll();
    return () => {
      cancelled = true;
    };
  }, [orderId]);

  useEffect(() => {
    if (order && !card.cardholderName) setCard((c) => ({ ...c, cardholderName: order.customerName }));
  }, [order]); // eslint-disable-line react-hooks/exhaustive-deps

  const update = (field) => (e) => {
    let v = e.target.value;
    if (field === 'cardNumber') v = v.replace(/[^\d]/g, '').slice(0, 19).replace(/(.{4})/g, '$1 ').trim();
    if (field === 'cvv') v = v.replace(/[^\d]/g, '').slice(0, 4);
    if (field === 'expiry') {
      v = v.replace(/[^\d]/g, '').slice(0, 4);
      if (v.length > 2) v = `${v.slice(0, 2)}/${v.slice(2)}`;
    }
    setCard({ ...card, [field]: v });
  };

  const pay = async (e) => {
    e.preventDefault();
    setDeclined('');
    setError('');
    const [mm, yy] = card.expiry.split('/');
    setPaying(true);
    try {
      await api.pay(payment.id, {
        cardholderName: card.cardholderName,
        cardNumber: card.cardNumber,
        expiryMonth: Number(mm),
        expiryYear: 2000 + Number(yy),
        cvv: card.cvv,
      });
      navigate(`/orders/${orderId}?paid=1`);
    } catch (err) {
      if (err.status === 402) {
        setDeclined(err.message); // declined: same payment stays open, let them try again
        api.paymentForOrder(orderId).then(setPayment).catch(() => {});
      } else {
        setError(err.message);
      }
      setPaying(false);
    }
  };

  const cancel = async () => {
    setCancelling(true);
    try {
      await api.cancelOrder(orderId);
      navigate(`/orders/${orderId}`);
    } catch (err) {
      setError(err.message);
      setCancelling(false);
    }
  };

  if (error && !payment) return <Alert>{error}</Alert>;
  if (!order || !payment) return <Spinner label="Connecting to the payment gateway…" />;

  if (payment.status !== 'PENDING') {
    return (
      <div className="empty">
        <h2>{payment.status === 'SUCCEEDED' ? 'This order is already paid' : 'This order can no longer be paid'}</h2>
        <Link className="btn btn-primary" to={`/orders/${orderId}`}>View order</Link>
      </div>
    );
  }

  return (
    <div className="pay-layout">
      <section className="card summary">
        <p className="muted small">Order {order.orderNumber}</p>
        <h2>{money(payment.amount)}</h2>
        <ul className="summary-lines">
          {order.lines.map((l) => (
            <li key={l.skuCode}>
              <span>{l.productName} × {l.quantity}</span>
              <span>{money(l.lineTotal)}</span>
            </li>
          ))}
        </ul>
        <p className="muted small">Shipping to {order.customerName}, {order.shippingAddress}</p>
        <button className="btn btn-link" onClick={cancel} disabled={cancelling || paying}>
          {cancelling ? 'Cancelling…' : 'Cancel order'}
        </button>
      </section>

      <form className="card gateway" onSubmit={pay}>
        <div className="gateway-head">
          <span className="gateway-logo">DemoPay</span>
          <span className="test-badge">TEST MODE</span>
        </div>

        <label>
          Name on card
          <input required value={card.cardholderName} onChange={update('cardholderName')} autoComplete="cc-name" />
        </label>
        <label>
          Card number
          <input required inputMode="numeric" placeholder="1234 1234 1234 1234" value={card.cardNumber}
                 onChange={update('cardNumber')} autoComplete="cc-number" />
        </label>
        <div className="row">
          <label>
            Expiry (MM/YY)
            <input required placeholder="MM/YY" pattern="(0[1-9]|1[0-2])/\d{2}" value={card.expiry}
                   onChange={update('expiry')} autoComplete="cc-exp" />
          </label>
          <label>
            CVV
            <input required inputMode="numeric" placeholder="123" pattern="\d{3,4}" value={card.cvv}
                   onChange={update('cvv')} autoComplete="cc-csc" />
          </label>
        </div>

        <Alert>{declined}</Alert>
        <Alert>{error}</Alert>

        <button className="btn btn-pay btn-block" disabled={paying}>
          {paying ? <><span className="spinner spinner-light" /> Processing…</> : `Pay ${money(payment.amount)}`}
        </button>

        <div className="test-cards">
          <p className="small"><strong>Test cards</strong> (any future expiry, any CVV) — click to use:</p>
          {TEST_CARDS.map((t) => (
            <button type="button" key={t.number} className="test-card"
                    onClick={() => setCard({ ...card, cardNumber: t.number, cvv: card.cvv || '123' })}>
              <code>{t.number}</code> <span>{t.label}</span>
            </button>
          ))}
        </div>
        {payment.attempts > 0 && (
          <p className="muted small">Attempts so far: {payment.attempts}</p>
        )}
      </form>
    </div>
  );
}
