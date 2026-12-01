import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Gavel, Trophy, Users, LogOut, Volume2, VolumeX, ShieldCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { soundFx } from '../utils/soundEffects';

export default function Navbar() {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [soundOn, setSoundOn] = useState(true);

  const toggleSound = () => {
    const next = !soundOn;
    setSoundOn(next);
    soundFx.setEnabled(next);
    if (next) soundFx.playBid();
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const navLinkClass = (path) =>
    `flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
      location.pathname === path
        ? 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
        : 'text-slate-300 hover:text-white hover:bg-slate-800/70'
    }`;

  return (
    <header className="sticky top-0 z-40 border-b border-slate-800/80 bg-slate-950/90 backdrop-blur-xl">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
        <Link to="/" className="flex items-center gap-2.5 group">
          <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-amber-400 to-orange-600 flex items-center justify-center shadow-lg shadow-amber-500/20 group-hover:scale-105 transition-transform">
            <Gavel className="w-5 h-5 text-slate-950" />
          </div>
          <div>
            <span className="font-display text-lg font-bold tracking-tight text-white">
              CRICK<span className="text-amber-400">EE</span>
            </span>
            <p className="text-[10px] uppercase tracking-widest text-slate-400 -mt-1">
              IPL Fantasy Auction
            </p>
          </div>
        </Link>

        <nav className="hidden md:flex items-center gap-1.5">
          <Link to="/" className={navLinkClass('/')}>
            <Trophy className="w-4 h-4" />
            Auction Lobby
          </Link>
          <Link to="/players" className={navLinkClass('/players')}>
            <Users className="w-4 h-4" />
            Player Pool
          </Link>
        </nav>

        <div className="flex items-center gap-2.5">
          <button
            onClick={toggleSound}
            title={soundOn ? 'Mute Auction Sound Effects' : 'Enable Auction Sound Effects'}
            className={`p-2 rounded-lg border transition-colors ${
              soundOn
                ? 'border-amber-500/30 bg-amber-500/10 text-amber-300 hover:bg-amber-500/20'
                : 'border-slate-700 bg-slate-900 text-slate-500 hover:text-slate-300'
            }`}
          >
            {soundOn ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
          </button>

          <div className="hidden sm:flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-900 border border-slate-800">
            {user?.role === 'ADMIN' && <ShieldCheck className="w-4 h-4 text-amber-400" />}
            <div className="text-right leading-tight">
              <div className="text-xs font-semibold text-white">{user?.displayName}</div>
              <div className="text-[10px] text-amber-400 font-medium">{user?.role}</div>
            </div>
          </div>

          <button
            onClick={handleLogout}
            className="flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-medium text-slate-300 hover:text-rose-300 hover:bg-rose-500/10 border border-transparent hover:border-rose-500/25 transition-colors"
          >
            <LogOut className="w-4 h-4" />
            <span className="hidden sm:inline">Logout</span>
          </button>
        </div>
      </div>
    </header>
  );
}
