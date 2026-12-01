import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import apiClient, { extractApiError } from '../api/client';
import { useGameStore } from '../store/gameStore';
import { useToastStore } from '../store/toastStore';
import { ArrowLeft, Coins, RefreshCw, PlusCircle } from 'lucide-react';

export default function WalletPage() {
  const balanceMinor = useGameStore((s) => s.balanceMinor);
  const fetchWalletBalance = useGameStore((s) => s.fetchWalletBalance);
  const addToast = useToastStore((s) => s.addToast);

  const [transactions, setTransactions] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [crediting, setCrediting] = useState(false);

  const loadData = async (targetPage = page) => {
    setLoading(true);
    try {
      await fetchWalletBalance();
      const res = await apiClient.get(`/wallet/transactions?page=${targetPage}&size=15`);
      setTransactions(res.data.content || []);
      setTotalPages(Math.max(1, res.data.totalPages || 1));
    } catch (err) {
      addToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData(page);
  }, [page]);

  const handleDemoCredit = async (amountMinor) => {
    setCrediting(true);
    try {
      await apiClient.post('/wallet/demo-credit', { amountMinor });
      addToast(`Added ${amountMinor.toLocaleString()} demo credits`, 'success');
      await loadData(0);
      setPage(0);
    } catch (err) {
      addToast(extractApiError(err).message, 'error');
    } finally {
      setCrediting(false);
    }
  };

  return (
    <div className="min-h-screen py-4 px-3 flex justify-center bg-[#f5f6fa]">
      <div className="w-full max-w-[430px] space-y-4">
        <header className="flex items-center justify-between bg-gradient-to-r from-orange-600 to-amber-500 text-white rounded-2xl px-4 py-3 shadow-md">
          <Link to="/" className="flex items-center gap-1.5 text-xs text-white/95 hover:text-white font-medium">
            <ArrowLeft className="w-4 h-4" />
            <span>Back to Game</span>
          </Link>
          <span className="font-bold text-sm">Wallet</span>
          <button
            type="button"
            onClick={() => loadData(page)}
            className="p-1.5 rounded-lg bg-white/20 hover:bg-white/30 text-white"
            aria-label="Refresh wallet"
          >
            <RefreshCw className="w-4 h-4" />
          </button>
        </header>

        <section className="rounded-2xl bg-white border border-slate-100 p-4 shadow-sm space-y-4">
          <div className="rounded-2xl bg-gradient-to-br from-sky-400 via-sky-500 to-blue-600 p-5 text-white shadow-md">
            <div className="flex items-center gap-2 text-xs text-sky-50 mb-1">
              <Coins className="w-4 h-4 text-amber-200" />
              <span>Available Virtual Balance:</span>
            </div>
            <div className="text-3xl font-black text-white">
              {Number(balanceMinor).toLocaleString()}{' '}
              <span className="text-sm font-semibold text-sky-100">CREDITS</span>
            </div>
          </div>

          <div>
            <div className="text-xs text-slate-500 mb-2 font-medium">Top-up Demo Credits (Dev/Demo Mode)</div>
            <div className="grid grid-cols-3 gap-2">
              {[1000, 5000, 10000].map((amt) => (
                <button
                  key={amt}
                  type="button"
                  disabled={crediting}
                  onClick={() => handleDemoCredit(amt)}
                  className="flex items-center justify-center gap-1 py-2 rounded-full bg-gradient-to-r from-orange-600 to-amber-500 hover:from-orange-500 hover:to-amber-400 text-xs font-semibold text-white transition shadow-sm disabled:opacity-50"
                >
                  <PlusCircle className="w-3.5 h-3.5" />
                  +{amt.toLocaleString()}
                </button>
              ))}
            </div>
          </div>
        </section>

        <section className="rounded-2xl bg-white border border-slate-100 p-4 shadow-sm">
          <h2 className="text-sm font-bold text-slate-800 mb-3">Transaction Ledger</h2>
          {loading ? (
            <div className="text-center py-8 text-xs text-slate-400">Loading transactions...</div>
          ) : transactions.length === 0 ? (
            <div className="text-center py-8 text-xs text-slate-400">No transactions yet.</div>
          ) : (
            <div className="space-y-2">
              {transactions.map((tx) => {
                const positive = tx.amountMinor >= 0;
                return (
                  <div
                    key={tx.id}
                    className="flex items-center justify-between rounded-xl bg-slate-50 border border-slate-100 px-3 py-2.5 text-xs"
                  >
                    <div>
                      <div className="font-semibold text-slate-800">{tx.type}</div>
                      <div className="text-[11px] text-slate-400">
                        {new Date(tx.createdAt).toLocaleString()}
                      </div>
                    </div>
                    <div className="text-right">
                      <div className={`font-bold ${positive ? 'text-emerald-600' : 'text-amber-600'}`}>
                        {positive ? '+' : ''}
                        {tx.amountMinor.toLocaleString()}
                      </div>
                      <div className="text-[11px] text-slate-400">
                        Bal: {tx.balanceAfterMinor.toLocaleString()}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}

          <div className="flex items-center justify-between mt-4 text-xs text-slate-600">
            <button
              type="button"
              disabled={page <= 0}
              onClick={() => setPage((p) => p - 1)}
              className="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 disabled:opacity-40"
            >
              Prev
            </button>
            <span>
              Page {page + 1} / {totalPages}
            </span>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 disabled:opacity-40"
            >
              Next
            </button>
          </div>
        </section>
      </div>
    </div>
  );
}
