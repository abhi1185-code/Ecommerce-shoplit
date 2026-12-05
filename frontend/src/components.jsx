import { useState } from 'react';

const STATUS_LABEL = {
  PENDING_PAYMENT: 'Awaiting payment',
  PAID: 'Paid',
  CANCELLED: 'Cancelled',
};

export function StatusPill({ status }) {
  return <span className={`pill pill-${status?.toLowerCase()}`}>{STATUS_LABEL[status] ?? status}</span>;
}

/** Product photo when there is one; otherwise (or if it fails to load) a coloured tile with initials. */
export function ProductArt({ name, imageUrl, size = 'lg' }) {
  const [broken, setBroken] = useState(false);
  if (imageUrl && !broken) {
    return (
      <div className={`art art-${size} art-photo`}>
        <img src={imageUrl} alt={name} loading="lazy" onError={() => setBroken(true)} />
      </div>
    );
  }
  const initials = name
    .split(/\s+/)
    .map((w) => w[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
  let hash = 0;
  for (const ch of name) hash = (hash * 31 + ch.charCodeAt(0)) % 360;
  return (
    <div className={`art art-${size}`} style={{ '--hue': hash }} aria-hidden="true">
      {initials}
    </div>
  );
}

export function Alert({ kind = 'error', children }) {
  if (!children) return null;
  return <div className={`alert alert-${kind}`} role={kind === 'error' ? 'alert' : 'status'}>{children}</div>;
}

export function Spinner({ label }) {
  return (
    <div className="spinner-row" role="status">
      <span className="spinner" /> {label}
    </div>
  );
}
