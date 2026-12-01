import React from 'react';
import { getFranchiseMeta } from '../utils/formatters';

export default function FranchiseBadge({ code, size = 'md', showName = false }) {
  const meta = getFranchiseMeta(code);

  const sizeClasses = {
    xs: 'px-1.5 py-0.5 text-[10px] rounded',
    sm: 'px-2 py-0.5 text-xs rounded-md',
    md: 'px-2.5 py-1 text-xs rounded-lg',
    lg: 'px-3.5 py-1.5 text-sm rounded-xl',
  }[size];

  return (
    <span className="inline-flex items-center gap-2">
      <span
        className={`inline-flex items-center justify-center font-display font-bold tracking-wide shadow-sm border ${sizeClasses}`}
        style={{
          backgroundColor: meta.primary,
          color: meta.textDark ? '#0F172A' : '#FFFFFF',
          borderColor: meta.secondary,
        }}
      >
        {meta.code}
      </span>
      {showName && <span className="font-semibold text-slate-100">{meta.name}</span>}
    </span>
  );
}
