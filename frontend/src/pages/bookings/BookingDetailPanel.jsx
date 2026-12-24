import { Fragment } from 'react';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { formatDate, formatDateTime, quantity, timeRange } from '../../utils/format.js';

const QUEUE_HELP = {
  WAITING: 'Please wait near the counter. Your number will be called.',
  CALLED: 'Your number has been called. Please go to the inspection counter now.',
  IN_SERVICE: 'Your produce is being inspected.',
  COMPLETED: 'Inspection is finished.',
  NO_SHOW: 'You were marked as not present when called.',
};

/** Read-only view of one booking: summary, queue token, inspection result and status history. */
export default function BookingDetailPanel({ detail, showFarmer = false }) {
  const { booking, history } = detail;
  const unit = booking.crop.unit;
  return (
    <>
      <section className="panel" aria-labelledby="booking-summary">
        <h2 id="booking-summary">
          Booking <span className="reference">{booking.reference}</span> <StatusBadge status={booking.status} />
        </h2>
        <dl className="details">
          <dt>Centre</dt>
          <dd>
            {booking.centre.name} ({booking.centre.code})
          </dd>
          <dt>Crop</dt>
          <dd>{booking.crop.name}</dd>
          <dt>Slot</dt>
          <dd>
            {formatDate(booking.slotDate)}, {timeRange(booking.startTime, booking.endTime)}
          </dd>
          <dt>Declared quantity</dt>
          <dd>{quantity(booking.declaredQuantity, unit)}</dd>
          {showFarmer && booking.farmer && (
            <>
              <dt>Farmer</dt>
              <dd>
                {booking.farmer.name}
                {booking.farmer.farmerCode ? <span className="muted reference"> {booking.farmer.farmerCode}</span> : null}, {booking.farmer.mobile}
                {booking.farmer.village ? `, ${booking.farmer.village}` : ''} ({booking.farmer.district})
              </dd>
            </>
          )}
        </dl>
      </section>

      {booking.queue && (
        <section className="panel" aria-labelledby="queue-token">
          <h2 id="queue-token">Queue token</h2>
          <p className="token" aria-label={`Token number ${booking.queue.number}`}>
            {booking.queue.number}
          </p>
          <p>
            <StatusBadge status={booking.queue.status} /> {QUEUE_HELP[booking.queue.status]}
          </p>
          {booking.queue.noShowReason && <p>Reason: {booking.queue.noShowReason}</p>}
        </section>
      )}

      {booking.inspection && <InspectionResult inspection={booking.inspection} crop={booking.crop} />}

      <section className="panel" aria-labelledby="booking-history">
        <h2 id="booking-history">History</h2>
        <ol className="timeline">
          {history.map((h, i) => (
            <li key={i}>
              <StatusBadge status={h.toStatus} /> <span>{formatDateTime(h.changedAt)}</span>
              <span className="field__hint"> by {h.actorName}</span>
              {h.reason && <span className="timeline__reason">“{h.reason}”</span>}
            </li>
          ))}
        </ol>
      </section>
    </>
  );
}

export function InspectionResult({ inspection, crop }) {
  const labels = Object.fromEntries((crop.qualityParameters ?? []).map((p) => [p.name, p]));
  return (
    <section className="panel" aria-labelledby="inspection-result">
      <h2 id="inspection-result">
        Inspection result <StatusBadge status={inspection.decision} />
      </h2>
      <dl className="details">
        <dt>Actual quantity</dt>
        <dd>{quantity(inspection.actualQuantity, crop.unit)}</dd>
        <dt>Accepted quantity</dt>
        <dd>{quantity(inspection.acceptedQuantity, crop.unit)}</dd>
        {Object.entries(inspection.observations ?? {}).map(([key, value]) => (
          <Fragment key={key}>
            <dt>{labels[key]?.label ?? humanise(key)}</dt>
            <dd>
              {value}
              {labels[key]?.unit ? ` ${labels[key].unit}` : ''}
            </dd>
          </Fragment>
        ))}
        {inspection.grade && (
          <>
            <dt>Grade</dt>
            <dd>{inspection.grade}</dd>
          </>
        )}
        {inspection.remarks && (
          <>
            <dt>Remarks</dt>
            <dd>{inspection.remarks}</dd>
          </>
        )}
        <dt>Inspected</dt>
        <dd>{formatDateTime(inspection.inspectedAt)}</dd>
      </dl>
    </section>
  );
}
