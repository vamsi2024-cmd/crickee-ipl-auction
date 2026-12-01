import React from 'react';
import { Gavel, Sparkles, XCircle } from 'lucide-react';
import FranchiseBadge from './FranchiseBadge';
import { formatINR } from '../utils/formatters';

export default function SoldOverlay({ banner }) {
  if (!banner) return null;

  const isUnsold = banner.type === 'LOT_UNSOLD';
  const isRtm = banner.type === 'LOT_SOLD_RTM';

  return (
    <div className="fixed inset-0 z-50 pointer-events-none flex items-center justify-center bg-slate-950/60 backdrop-blur-sm">
      <div className="animate-stamp-pop max-w-md w-full mx-4 rounded-3xl p-8 text-center border-4 shadow-2xl bg-slate-900/95"
        style={{
          borderColor: isUnsold ? '#F43F5E' : isRtm ? '#A855F7' : '#F59E0B',
          boxShadow: isUnsold
            ? '0 0 60px rgba(244,63,94,0.35)'
            : isRtm
            ? '0 0 60px rgba(168,85,247,0.45)'
            : '0 0 60px rgba(245,158,11,0.4)',
        }}
      >
        <div className="flex justify-center mb-3">
          {isUnsold ? (
            <XCircle className="w-14 h-14 text-rose-500" />
          ) : isRtm ? (
            <Sparkles className="w-14 h-14 text-purple-400" />
          ) : (
            <Gavel className="w-14 h-14 text-amber-400" />
          )}
        </div>

        <div
          className={`font-display text-4xl font-extrabold tracking-wider uppercase ${
            isUnsold ? 'text-rose-400' : isRtm ? 'text-purple-300' : 'text-amber-400'
          }`}
        >
          {isUnsold ? 'UNSOLD' : isRtm ? 'RTM MATCHED!' : 'SOLD!'}
        </div>

        <div className="mt-3 text-xl font-bold text-white">{banner.playerName}</div>

        {!isUnsold && banner.teamCode && (
          <div className="mt-4 flex flex-col items-center gap-2">
            <FranchiseBadge code={banner.teamCode} size="lg" showName />
            <div className="text-2xl font-display font-bold text-emerald-400 tabular-nums">
              {formatINR(banner.priceLakhs)}
            </div>
          </div>
        )}

        {isUnsold && (
          <p className="mt-2 text-sm text-slate-400">
            Added to the Accelerated Unsold Round pool
          </p>
        )}
      </div>
    </div>
  );
}
