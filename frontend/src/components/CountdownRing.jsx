import React from 'react';

export default function CountdownRing({ remainingSeconds = 0, totalSeconds = 15, phase = 'BIDDING' }) {
  const safeTotal = Math.max(1, totalSeconds || 15);
  const clamped = Math.max(0, Math.min(remainingSeconds, safeTotal));
  const ratio = clamped / safeTotal;

  const radius = 44;
  const circumference = 2 * Math.PI * radius;
  const strokeDashoffset = circumference * (1 - ratio);

  const isUrgent = clamped > 0 && clamped <= 5;
  const isRtm = phase === 'RTM';

  const strokeColor = isRtm
    ? '#A855F7'
    : isUrgent
    ? '#F43F5E'
    : clamped <= 9
    ? '#F59E0B'
    : '#10B981';

  return (
    <div className={`relative w-28 h-28 flex items-center justify-center ${isUrgent ? 'animate-pulse-fast' : ''}`}>
      <svg className="w-28 h-28 -rotate-90" viewBox="0 0 100 100">
        <circle
          cx="50"
          cy="50"
          r={radius}
          fill="none"
          stroke="rgba(148,163,184,0.16)"
          strokeWidth="7"
        />
        <circle
          cx="50"
          cy="50"
          r={radius}
          fill="none"
          stroke={strokeColor}
          strokeWidth="7"
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={strokeDashoffset}
          className="transition-all duration-700 ease-linear"
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <span
          className={`font-display text-3xl font-bold tabular-nums ${
            isUrgent ? 'text-rose-400' : isRtm ? 'text-purple-300' : 'text-white'
          }`}
        >
          {clamped}
        </span>
        <span className="text-[10px] font-bold uppercase tracking-widest text-slate-400">
          {isRtm ? 'RTM SEC' : phase === 'PAUSED' ? 'PAUSED' : 'SEC'}
        </span>
      </div>
    </div>
  );
}
