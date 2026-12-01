export default function CountdownTimer({ seconds = 0, locked = false }) {
  const safe = Math.max(0, Number(seconds) || 0);
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  const m1 = Math.floor(mins / 10);
  const m2 = mins % 10;
  const s1 = Math.floor(secs / 10);
  const s2 = secs % 10;

  const urgent = safe <= 5;
  const digitStyle = urgent
    ? 'text-amber-600 border-amber-400'
    : locked
    ? 'text-rose-600 border-rose-400'
    : 'text-slate-900';

  return (
    <div className="flex items-center gap-1.5" aria-label={`Countdown ${m1}${m2}:${s1}${s2}`}>
      <span className={`timer-digit-box w-8 h-10 rounded-lg flex items-center justify-center font-mono text-xl font-bold ${digitStyle}`}>
        {m1}
      </span>
      <span className={`timer-digit-box w-8 h-10 rounded-lg flex items-center justify-center font-mono text-xl font-bold ${digitStyle}`}>
        {m2}
      </span>
      <span className="text-white font-bold text-xl px-0.5">:</span>
      <span className={`timer-digit-box w-8 h-10 rounded-lg flex items-center justify-center font-mono text-xl font-bold ${digitStyle}`}>
        {s1}
      </span>
      <span className={`timer-digit-box w-8 h-10 rounded-lg flex items-center justify-center font-mono text-xl font-bold ${digitStyle}`}>
        {s2}
      </span>
    </div>
  );
}
