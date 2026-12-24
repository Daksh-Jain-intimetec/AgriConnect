import Icon from './Icon.jsx';

const LONG_DATE = new Intl.DateTimeFormat('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

/** "Welcome back, Name" with today's date and an optional id line, as on every dashboard. */
export function Greeting({ name, children }) {
  const first = String(name ?? '').trim().split(/\s+/)[0] || 'there';
  return (
    <header className="greeting">
      <h1>Welcome back, {first}</h1>
      <p className="muted">
        {LONG_DATE.format(new Date())}
        {children ? <> · {children}</> : null}
      </p>
    </header>
  );
}

/** One soft number tile with an icon. tone picks the pastel colour of the icon. */
export function StatCard({ icon, label, value, note, tone = 'green' }) {
  return (
    <section className="stat" aria-label={label}>
      <span className={`stat__icon stat__icon--${tone}`} aria-hidden="true">
        <Icon name={icon} size={22} />
      </span>
      <div>
        <p className="stat__label">{label}</p>
        <p className="stat__value">{value ?? '—'}</p>
        {note && <p className="stat__note">{note}</p>}
      </div>
    </section>
  );
}

export function StatGrid({ children }) {
  return <div className="stats">{children}</div>;
}

/** A titled white card for dashboard content. */
export function DashCard({ title, icon, children, className = '' }) {
  return (
    <section className={`card dash-card ${className}`.trim()} aria-label={title}>
      <h2 className="dash-card__title">
        {icon && <Icon name={icon} size={18} />}
        {title}
      </h2>
      {children}
    </section>
  );
}
