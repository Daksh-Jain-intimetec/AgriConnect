import Icon from './Icon.jsx';

export default function Brand({ large = false }) {
  return (
    <span className={`brand${large ? ' brand--large' : ''}`}>
      <span className="brand__mark" aria-hidden="true">
        <Icon name="sprout" size={large ? 24 : 20} />
      </span>
      <span className="brand__name">AgriConnect</span>
    </span>
  );
}
