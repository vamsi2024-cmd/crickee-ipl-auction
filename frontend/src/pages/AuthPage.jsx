import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Gavel, ShieldCheck, UserCheck, Sparkles, ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function AuthPage() {
  const { login, register } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({
    username: '',
    email: '',
    displayName: '',
    password: '',
    role: 'USER',
  });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      if (mode === 'login') {
        await login(form.username, form.password);
      } else {
        await register({
          username: form.username,
          email: form.email,
          displayName: form.displayName || form.username,
          password: form.password,
          role: form.role,
        });
      }
      navigate('/');
    } catch (err) {
      const data = err.response?.data;
      const detailText = data?.details ? Object.values(data.details).join(', ') : '';
      const msg =
        (typeof data === 'string' && data) ||
        (detailText ? `${data.error}: ${detailText}` : data?.error) ||
        err.message ||
        'Authentication failed. Check credentials.';
      setError(msg);
    } finally {
      setBusy(false);
    }
  };

  const quickLogin = async (username, password) => {
    setError('');
    setBusy(true);
    try {
      await login(username, password);
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.error || 'Could not reach backend server. Make sure Spring Boot is running on :8080.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center p-4">
      <div className="w-full max-w-5xl grid md:grid-cols-2 gap-8 items-center">
        {/* Hero showcase */}
        <div className="space-y-6">
          <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-amber-500/10 border border-amber-500/30 text-amber-300 text-xs font-semibold">
            <Sparkles className="w-3.5 h-3.5" />
            Real-Time STOMP WebSocket • IPL Auction Engine
          </div>

          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-2xl bg-gradient-to-br from-amber-400 to-orange-600 flex items-center justify-center shadow-xl shadow-amber-500/25">
              <Gavel className="w-6 h-6 text-slate-950" />
            </div>
            <h1 className="font-display text-4xl sm:text-5xl font-extrabold tracking-tight text-white">
              CRICK<span className="text-amber-400">EE</span>
            </h1>
          </div>

          <p className="text-slate-300 text-base leading-relaxed">
            Step into the IPL Mega Auction war room. Outbid rival franchises and smart AI bots in real time,
            deploy <span className="text-purple-300 font-semibold">Right to Match (RTM)</span> cards, manage your
            ₹100 Cr purse &amp; overseas cap, pick your <span className="text-amber-300 font-semibold">Captain (2x)</span> &amp;{' '}
            <span className="text-sky-300 font-semibold">Vice-Captain (1.5x)</span>, and climb the live fantasy leaderboard.
          </p>

          <div className="grid grid-cols-2 gap-3 text-xs">
            {[
              ['STOMP Live Bidding', 'Sub-second bid broadcasts & live countdown timers'],
              ['Transactional Locks', 'Pessimistic DB locking prevents concurrent bid races'],
              ['Authentic IPL Rules', 'Marquee sets, bid slabs, RTM cards & accelerated round'],
              ['OOP Fantasy Engine', 'Automated live match scores & C/VC point multipliers'],
            ].map(([title, desc]) => (
              <div key={title} className="p-3.5 rounded-xl bg-slate-900/70 border border-slate-800/80">
                <div className="font-semibold text-white">{title}</div>
                <div className="text-slate-400 mt-1">{desc}</div>
              </div>
            ))}
          </div>
        </div>

        {/* Auth Card */}
        <div className="stadium-card rounded-2xl p-6 sm:p-8 shadow-2xl">
          <div className="flex rounded-xl bg-slate-950 p-1 border border-slate-800 mb-6">
            <button
              type="button"
              onClick={() => {
                setMode('login');
                setError('');
              }}
              className={`flex-1 py-2 text-sm font-semibold rounded-lg transition-all ${
                mode === 'login' ? 'bg-amber-500 text-slate-950' : 'text-slate-400 hover:text-white'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => {
                setMode('register');
                setError('');
              }}
              className={`flex-1 py-2 text-sm font-semibold rounded-lg transition-all ${
                mode === 'register' ? 'bg-amber-500 text-slate-950' : 'text-slate-400 hover:text-white'
              }`}
            >
              Create Account
            </button>
          </div>

          {error && (
            <div className="mb-4 p-3 rounded-xl bg-rose-500/15 border border-rose-500/40 text-rose-200 text-xs">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1.5">Username</label>
              <input
                type="text"
                required
                value={form.username}
                onChange={(e) => setForm({ ...form, username: e.target.value })}
                placeholder="e.g. virat_owner"
                className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 focus:border-amber-500 focus:outline-none text-sm text-white"
              />
            </div>

            {mode === 'register' && (
              <>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1.5">Display Name</label>
                  <input
                    type="text"
                    required
                    value={form.displayName}
                    onChange={(e) => setForm({ ...form, displayName: e.target.value })}
                    placeholder="e.g. RCB War Room"
                    className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 focus:border-amber-500 focus:outline-none text-sm text-white"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1.5">Email</label>
                  <input
                    type="email"
                    required
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                    placeholder="you@example.com"
                    className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 focus:border-amber-500 focus:outline-none text-sm text-white"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1.5">Account Role</label>
                  <select
                    value={form.role}
                    onChange={(e) => setForm({ ...form, role: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 focus:border-amber-500 focus:outline-none text-sm text-white"
                  >
                    <option value="USER">USER — Franchise Owner</option>
                    <option value="ADMIN">ADMIN — Auctioneer &amp; Scorecard Admin</option>
                  </select>
                </div>
              </>
            )}

            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1.5">Password</label>
              <input
                type="password"
                required
                minLength={6}
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                placeholder="••••••••"
                className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 focus:border-amber-500 focus:outline-none text-sm text-white"
              />
            </div>

            <button
              type="submit"
              disabled={busy}
              className="w-full py-3 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 hover:from-amber-300 hover:to-orange-400 text-slate-950 font-bold text-sm flex items-center justify-center gap-2 shadow-lg shadow-amber-500/20 disabled:opacity-60 transition-all"
            >
              {busy ? 'Authenticating...' : mode === 'login' ? 'Enter Auction Arena' : 'Create Franchise Account'}
              <ArrowRight className="w-4 h-4" />
            </button>
          </form>

          <div className="mt-6 pt-5 border-t border-slate-800">
            <div className="text-[11px] uppercase tracking-wider text-slate-400 font-semibold mb-3">
              Instant Demo Accounts
            </div>
            <div className="grid grid-cols-2 gap-2.5">
              <button
                type="button"
                disabled={busy}
                onClick={() => quickLogin('admin', 'admin123')}
                className="flex items-center justify-center gap-2 py-2.5 px-3 rounded-xl bg-slate-900 hover:bg-slate-800 border border-amber-500/30 text-xs font-semibold text-amber-300 transition-colors"
              >
                <ShieldCheck className="w-4 h-4" />
                Demo Admin
              </button>
              <button
                type="button"
                disabled={busy}
                onClick={() => quickLogin('owner', 'owner123')}
                className="flex items-center justify-center gap-2 py-2.5 px-3 rounded-xl bg-slate-900 hover:bg-slate-800 border border-sky-500/30 text-xs font-semibold text-sky-300 transition-colors"
              >
                <UserCheck className="w-4 h-4" />
                Demo Owner
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
