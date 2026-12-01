import { Link } from 'react-router-dom';

export default function NotFoundPage() {
  return (
    <div className="min-h-screen flex items-center justify-center p-4 bg-[#f5f6fa]">
      <div className="w-full max-w-[430px] rounded-2xl bg-white border border-orange-100 p-8 text-center shadow-lg">
        <div className="text-5xl font-black text-orange-500 mb-2">404</div>
        <h1 className="text-xl font-bold text-slate-800 mb-2">Page Not Found</h1>
        <p className="text-sm text-slate-500 mb-6">
          The page you are looking for does not exist or has been moved.
        </p>
        <Link
          to="/"
          className="inline-block px-6 py-2.5 rounded-full bg-gradient-to-r from-orange-600 to-amber-500 hover:from-orange-500 hover:to-amber-400 text-sm font-semibold text-white transition shadow"
        >
          Back to Instant Lottery
        </Link>
      </div>
    </div>
  );
}
