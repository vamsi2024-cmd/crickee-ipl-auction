import React from 'react';
import { X, Globe, Award, Flame, Activity } from 'lucide-react';
import FranchiseBadge from './FranchiseBadge';
import { formatINR, getInitials, getRoleBadgeClasses } from '../utils/formatters';

export default function PlayerCardModal({ player, onClose }) {
  if (!player) return null;

  return (
    <div
      className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4"
      onClick={onClose}
    >
      <div
        className="w-full max-w-xl rounded-2xl stadium-card p-6 shadow-2xl relative"
        onClick={(e) => e.stopPropagation()}
      >
        <button
          onClick={onClose}
          className="absolute top-4 right-4 p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800"
        >
          <X className="w-5 h-5" />
        </button>

        <div className="flex items-start gap-4">
          <div className="w-20 h-20 rounded-2xl bg-gradient-to-br from-amber-500/25 via-slate-800 to-sky-500/20 border border-amber-400/30 flex items-center justify-center font-display text-2xl font-bold text-amber-300 shrink-0">
            {getInitials(player.name)}
          </div>
          <div className="flex-1 min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <span className={`px-2.5 py-0.5 text-xs font-semibold rounded-full border ${getRoleBadgeClasses(player.role)}`}>
                {player.roleLabel}
              </span>
              <span className="px-2.5 py-0.5 text-xs font-medium rounded-full bg-slate-800 text-slate-300 border border-slate-700">
                {player.setLabel}
              </span>
              {player.overseas && (
                <span className="inline-flex items-center gap-1 px-2 py-0.5 text-xs font-medium rounded-full bg-indigo-500/20 text-indigo-300 border border-indigo-500/30">
                  <Globe className="w-3 h-3" /> Overseas
                </span>
              )}
            </div>
            <h2 className="mt-2 font-display text-2xl font-bold text-white">{player.name}</h2>
            <p className="text-sm text-slate-400">
              {player.nationality} • Age {player.age} • {player.battingStyle}
              {player.bowlingStyle && player.bowlingStyle !== 'N/A' ? ` • ${player.bowlingStyle}` : ''}
            </p>
          </div>
        </div>

        {player.bio && (
          <p className="mt-4 text-sm text-slate-300 leading-relaxed bg-slate-950/60 p-3.5 rounded-xl border border-slate-800/80">
            {player.bio}
          </p>
        )}

        <div className="mt-5 grid grid-cols-3 gap-3">
          <div className="rounded-xl bg-slate-950/70 border border-slate-800 p-3 text-center">
            <div className="text-[11px] uppercase tracking-wider text-slate-400">Base Price</div>
            <div className="mt-1 font-display text-lg font-bold text-amber-400 tabular-nums">
              {formatINR(player.basePriceLakhs)}
            </div>
          </div>
          <div className="rounded-xl bg-slate-950/70 border border-slate-800 p-3 text-center">
            <div className="text-[11px] uppercase tracking-wider text-slate-400">Rating</div>
            <div className="mt-1 font-display text-lg font-bold text-emerald-400 flex items-center justify-center gap-1">
              <Flame className="w-4 h-4" /> {player.overallRating}/99
            </div>
          </div>
          <div className="rounded-xl bg-slate-950/70 border border-slate-800 p-3 text-center">
            <div className="text-[11px] uppercase tracking-wider text-slate-400">Prev. Franchise</div>
            <div className="mt-1 flex justify-center">
              {player.previousFranchise ? (
                <FranchiseBadge code={player.previousFranchise} size="sm" />
              ) : (
                <span className="text-sm text-slate-500">Fresh Entry</span>
              )}
            </div>
          </div>
        </div>

        <div className="mt-5">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 flex items-center gap-1.5 mb-3">
            <Activity className="w-3.5 h-3.5 text-amber-400" /> IPL / T20 Career Record
          </h3>
          <div className="grid grid-cols-3 sm:grid-cols-6 gap-2.5 text-center">
            {[
              { label: 'Matches', value: player.matchesPlayed },
              { label: 'Runs', value: player.totalRuns.toLocaleString() },
              { label: 'Bat Avg', value: player.battingAverage?.toFixed(1) },
              { label: 'Strike Rate', value: player.strikeRate?.toFixed(1) },
              { label: 'Wickets', value: player.totalWickets },
              { label: 'Economy', value: player.economyRate > 0 ? player.economyRate.toFixed(2) : '-' },
            ].map((s) => (
              <div key={s.label} className="rounded-lg bg-slate-900 border border-slate-800 py-2.5 px-2">
                <div className="text-[10px] uppercase text-slate-400">{s.label}</div>
                <div className="mt-0.5 text-sm font-bold text-white tabular-nums">{s.value}</div>
              </div>
            ))}
          </div>
        </div>

        <div className="mt-5 flex items-center justify-between text-xs text-slate-400 pt-3 border-t border-slate-800">
          <span className="flex items-center gap-1.5">
            <Award className="w-4 h-4 text-amber-400" />
            Eligible for RTM if previous franchise joins room
          </span>
          <button
            onClick={onClose}
            className="px-4 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-white font-medium"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}
