import { useState, useEffect } from 'react';

const BALANCE_CHIPS = [10, 100, 1000, 5000];
const MULT_CHIPS = [1, 5, 10, 20, 50, 100];

function getThemeForSelection(selection) {
  if (!selection) {
    return {
      headerBg: 'bg-orange-500',
      accentBg: 'bg-orange-500',
      accentHover: 'hover:bg-orange-600',
      label: '',
    };
  }
  const { selectionType, selectedNumber } = selection;
  if (selectionType === 'GREEN' || (selectionType === 'NUMBER' && [1, 3, 7, 9].includes(selectedNumber))) {
    return {
      headerBg: 'bg-emerald-500',
      accentBg: 'bg-emerald-500',
      accentHover: 'hover:bg-emerald-600',
      label: selectionType === 'NUMBER' ? `${selectedNumber}` : 'Green',
    };
  }
  if (selectionType === 'RED' || (selectionType === 'NUMBER' && [2, 4, 6, 8].includes(selectedNumber))) {
    return {
      headerBg: 'bg-rose-500',
      accentBg: 'bg-rose-500',
      accentHover: 'hover:bg-rose-600',
      label: selectionType === 'NUMBER' ? `${selectedNumber}` : 'Red',
    };
  }
  if (selectionType === 'VIOLET' || (selectionType === 'NUMBER' && [0, 5].includes(selectedNumber))) {
    return {
      headerBg: 'bg-purple-600',
      accentBg: 'bg-purple-600',
      accentHover: 'hover:bg-purple-700',
      label: selectionType === 'NUMBER' ? `${selectedNumber}` : 'Violet',
    };
  }
  if (selectionType === 'BIG') {
    return {
      headerBg: 'bg-orange-500',
      accentBg: 'bg-orange-500',
      accentHover: 'hover:bg-orange-600',
      label: 'Big',
    };
  }
  return {
    headerBg: 'bg-sky-500',
    accentBg: 'bg-sky-500',
    accentHover: 'hover:bg-sky-600',
    label: 'Small',
  };
}

export default function BetPopupModal({
  open,
  modeLabel,
  selection,
  submitting,
  onCancel,
  onConfirm,
}) {
  const [unitAmount, setUnitAmount] = useState(10);
  const [quantity, setQuantity] = useState(1);

  useEffect(() => {
    if (open) {
      setUnitAmount(10);
      setQuantity(1);
    }
  }, [open, selection?.selectionType, selection?.selectedNumber]);

  if (!open || !selection) return null;

  const theme = getThemeForSelection(selection);
  const totalAmount = unitAmount * quantity;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-900/55 backdrop-blur-[2px]"
      onClick={onCancel}
    >
      <div
        className="w-full max-w-[430px] rounded-t-3xl sm:rounded-3xl bg-white shadow-2xl overflow-hidden animate-in"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Colored Header with angled bottom accent */}
        <div className={`${theme.headerBg} px-5 pt-4 pb-6 text-center text-white relative`}>
          <h3 className="text-lg font-extrabold tracking-wide">{modeLabel}</h3>
          <div className="mt-2.5 mx-auto max-w-[260px] rounded-lg bg-white text-slate-800 py-1 px-4 text-sm font-bold shadow-sm">
            Select &nbsp; {theme.label}
          </div>
          <div
            className="absolute bottom-0 left-0 right-0 h-3 bg-white"
            style={{ clipPath: 'polygon(0 100%, 50% 0, 100% 100%)' }}
          />
        </div>

        {/* Body */}
        <div className="px-5 pt-4 pb-5 space-y-4 text-sm">
          {/* Balance / Unit Chips */}
          <div className="flex items-center justify-between gap-2">
            <span className="font-semibold text-slate-700">Balance</span>
            <div className="flex items-center gap-1.5">
              {BALANCE_CHIPS.map((amt) => (
                <button
                  key={amt}
                  type="button"
                  onClick={() => setUnitAmount(amt)}
                  className={`px-3 py-1.5 rounded-lg text-xs font-bold transition ${
                    unitAmount === amt
                      ? `${theme.accentBg} text-white shadow-sm`
                      : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                  }`}
                >
                  {amt}
                </button>
              ))}
            </div>
          </div>

          {/* Quantity - / input / + */}
          <div className="flex items-center justify-between gap-2">
            <span className="font-semibold text-slate-700">Quantity</span>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                className={`w-8 h-8 rounded-lg ${theme.accentBg} text-white font-bold text-base flex items-center justify-center`}
                aria-label="Decrease quantity"
              >
                -
              </button>
              <input
                type="number"
                min={1}
                max={1000}
                value={quantity}
                onChange={(e) => setQuantity(Math.max(1, Number(e.target.value) || 1))}
                className="w-20 text-center rounded-lg border border-slate-200 bg-slate-50 py-1.5 text-sm font-bold text-slate-900 focus:outline-none focus:border-orange-500"
              />
              <button
                type="button"
                onClick={() => setQuantity((q) => Math.min(1000, q + 1))}
                className={`w-8 h-8 rounded-lg ${theme.accentBg} text-white font-bold text-base flex items-center justify-center`}
                aria-label="Increase quantity"
              >
                +
              </button>
            </div>
          </div>

          {/* Multiplier Chips */}
          <div className="flex flex-wrap justify-end gap-1.5">
            {MULT_CHIPS.map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => setQuantity(m)}
                className={`px-2.5 py-1.5 rounded-lg text-xs font-bold transition ${
                  quantity === m
                    ? `${theme.accentBg} text-white shadow-sm`
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                X{m}
              </button>
            ))}
          </div>
        </div>

        {/* Bottom Action Bar */}
        <div className="grid grid-cols-3 border-t border-slate-100">
          <button
            type="button"
            onClick={onCancel}
            className="col-span-1 py-3.5 bg-slate-100 hover:bg-slate-200 text-slate-600 font-bold text-sm transition"
          >
            Cancel
          </button>
          <button
            type="button"
            disabled={submitting}
            onClick={() => onConfirm(totalAmount)}
            className={`col-span-2 py-3.5 ${theme.accentBg} ${theme.accentHover} text-white font-bold text-sm transition disabled:opacity-50`}
          >
            {submitting ? 'Placing...' : `Total Amount ${totalAmount.toLocaleString()}.00`}
          </button>
        </div>
      </div>
    </div>
  );
}
