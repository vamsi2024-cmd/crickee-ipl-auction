export const FRANCHISES = [
  { code: 'CSK', name: 'Chennai Super Kings', primary: '#F9CD05', secondary: '#0081E9', textDark: true },
  { code: 'MI', name: 'Mumbai Indians', primary: '#004BA0', secondary: '#D1AB3E', textDark: false },
  { code: 'RCB', name: 'Royal Challengers Bengaluru', primary: '#EC1C24', secondary: '#1C1C1C', textDark: false },
  { code: 'KKR', name: 'Kolkata Knight Riders', primary: '#3A225D', secondary: '#F2C029', textDark: false },
  { code: 'SRH', name: 'Sunrisers Hyderabad', primary: '#FF822A', secondary: '#1C1C1C', textDark: true },
  { code: 'RR', name: 'Rajasthan Royals', primary: '#EA1A85', secondary: '#254AA5', textDark: false },
  { code: 'DC', name: 'Delhi Capitals', primary: '#0078BC', secondary: '#EF1B23', textDark: false },
  { code: 'PBKS', name: 'Punjab Kings', primary: '#ED1B24', secondary: '#DCDDDF', textDark: false },
  { code: 'GT', name: 'Gujarat Titans', primary: '#1B2133', secondary: '#DBBE6E', textDark: false },
  { code: 'LSG', name: 'Lucknow Super Giants', primary: '#0057E2', secondary: '#FF6B00', textDark: false },
];

export function getFranchiseMeta(code) {
  return (
    FRANCHISES.find((f) => f.code === code) || {
      code: code || 'IPL',
      name: code || 'Franchise',
      primary: '#F59E0B',
      secondary: '#0F172A',
      textDark: true,
    }
  );
}

export function formatINR(lakhs) {
  if (lakhs === null || lakhs === undefined) return '₹0 L';
  if (lakhs >= 100) {
    const cr = lakhs / 100;
    return `₹${cr.toFixed(2)} Cr`;
  }
  return `₹${lakhs} L`;
}

export function getIncrementSlab(currentBidLakhs) {
  if (!currentBidLakhs || currentBidLakhs <= 0) return 0;
  if (currentBidLakhs < 100) return 5;
  if (currentBidLakhs < 200) return 10;
  if (currentBidLakhs < 500) return 20;
  return 25;
}

export function getRoleBadgeClasses(role) {
  switch (role) {
    case 'BATSMAN':
      return 'bg-sky-500/15 text-sky-300 border-sky-500/30';
    case 'BOWLER':
      return 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30';
    case 'ALL_ROUNDER':
      return 'bg-purple-500/15 text-purple-300 border-purple-500/30';
    case 'WICKET_KEEPER':
      return 'bg-amber-500/15 text-amber-300 border-amber-500/30';
    default:
      return 'bg-slate-700/40 text-slate-300 border-slate-600/40';
  }
}

export function getInitials(name = '') {
  const parts = name.trim().split(/\s+/);
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}
