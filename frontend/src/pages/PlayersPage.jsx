import React, { useCallback, useEffect, useState } from 'react';
import { Search, Globe, Flame, Filter, Plus, X } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import FranchiseBadge from '../components/FranchiseBadge';
import PlayerCardModal from '../components/PlayerCardModal';
import { FRANCHISES, formatINR, getInitials, getRoleBadgeClasses } from '../utils/formatters';

const SETS = [
  ['', 'All Sets'],
  ['MARQUEE', 'Marquee Set'],
  ['CAPPED_BATTERS', 'Capped Batters'],
  ['CAPPED_ALL_ROUNDERS', 'Capped All-Rounders'],
  ['CAPPED_WICKET_KEEPERS', 'Capped Wicket-Keepers'],
  ['CAPPED_BOWLERS', 'Capped Bowlers'],
  ['UNCAPPED', 'Uncapped Gems'],
];

const ROLES = [
  ['', 'All Roles'],
  ['BATSMAN', 'Batsman'],
  ['BOWLER', 'Bowler'],
  ['ALL_ROUNDER', 'All-Rounder'],
  ['WICKET_KEEPER', 'Wicket-Keeper'],
];

const DEFAULT_NEW_PLAYER = {
  name: '',
  nationality: 'India',
  overseas: false,
  age: 24,
  role: 'BATSMAN',
  playerSet: 'UNCAPPED',
  basePriceLakhs: 50,
  previousFranchise: '',
  battingStyle: 'Right-Hand Bat',
  bowlingStyle: 'N/A',
  overallRating: 82,
  matchesPlayed: 20,
  totalRuns: 450,
  battingAverage: 28.5,
  strikeRate: 140.0,
  totalWickets: 0,
  economyRate: 0.0,
  bio: '',
};

export default function PlayersPage() {
  const { user } = useAuth();
  const [players, setPlayers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [role, setRole] = useState('');
  const [playerSet, setPlayerSet] = useState('');
  const [overseas, setOverseas] = useState('');
  const [selectedPlayer, setSelectedPlayer] = useState(null);

  const [showAddModal, setShowAddModal] = useState(false);
  const [newPlayer, setNewPlayer] = useState(DEFAULT_NEW_PLAYER);
  const [saving, setSaving] = useState(false);
  const [addError, setAddError] = useState('');

  const fetchPlayers = useCallback(() => {
    setLoading(true);
    const params = {};
    if (search.trim()) params.search = search.trim();
    if (role) params.role = role;
    if (playerSet) params.playerSet = playerSet;
    if (overseas !== '') params.overseas = overseas === 'true';

    api
      .get('/players', { params })
      .then((res) => setPlayers(res.data))
      .finally(() => setLoading(false));
  }, [search, role, playerSet, overseas]);

  useEffect(() => {
    fetchPlayers();
  }, [fetchPlayers]);

  const handleCreatePlayer = async (e) => {
    e.preventDefault();
    setSaving(true);
    setAddError('');
    try {
      await api.post('/players', {
        ...newPlayer,
        age: Number(newPlayer.age),
        basePriceLakhs: Number(newPlayer.basePriceLakhs),
        overallRating: Number(newPlayer.overallRating),
        matchesPlayed: Number(newPlayer.matchesPlayed),
        totalRuns: Number(newPlayer.totalRuns),
        battingAverage: Number(newPlayer.battingAverage),
        strikeRate: Number(newPlayer.strikeRate),
        totalWickets: Number(newPlayer.totalWickets),
        economyRate: Number(newPlayer.economyRate),
        previousFranchise: newPlayer.previousFranchise || null,
      });
      setShowAddModal(false);
      setNewPlayer(DEFAULT_NEW_PLAYER);
      fetchPlayers();
    } catch (err) {
      setAddError(err.response?.data?.error || 'Could not add player. Make sure you are signed in as ADMIN.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-bold text-white">IPL Auction Player Pool</h1>
          <p className="text-sm text-slate-400 mt-1">
            Scout {players.length} marquee, capped, and uncapped stars before entering the auction room.
          </p>
        </div>

        {user?.role === 'ADMIN' && (
          <button
            onClick={() => {
              setAddError('');
              setShowAddModal(true);
            }}
            className="px-4 py-2.5 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 hover:from-amber-300 hover:to-orange-400 text-slate-950 font-bold text-xs flex items-center gap-1.5 shadow-lg shadow-amber-500/20 self-start sm:self-auto"
          >
            <Plus className="w-4 h-4" />
            Add New Player
          </button>
        )}
      </div>

      {/* Filters */}
      <div className="glass-panel rounded-2xl p-4 grid sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search player or country..."
            className="w-full pl-10 pr-3 py-2.5 rounded-xl bg-slate-950 border border-slate-800 focus:border-amber-500 focus:outline-none text-sm text-white"
          />
        </div>

        <select
          value={playerSet}
          onChange={(e) => setPlayerSet(e.target.value)}
          className="px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
        >
          {SETS.map(([val, label]) => (
            <option key={val} value={val}>
              {label}
            </option>
          ))}
        </select>

        <select
          value={role}
          onChange={(e) => setRole(e.target.value)}
          className="px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
        >
          {ROLES.map(([val, label]) => (
            <option key={val} value={val}>
              {label}
            </option>
          ))}
        </select>

        <select
          value={overseas}
          onChange={(e) => setOverseas(e.target.value)}
          className="px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
        >
          <option value="">Indian &amp; Overseas</option>
          <option value="false">Indian Players Only</option>
          <option value="true">Overseas Players Only</option>
        </select>
      </div>

      {/* Player Grid */}
      {loading ? (
        <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {[1, 2, 3, 4, 5, 6].map((i) => (
            <div key={i} className="h-44 rounded-2xl bg-slate-900/60 border border-slate-800 animate-pulse" />
          ))}
        </div>
      ) : (
        <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {players.map((p) => (
            <button
              key={p.id}
              onClick={() => setSelectedPlayer(p)}
              className="text-left stadium-card rounded-2xl p-5 hover:border-amber-400/50 transition-all group"
            >
              <div className="flex items-start gap-3.5">
                <div className="w-14 h-14 rounded-2xl bg-gradient-to-br from-amber-500/20 to-slate-800 border border-amber-400/25 flex items-center justify-center font-display text-lg font-bold text-amber-300 shrink-0 group-hover:scale-105 transition-transform">
                  {getInitials(p.name)}
                </div>
                <div className="flex-1 min-w-0">
                  <div className="flex items-center justify-between gap-2">
                    <h3 className="font-display font-bold text-white truncate">{p.name}</h3>
                    <span className="inline-flex items-center gap-0.5 text-xs font-bold text-emerald-400 shrink-0">
                      <Flame className="w-3.5 h-3.5" /> {p.overallRating}
                    </span>
                  </div>
                  <div className="text-xs text-slate-400 flex items-center gap-1.5 mt-0.5">
                    <span>{p.nationality}</span>
                    {p.overseas && <Globe className="w-3 h-3 text-indigo-400" />}
                    <span>•</span>
                    <span>{p.setLabel}</span>
                  </div>
                  <div className="mt-2 flex items-center gap-2 flex-wrap">
                    <span className={`px-2 py-0.5 text-[10px] font-semibold rounded-full border ${getRoleBadgeClasses(p.role)}`}>
                      {p.roleLabel}
                    </span>
                    {p.previousFranchise && <FranchiseBadge code={p.previousFranchise} size="xs" />}
                  </div>
                </div>
              </div>

              <div className="mt-4 pt-3 border-t border-slate-800/80 flex items-center justify-between text-xs">
                <div className="text-slate-400 space-x-3 tabular-nums">
                  <span>
                    Runs: <strong className="text-slate-200">{p.totalRuns.toLocaleString()}</strong>
                  </span>
                  <span>
                    Wkts: <strong className="text-slate-200">{p.totalWickets}</strong>
                  </span>
                </div>
                <div className="font-display font-bold text-amber-400 tabular-nums">
                  Base {formatINR(p.basePriceLakhs)}
                </div>
              </div>
            </button>
          ))}
        </div>
      )}

      {!loading && players.length === 0 && (
        <div className="glass-panel rounded-2xl p-12 text-center text-slate-400 flex flex-col items-center gap-2">
          <Filter className="w-6 h-6 text-slate-500" />
          No players matched your filter criteria.
        </div>
      )}

      <PlayerCardModal player={selectedPlayer} onClose={() => setSelectedPlayer(null)} />

      {/* Admin Add Player Modal */}
      {showAddModal && (
        <div
          className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4 overflow-y-auto"
          onClick={() => setShowAddModal(false)}
        >
          <div
            className="w-full max-w-xl stadium-card rounded-2xl p-6 shadow-2xl my-8"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between mb-4">
              <h2 className="font-display text-xl font-bold text-white">Add New IPL Player</h2>
              <button onClick={() => setShowAddModal(false)} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>

            {addError && (
              <div className="mb-4 p-3 rounded-xl bg-rose-500/15 border border-rose-500/40 text-rose-200 text-xs">
                {addError}
              </div>
            )}

            <form onSubmit={handleCreatePlayer} className="space-y-3.5 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-slate-300 mb-1">Player Name *</label>
                  <input
                    type="text"
                    required
                    value={newPlayer.name}
                    onChange={(e) => setNewPlayer({ ...newPlayer, name: e.target.value })}
                    placeholder="e.g. Tilak Varma"
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
                <div>
                  <label className="block text-slate-300 mb-1">Nationality *</label>
                  <input
                    type="text"
                    required
                    value={newPlayer.nationality}
                    onChange={(e) => {
                      const nat = e.target.value;
                      setNewPlayer({
                        ...newPlayer,
                        nationality: nat,
                        overseas: nat.trim().toLowerCase() !== 'india',
                      });
                    }}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-slate-300 mb-1">Role</label>
                  <select
                    value={newPlayer.role}
                    onChange={(e) => setNewPlayer({ ...newPlayer, role: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  >
                    {ROLES.filter(([v]) => v).map(([v, label]) => (
                      <option key={v} value={v}>
                        {label}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-slate-300 mb-1">Auction Set</label>
                  <select
                    value={newPlayer.playerSet}
                    onChange={(e) => setNewPlayer({ ...newPlayer, playerSet: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  >
                    {SETS.filter(([v]) => v).map(([v, label]) => (
                      <option key={v} value={v}>
                        {label}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-slate-300 mb-1">Prev. Franchise (RTM)</label>
                  <select
                    value={newPlayer.previousFranchise}
                    onChange={(e) => setNewPlayer({ ...newPlayer, previousFranchise: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  >
                    <option value="">None (Fresh)</option>
                    {FRANCHISES.map((f) => (
                      <option key={f.code} value={f.code}>
                        {f.code}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-4 gap-3">
                <div>
                  <label className="block text-slate-300 mb-1">Base Price (L)</label>
                  <input
                    type="number"
                    min={20}
                    max={500}
                    step={5}
                    value={newPlayer.basePriceLakhs}
                    onChange={(e) => setNewPlayer({ ...newPlayer, basePriceLakhs: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
                <div>
                  <label className="block text-slate-300 mb-1">Rating (50–99)</label>
                  <input
                    type="number"
                    min={50}
                    max={99}
                    value={newPlayer.overallRating}
                    onChange={(e) => setNewPlayer({ ...newPlayer, overallRating: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
                <div>
                  <label className="block text-slate-300 mb-1">Age</label>
                  <input
                    type="number"
                    min={16}
                    max={50}
                    value={newPlayer.age}
                    onChange={(e) => setNewPlayer({ ...newPlayer, age: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
                <label className="flex items-center gap-2 text-slate-300 pt-5 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={newPlayer.overseas}
                    onChange={(e) => setNewPlayer({ ...newPlayer, overseas: e.target.checked })}
                  />
                  Overseas
                </label>
              </div>

              <div className="grid grid-cols-4 gap-3">
                <div>
                  <label className="block text-slate-300 mb-1">Matches</label>
                  <input
                    type="number"
                    min={0}
                    value={newPlayer.matchesPlayed}
                    onChange={(e) => setNewPlayer({ ...newPlayer, matchesPlayed: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
                <div>
                  <label className="block text-slate-300 mb-1">Runs</label>
                  <input
                    type="number"
                    min={0}
                    value={newPlayer.totalRuns}
                    onChange={(e) => setNewPlayer({ ...newPlayer, totalRuns: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
                <div>
                  <label className="block text-slate-300 mb-1">Strike Rate</label>
                  <input
                    type="number"
                    step="0.1"
                    min={0}
                    value={newPlayer.strikeRate}
                    onChange={(e) => setNewPlayer({ ...newPlayer, strikeRate: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
                <div>
                  <label className="block text-slate-300 mb-1">Wickets</label>
                  <input
                    type="number"
                    min={0}
                    value={newPlayer.totalWickets}
                    onChange={(e) => setNewPlayer({ ...newPlayer, totalWickets: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                  />
                </div>
              </div>

              <div>
                <label className="block text-slate-300 mb-1">Short Bio</label>
                <input
                  type="text"
                  value={newPlayer.bio}
                  onChange={(e) => setNewPlayer({ ...newPlayer, bio: e.target.value })}
                  placeholder="e.g. Stylish left-handed middle-order batter."
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setShowAddModal(false)}
                  className="px-4 py-2 rounded-xl bg-slate-800 text-slate-300"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="px-5 py-2 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 font-bold"
                >
                  {saving ? 'Saving...' : 'Save Player to Pool'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
