import { createContext, useContext, useEffect, useMemo, useState } from 'react';

const CartContext = createContext(null);
const STORAGE_KEY = 'shoplite-cart';

function loadCart() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY)) ?? [];
  } catch {
    return [];
  }
}

/** Cart lines are { skuCode, name, price, imageUrl, quantity }. Kept in localStorage so a refresh doesn't empty it. */
export function CartProvider({ children }) {
  const [lines, setLines] = useState(loadCart);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(lines));
    } catch {
      // storage unavailable (private mode etc.): cart just won't survive a refresh
    }
  }, [lines]);

  const value = useMemo(() => {
    const add = (product, qty = 1) =>
      setLines((prev) => {
        const existing = prev.find((l) => l.skuCode === product.skuCode);
        if (existing) {
          return prev.map((l) => (l.skuCode === product.skuCode ? { ...l, quantity: l.quantity + qty } : l));
        }
        return [...prev, {
          skuCode: product.skuCode,
          name: product.name,
          price: product.price,
          imageUrl: product.imageUrl,
          quantity: qty,
        }];
      });

    const setQuantity = (skuCode, quantity) =>
      setLines((prev) =>
        quantity <= 0
          ? prev.filter((l) => l.skuCode !== skuCode)
          : prev.map((l) => (l.skuCode === skuCode ? { ...l, quantity } : l)),
      );

    const remove = (skuCode) => setLines((prev) => prev.filter((l) => l.skuCode !== skuCode));
    const clear = () => setLines([]);

    const count = lines.reduce((n, l) => n + l.quantity, 0);
    const total = lines.reduce((sum, l) => sum + Number(l.price) * l.quantity, 0);
    const quantityOf = (skuCode) => lines.find((l) => l.skuCode === skuCode)?.quantity ?? 0;

    return { lines, add, setQuantity, remove, clear, count, total, quantityOf };
  }, [lines]);

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export const useCart = () => useContext(CartContext);
