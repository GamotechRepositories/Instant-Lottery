export function getBallColorClass(num) {
  if (num === 0) return 'ball-zero';
  if (num === 5) return 'ball-five';
  if ([1, 3, 7, 9].includes(num)) return 'ball-green';
  return 'ball-red';
}

export default function NumberBall({
  number,
  selected = false,
  disabled = false,
  size = 'md',
  spinning = false,
  onClick,
}) {
  const sizeClass =
    size === 'lg'
      ? 'w-16 h-16 text-2xl'
      : size === 'sm'
      ? 'w-7 h-7 text-xs'
      : 'w-11 h-11 text-base';

  const colorClass = getBallColorClass(Number(number));

  const ringClass = selected
    ? 'ring-2 ring-sky-300 ring-offset-2 ring-offset-navy-800 scale-110 shadow-glow'
    : 'hover:scale-105';

  if (onClick) {
    return (
      <button
        type="button"
        disabled={disabled}
        onClick={onClick}
        aria-pressed={selected}
        aria-label={`Number ${number}`}
        className={`lottery-ball ${colorClass} ${sizeClass} ${ringClass} ${
          spinning ? 'ball-spinning' : ''
        } disabled:opacity-45 disabled:cursor-not-allowed`}
      >
        <span className="lottery-ball-label">{number}</span>
      </button>
    );
  }

  return (
    <span
      className={`lottery-ball ${colorClass} ${sizeClass} ${spinning ? 'ball-spinning' : ''}`}
    >
      <span className="lottery-ball-label">{number}</span>
    </span>
  );
}
