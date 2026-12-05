import { Link, NavLink, Route, Routes } from 'react-router-dom';
import { useCart } from './cart.jsx';
import Shop from './pages/Shop.jsx';
import Cart from './pages/Cart.jsx';
import Payment from './pages/Payment.jsx';
import OrderDetail from './pages/OrderDetail.jsx';
import Orders from './pages/Orders.jsx';

export default function App() {
  const { count } = useCart();

  return (
    <>
      <header className="topbar">
        <div className="container topbar-inner">
          <Link to="/" className="brand">
            <span className="brand-mark">S</span> ShopLite
          </Link>
          <nav className="nav">
            <NavLink to="/" end>Shop</NavLink>
            <NavLink to="/orders">My orders</NavLink>
            <NavLink to="/cart" className="cart-link">
              Cart {count > 0 && <span className="badge">{count}</span>}
            </NavLink>
          </nav>
        </div>
      </header>

      <main className="container main">
        <Routes>
          <Route path="/" element={<Shop />} />
          <Route path="/cart" element={<Cart />} />
          <Route path="/pay/:orderId" element={<Payment />} />
          <Route path="/orders" element={<Orders />} />
          <Route path="/orders/:orderId" element={<OrderDetail />} />
          <Route path="*" element={<p>Page not found. <Link to="/">Back to the shop</Link></p>} />
        </Routes>
      </main>

      <footer className="footer container">
        Demo store · Spring Boot microservices · Kafka · React. No real payments are taken.
      </footer>
    </>
  );
}
