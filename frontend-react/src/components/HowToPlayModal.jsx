import { X, HelpCircle } from 'lucide-react';

export default function HowToPlayModal({ open, onClose }) {
  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md rounded-2xl bg-white border border-orange-200 shadow-2xl overflow-hidden">
        <div className="flex items-center justify-between px-5 py-3.5 bg-gradient-to-r from-orange-600 to-amber-500 text-white">
          <div className="flex items-center gap-2 font-bold text-base">
            <HelpCircle className="w-5 h-5" />
            <span>How to Play</span>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1 rounded-lg text-white/90 hover:text-white hover:bg-white/15"
            aria-label="Close modal"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 space-y-4 text-sm text-slate-700 max-h-[75vh] overflow-y-auto">
          <p className="text-sky-900 bg-sky-50 p-3 rounded-xl border border-sky-200">
            Each round accepts bets until the final 5 seconds. Results are generated securely by the server after betting closes.
          </p>

          <ol className="space-y-2 list-decimal list-inside">
            <li>
              <span className="font-semibold text-emerald-600">Select Green:</span> Numbers 1, 3, 7, 9 pay 1.96x. Number 5 pays 1.47x.
            </li>
            <li>
              <span className="font-semibold text-rose-600">Select Red:</span> Numbers 2, 4, 6, 8 pay 1.96x. Number 0 pays 1.47x.
            </li>
            <li>
              <span className="font-semibold text-purple-600">Select Violet:</span> Number 0 or 5 pays 4.41x.
            </li>
            <li>
              <span className="font-semibold text-sky-600">Select Number:</span> Exact selected number pays 8.82x.
            </li>
            <li>
              <span className="font-semibold text-orange-600">Select Big:</span> Numbers 5 to 9 pay 1.96x.
            </li>
            <li>
              <span className="font-semibold text-cyan-600">Select Small:</span> Numbers 0 to 4 pay 1.96x.
            </li>
          </ol>

          <div className="rounded-xl bg-slate-50 p-3.5 border border-slate-200">
            <h4 className="font-semibold text-slate-900 mb-1.5">Game Limits:</h4>
            <ul className="space-y-1 text-slate-600 text-xs">
              <li>• Minimum bet: 10 credits</li>
              <li>• Maximum bet per selection: 50,000 credits</li>
              <li>• Maximum win per round: 500,000 credits</li>
            </ul>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="w-full py-2.5 rounded-full bg-gradient-to-r from-orange-600 to-amber-500 hover:from-orange-500 hover:to-amber-400 font-semibold text-white transition shadow"
          >
            Got It
          </button>
        </div>
      </div>
    </div>
  );
}
