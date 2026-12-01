import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Plus,
  Gavel,
  Trophy,
  Users,
  KeyRound,
  Bot,
  Clock,
  Shield,
  Sparkles,
  ArrowRight,
  X,
} from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import FranchiseBadge from '../components/FranchiseBadge';
import { FRANCHISES, formatINR } from '../utils/formatters';

export default function DashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();

  const [tournaments, setTournaments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Join by room code
  const [roomCode, setRoomCode] = useState('');
  const [joinFranchise, setJoinFranchise] = useState('CSK');
  const [joiningCode, setJoiningCode] = useState(false);

  // Join specific tournament modal
  const [joinModalTournament, setJoinModalTournament] = useState(null);
  const [selectedJoinCode, setSelectedJoinCode] = useState('MI');

  // Create tournament modal
  const [showCreate, setShowCreate] = useState(false);
  const [creating, setCreating] = useState(false);
  const [createForm, setCreateForm] = useState({
    name: 'IPL 2026 10-Team Mega Auction',
    budgetPurseLakhs: 10000,
    minSquadSize: 11,
    maxSquadSize: 18,
    maxOverseasPlayers: 6,
    maxTeams: 10,
    bidTimerSeconds: 15,
    rtmCardsPerTeam: 2,
    rtmEnabled: true,
    hostFranchiseCode: 'CSK',
    aiBotCount: 9,
  });

  const loadTournaments = async () => {
    try {
      const { data } = await api.get('/tournaments');
      setTournaments(data);
    } catch (err) {
      setError('Failed to load tournaments.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTournaments();
  }, []);

  const handleCreateTournament = async (e) => {
    e.preventDefault();
    setCreating(true);
    setError('');
    try {
      const { data } = await api.post('/tournaments', {
        ...createForm,
        budgetPurseLakhs: Number(createForm.budgetPurseLakhs),
        minSquadSize: Number(createForm.minSquadSize),
        maxSquadSize: Number(createForm.maxSquadSize),
        maxOverseasPlayers: Number(createForm.maxOverseasPlayers),
        maxTeams: Number(createForm.maxTeams),
        bidTimerSeconds: Number(createForm.bidTimerSeconds),
        rtmCardsPerTeam: Number(createForm.rtmCardsPerTeam),
        aiBotCount: Number(createForm.aiBotCount),
      });
      setShowCreate(false);
      navigate(`/auction/${data.id}`);
    } catch (err) {
      setError(err.response?.data?.error || 'Could not create tournament.');
    } finally {
      setCreating(false);
    }
  };

  const handleJoinByCode = async (e) => {
    e.preventDefault();
    if (!roomCode.trim()) return;
    setJoiningCode(true);
    setError('');
    try {
      const { data } = await api.post('/tournaments/join-by-code', {
        roomCode: roomCode.trim().toUpperCase(),
        franchiseCode: joinFranchise,
      });
      navigate(`/auction/${data.id}`);
    } catch (err) {
      setError(err.response?.data?.error || 'Could not join room with that code.');
    } finally {
      setJoiningCode(false);
    }
  };

  const handleJoinTournament = async () => {
    if (!joinModalTournament) return;
    setError('');
    try {
      await api.post(`/tournaments/${joinModalTournament.id}/join`, {
        franchiseCode: selectedJoinCode,
      });
      const targetId = joinModalTournament.id;
      setJoinModalTournament(null);
      navigate(`/auction/${targetId}`);
    } catch (err) {
      setError(err.response?.data?.error || 'Unable to join tournament.');
    }
  };

  const statusBadge = (status) => {
    const styles = {
      LOBBY: 'bg-sky-500/15 text-sky-300 border-sky-500/30',
      LIVE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30 animate-pulse',
      ACCELERATED_ROUND: 'bg-purple-500/15 text-purple-300 border-purple-500/30 animate-pulse',
      PAUSED: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
      COMPLETED: 'bg-slate-700/40 text-slate-300 border-slate-600/40',
    };
    return (
      <span className={`px-2.5 py-0.5 text-[11px] font-bold uppercase tracking-wider rounded-full border ${styles[status] || styles.LOBBY}`}>
        {status.replace('_', ' ')}
      </span>
    );
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-8">
      {/* Top Banner */}
      <div className="stadium-card rounded-3xl p-6 sm:p-8 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
        <div className="space-y-2 max-w-2xl">
          <div className="inline-flex items-center gap-2 text-xs font-semibold text-amber-400">
            <Sparkles className="w-4 h-4" /> Welcome back, {user?.displayName}
          </div>
          <h1 className="font-display text-3xl sm:text-4xl font-bold text-white">
            IPL Mock Auction &amp; Fantasy League Hub
          </h1>
          <p className="text-sm text-slate-400">
            Launch a customizable mega auction with AI rival franchises for instant solo play, or share your 6-digit
            Room Code with friends for live multiplayer bidding wars.
          </p>
        </div>

        <div className="flex flex-wrap gap-3">
          <button
            onClick={() => setShowCreate(true)}
            className="px-5 py-3 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 hover:from-amber-300 hover:to-orange-400 text-slate-950 font-bold text-sm flex items-center gap-2 shadow-lg shadow-amber-500/20 transition-all"
          >
            <Plus className="w-4 h-4" />
            Create Auction Room
          </button>
          <Link
            to="/players"
            className="px-4 py-3 rounded-xl bg-slate-800 hover:bg-slate-700 text-white font-semibold text-sm flex items-center gap-2 border border-slate-700"
          >
            <Users className="w-4 h-4 text-amber-400" />
            Explore 48+ Players
          </Link>
        </div>
      </div>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-500/15 border border-rose-500/40 text-rose-200 text-sm flex items-center justify-between">
          <span>{error}</span>
          <button onClick={() => setError('')} className="text-rose-300 hover:text-white">
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Quick Join by Room Code */}
      <form
        onSubmit={handleJoinByCode}
        className="glass-panel rounded-2xl p-4 sm:p-5 flex flex-col sm:flex-row items-stretch sm:items-center gap-3"
      >
        <div className="flex items-center gap-2 text-sm font-semibold text-slate-200 shrink-0">
          <KeyRound className="w-4 h-4 text-amber-400" />
          Join Private Room
        </div>
        <input
          type="text"
          value={roomCode}
          onChange={(e) => setRoomCode(e.target.value.toUpperCase())}
          placeholder="Enter Room Code (e.g. X7K9P2)"
          className="flex-1 px-3.5 py-2 rounded-xl bg-slate-950 border border-slate-800 focus:border-amber-500 focus:outline-none text-sm font-mono uppercase tracking-wider text-white"
        />
        <select
          value={joinFranchise}
          onChange={(e) => setJoinFranchise(e.target.value)}
          className="px-3.5 py-2 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
        >
          {FRANCHISES.map((f) => (
            <option key={f.code} value={f.code}>
              {f.code} — {f.name}
            </option>
          ))}
        </select>
        <button
          type="submit"
          disabled={joiningCode}
          className="px-5 py-2 rounded-xl bg-sky-500 hover:bg-sky-400 text-slate-950 font-bold text-sm transition-colors disabled:opacity-50"
        >
          {joiningCode ? 'Joining...' : 'Join Room'}
        </button>
      </form>

      {/* Tournaments Grid */}
      <div>
        <div className="flex items-center justify-between mb-4">
          <h2 className="font-display text-xl font-bold text-white flex items-center gap-2">
            <Gavel className="w-5 h-5 text-amber-400" />
            Active &amp; Recent Auction Rooms
          </h2>
          <span className="text-xs text-slate-400">{tournaments.length} rooms available</span>
        </div>

        {loading ? (
          <div className="grid md:grid-cols-2 gap-5">
            {[1, 2].map((n) => (
              <div key={n} className="h-56 rounded-2xl bg-slate-900/60 border border-slate-800 animate-pulse" />
            ))}
          </div>
        ) : tournaments.length === 0 ? (
          <div className="glass-panel rounded-2xl p-12 text-center">
            <p className="text-slate-400">No auction rooms yet. Create one to start bidding!</p>
          </div>
        ) : (
          <div className="grid md:grid-cols-2 gap-5">
            {tournaments.map((t) => {
              const myTeam = t.teams.find((tm) => tm.ownerUserId === user?.id);
              const takenCodes = new Set(t.teams.map((tm) => tm.franchiseCode));
              const firstAvailable = FRANCHISES.find((f) => !takenCodes.has(f.code));

              return (
                <div key={t.id} className="stadium-card rounded-2xl p-5 flex flex-col justify-between gap-4 hover:border-amber-500/35 transition-colors">
                  <div>
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <div className="flex items-center gap-2 flex-wrap">
                          <h3 className="font-display text-lg font-bold text-white">{t.name}</h3>
                          {statusBadge(t.status)}
                        </div>
                        <p className="text-xs text-slate-400 mt-1">
                          Host: <span className="text-slate-200">{t.hostDisplayName}</span> • Room Code:{' '}
                          <span className="font-mono font-bold text-amber-300 bg-amber-500/10 px-1.5 py-0.5 rounded">
                            {t.roomCode}
                          </span>
                        </p>
                      </div>
                      {myTeam && <FranchiseBadge code={myTeam.franchiseCode} size="sm" />}
                    </div>

                    {/* Rules strip */}
                    <div className="mt-4 grid grid-cols-4 gap-2 text-center">
                      <div className="rounded-xl bg-slate-950/70 border border-slate-800/80 py-2 px-1">
                        <div className="text-[10px] text-slate-400 uppercase">Purse</div>
                        <div className="text-xs font-bold text-amber-300 tabular-nums">
                          {formatINR(t.budgetPurseLakhs)}
                        </div>
                      </div>
                      <div className="rounded-xl bg-slate-950/70 border border-slate-800/80 py-2 px-1">
                        <div className="text-[10px] text-slate-400 uppercase">Squad</div>
                        <div className="text-xs font-bold text-white">
                          {t.minSquadSize}–{t.maxSquadSize}
                        </div>
                      </div>
                      <div className="rounded-xl bg-slate-950/70 border border-slate-800/80 py-2 px-1">
                        <div className="text-[10px] text-slate-400 uppercase flex items-center justify-center gap-0.5">
                          <Clock className="w-2.5 h-2.5" /> Timer
                        </div>
                        <div className="text-xs font-bold text-white">{t.bidTimerSeconds}s</div>
                      </div>
                      <div className="rounded-xl bg-slate-950/70 border border-slate-800/80 py-2 px-1">
                        <div className="text-[10px] text-slate-400 uppercase flex items-center justify-center gap-0.5">
                          <Shield className="w-2.5 h-2.5" /> RTM
                        </div>
                        <div className="text-xs font-bold text-purple-300">
                          {t.rtmEnabled ? `${t.rtmCardsPerTeam} Cards` : 'Off'}
                        </div>
                      </div>
                    </div>

                    {/* Teams seated */}
                    <div className="mt-4">
                      <div className="text-[11px] text-slate-400 mb-2 flex items-center justify-between">
                        <span>
                          Franchises Seated ({t.teams.length}/{t.maxTeams})
                        </span>
                        <span className="inline-flex items-center gap-1 text-slate-500">
                          <Bot className="w-3 h-3" /> {t.teams.filter((x) => x.aiBot).length} AI Bots
                        </span>
                      </div>
                      <div className="flex flex-wrap gap-1.5">
                        {t.teams.map((tm) => (
                          <div
                            key={tm.id}
                            className="inline-flex items-center gap-1 bg-slate-950/80 border border-slate-800 rounded-lg pr-2 pl-1 py-0.5 text-[11px]"
                          >
                            <FranchiseBadge code={tm.franchiseCode} size="xs" />
                            <span className="text-slate-300">
                              {tm.aiBot ? 'Bot' : tm.ownerDisplayName.split(' ')[0]}
                            </span>
                          </div>
                        ))}
                      </div>
                    </div>
                  </div>

                  {/* Actions */}
                  <div className="pt-3 border-t border-slate-800/80 flex flex-wrap items-center gap-2">
                    <Link
                      to={`/auction/${t.id}`}
                      className="flex-1 min-w-[140px] py-2.5 px-3 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 font-bold text-xs flex items-center justify-center gap-1.5 transition-colors"
                    >
                      <Gavel className="w-3.5 h-3.5" />
                      {t.status === 'LIVE' || t.status === 'ACCELERATED_ROUND'
                        ? 'Enter Live Auction'
                        : 'Open Auction Room'}
                      <ArrowRight className="w-3.5 h-3.5" />
                    </Link>

                    {!myTeam && t.status === 'LOBBY' && firstAvailable && t.teams.length < t.maxTeams && (
                      <button
                        onClick={() => {
                          setJoinModalTournament(t);
                          setSelectedJoinCode(firstAvailable.code);
                        }}
                        className="py-2.5 px-3 rounded-xl bg-sky-500/15 hover:bg-sky-500/25 border border-sky-500/35 text-sky-300 font-semibold text-xs"
                      >
                        Join Franchise
                      </button>
                    )}

                    <Link
                      to={`/squads/${t.id}`}
                      className="py-2.5 px-3 rounded-xl bg-slate-800 hover:bg-slate-700 text-slate-200 font-semibold text-xs"
                    >
                      Squads
                    </Link>
                    <Link
                      to={`/leaderboard/${t.id}`}
                      className="py-2.5 px-3 rounded-xl bg-slate-800 hover:bg-slate-700 text-amber-300 font-semibold text-xs flex items-center gap-1"
                    >
                      <Trophy className="w-3.5 h-3.5" /> Scores
                    </Link>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Create Tournament Modal */}
      {showCreate && (
        <div
          className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4 overflow-y-auto"
          onClick={() => setShowCreate(false)}
        >
          <div
            className="w-full max-w-xl stadium-card rounded-2xl p-6 shadow-2xl my-8"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between mb-5">
              <h2 className="font-display text-xl font-bold text-white">Create Custom IPL Auction</h2>
              <button onClick={() => setShowCreate(false)} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateTournament} className="space-y-4">
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Tournament Name</label>
                <input
                  type="text"
                  required
                  value={createForm.name}
                  onChange={(e) => setCreateForm({ ...createForm, name: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                />
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Your IPL Franchise</label>
                  <select
                    value={createForm.hostFranchiseCode}
                    onChange={(e) => setCreateForm({ ...createForm, hostFranchiseCode: e.target.value })}
                    className="w-full px-3 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  >
                    {FRANCHISES.map((f) => (
                      <option key={f.code} value={f.code}>
                        {f.code} — {f.name}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">
                    Max Teams (2–10)
                  </label>
                  <input
                    type="number"
                    min={2}
                    max={10}
                    value={createForm.maxTeams}
                    onChange={(e) => {
                      const nextMax = Math.max(2, Math.min(10, Number(e.target.value) || 2));
                      setCreateForm({
                        ...createForm,
                        maxTeams: nextMax,
                        aiBotCount: Math.min(Number(createForm.aiBotCount), nextMax - 1),
                      });
                    }}
                    className="w-full px-3 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">
                    AI Rival Bots (0–9)
                  </label>
                  <input
                    type="number"
                    min={0}
                    max={9}
                    value={createForm.aiBotCount}
                    onChange={(e) => {
                      const bots = Math.max(0, Math.min(9, Number(e.target.value) || 0));
                      setCreateForm({
                        ...createForm,
                        aiBotCount: bots,
                        maxTeams: Math.max(Number(createForm.maxTeams), Math.min(10, bots + 1)),
                      });
                    }}
                    className="w-full px-3 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  />
                </div>
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Purse (Lakhs)</label>
                  <input
                    type="number"
                    min={2000}
                    max={25000}
                    step={500}
                    value={createForm.budgetPurseLakhs}
                    onChange={(e) => setCreateForm({ ...createForm, budgetPurseLakhs: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  />
                  <span className="text-[10px] text-amber-400">{formatINR(Number(createForm.budgetPurseLakhs))}</span>
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Countdown (sec)</label>
                  <input
                    type="number"
                    min={8}
                    max={30}
                    value={createForm.bidTimerSeconds}
                    onChange={(e) => setCreateForm({ ...createForm, bidTimerSeconds: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Max Overseas</label>
                  <input
                    type="number"
                    min={2}
                    max={10}
                    value={createForm.maxOverseasPlayers}
                    onChange={(e) => setCreateForm({ ...createForm, maxOverseasPlayers: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  />
                </div>
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Min Squad</label>
                  <input
                    type="number"
                    min={5}
                    max={18}
                    value={createForm.minSquadSize}
                    onChange={(e) => setCreateForm({ ...createForm, minSquadSize: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Max Squad</label>
                  <input
                    type="number"
                    min={11}
                    max={25}
                    value={createForm.maxSquadSize}
                    onChange={(e) => setCreateForm({ ...createForm, maxSquadSize: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">RTM Cards / Team</label>
                  <input
                    type="number"
                    min={0}
                    max={5}
                    value={createForm.rtmCardsPerTeam}
                    onChange={(e) => setCreateForm({ ...createForm, rtmCardsPerTeam: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white"
                  />
                </div>
              </div>

              <label className="flex items-center gap-2.5 text-xs text-slate-300 cursor-pointer pt-1">
                <input
                  type="checkbox"
                  checked={createForm.rtmEnabled}
                  onChange={(e) => setCreateForm({ ...createForm, rtmEnabled: e.target.checked })}
                  className="rounded border-slate-700 bg-slate-900 text-amber-500"
                />
                Enable Right to Match (RTM) cards for players' previous IPL franchises
              </label>

              <div className="flex justify-end gap-2.5 pt-3">
                <button
                  type="button"
                  onClick={() => setShowCreate(false)}
                  className="px-4 py-2.5 rounded-xl bg-slate-800 hover:bg-slate-700 text-sm font-medium text-slate-200"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={creating}
                  className="px-5 py-2.5 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 text-slate-950 font-bold text-sm disabled:opacity-60"
                >
                  {creating ? 'Creating Room...' : 'Launch Auction Room'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Join Franchise Modal */}
      {joinModalTournament && (
        <div
          className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setJoinModalTournament(null)}
        >
          <div
            className="w-full max-w-md stadium-card rounded-2xl p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="font-display text-lg font-bold text-white mb-1">
              Pick Your Franchise
            </h3>
            <p className="text-xs text-slate-400 mb-4">{joinModalTournament.name}</p>

            <div className="grid grid-cols-2 gap-2.5">
              {FRANCHISES.map((f) => {
                const taken = joinModalTournament.teams.some((tm) => tm.franchiseCode === f.code);
                const selected = selectedJoinCode === f.code;
                return (
                  <button
                    key={f.code}
                    disabled={taken}
                    onClick={() => setSelectedJoinCode(f.code)}
                    className={`p-2.5 rounded-xl border text-left flex items-center gap-2 transition-all ${
                      taken
                        ? 'opacity-35 cursor-not-allowed bg-slate-950 border-slate-800'
                        : selected
                        ? 'bg-amber-500/15 border-amber-400'
                        : 'bg-slate-900 border-slate-800 hover:border-slate-600'
                    }`}
                  >
                    <FranchiseBadge code={f.code} size="xs" />
                    <span className="text-xs font-medium text-white truncate">{f.name}</span>
                  </button>
                );
              })}
            </div>

            <div className="mt-5 flex justify-end gap-2">
              <button
                onClick={() => setJoinModalTournament(null)}
                className="px-4 py-2 rounded-xl bg-slate-800 text-xs font-semibold text-slate-300"
              >
                Cancel
              </button>
              <button
                onClick={handleJoinTournament}
                className="px-5 py-2 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-bold"
              >
                Confirm &amp; Enter Room
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
