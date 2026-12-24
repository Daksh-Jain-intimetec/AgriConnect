import Icon from '../../components/Icon.jsx';
import { dateRange, quantity } from '../../utils/format.js';

/** Current crop requirements at centres near the farmer, as soft cards. */
export default function RequirementCards({ items, limit }) {
  const shown = limit ? items.slice(0, limit) : items;
  return (
    <ul className="requirement-list">
      {shown.map((r) => (
        <li key={r.id} className="requirement">
          <span className="requirement__icon" aria-hidden="true">
            <Icon name="megaphone" />
          </span>
          <div>
            <p className="requirement__title">
              <strong>{r.cropName}</strong> wanted at {r.centreName}
            </p>
            <p className="muted">
              {r.quantity ? `${quantity(r.quantity, r.unit)} · ` : ''}
              {dateRange(r.neededFrom, r.neededTo)} · {r.place}
            </p>
            {r.note && <p className="requirement__note">{r.note}</p>}
          </div>
        </li>
      ))}
    </ul>
  );
}
