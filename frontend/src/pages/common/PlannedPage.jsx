const PHASES = {
  3: 'Master data (crops, centres, rates)',
  4: 'Slots, capacity and booking',
  5: 'Check-in, queue and inspection',
  6: 'Procurement approval and payments',
  7: 'Dashboards, notifications and the Readiness Advisor',
  8: 'Quality, audit review and system health',
};

/** Placeholder for pages in the site map that later delivery phases build. */
export default function PlannedPage({ title, phase }) {
  return (
    <section className="panel">
      <h1>{title}</h1>
      <p className="state state--info">
        <span aria-hidden="true">🛠</span> This page arrives in Phase {phase}: {PHASES[phase]}.
      </p>
    </section>
  );
}
