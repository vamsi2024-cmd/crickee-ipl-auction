import React, { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  Trophy,
  Flame,
  Play,
  FastForward,
  Edit3,
  Gavel,
  Users,
  Crown,
  Star,
  Activity,
  X,
  Wifi,
} from 'lucide-react';
import api from '../api/client';
import { createStompClient } from '../api/websocket';
import { useAuth } from '../context/AuthContext';
import FranchiseBadge from '../components/FranchiseBadge';

export default function LeaderboardPage() {
  const { tournamentId } = useParams();
  const { user } = useAuth();

  const [leaderboard, setLeaderboard] = useState(null);
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [creatingMatch, setCreatingMatch] = useState(false);
  const [matchTitle, setMatchTitle] = useState('');
  const [error, setError] = useState('');
  const [liveConnected, setLiveConnected] = useState(false);

  // Admin Scorecard Override modal
  const [overrideTarget, setOverrideTarget] = useState(null); // { matchId, perf }
  const [overrideForm, setOverrideForm] = useState(null);
  const [savingOverride, setSavingOverride] = useState(false);

  const loadAll = useCallback(async () => {
    try {
      const [lbRes, matchRes] = await Promise.all([
        api.get(`/leaderboard/${tournamentId}`),
        api.get(`/matches/tournament/${tournamentId}`),
      ]);
      setLeaderboard(lbRes.data);
      setMatches(matchRes.data);
    } catch (err) {
      setError(err.response?.data?.error || 'Failed to load leaderboard');
    } finally {
      setLoading(false);
    }
  }, [tournamentId]);

  useEffect(() => {
    loadAll();

    const client = createStompClient({
      onConnect: (stomp) => {
        setLiveConnected(true);
        stomp.subscribe(`/topic/tournament/${tournamentId}/scores`, (msg) => {
          const updatedLeaderboard = JSON.parse(msg.body);
          setLeaderboard(updatedLeaderboard);
          api.get(`/matches/tournament/${tournamentId}`).then((res) => setMatches(res.data));
        });
      },
      onDisconnect: () => setLiveConnected(false),
    });

    return () => client.deactivate();
  }, [tournamentId, loadAll]);

  const handleStartLiveMatch = async (e) => {
    e.preventDefault();
    setCreatingMatch(true);
    setError('');
    try {
      const title = matchTitle.trim() || `League Fixture #${matches.length + 1}`;
      await api.post(`/matches/tournament/${tournamentId}`, {
        title,
        startLiveImmediately: true,
      });
      setMatchTitle('');
      await loadAll();
    } catch (err) {
      setError(err.response?.data?.error || 'Could not start match simulation.');
    } finally {
      setCreatingMatch(false);
    }
  };

  const handleSimulateFull = async (matchId) => {
    setError('');
    try {
      await api.post(`/matches/${matchId}/simulate-full`);
      await loadAll();
    } catch (err) {
      setError(err.response?.data?.error || 'Could not finish match.');
    }
  };

  const openOverrideModal = (matchId, perf) => {
    setOverrideTarget({ matchId, perf });
    setOverrideForm({
      playerId: perf.player.id,
      runsScored: perf.runsScored,
      ballsFaced: perf.ballsFaced,
      fours: perf.fours,
      sixes: perf.sixes,
      dismissed: perf.dismissed,
      oversBowled: perf.oversBowled,
      maidens: perf.maidens,
      runsConceded: perf.runsConceded,
      wicketsTaken: perf.wicketsTaken,
      catches: perf.catches,
      stumpings: perf.stumpings,
      runOuts: perf.runOuts,
    });
  };

  const submitOverride = async (e) => {
    e.preventDefault();
    if (!overrideTarget || !overrideForm) return;
    setSavingOverride(true);
    try {
      await api.put(`/matches/${overrideTarget.matchId}/override`, {
        ...overrideForm,
        runsScored: Number(overrideForm.runsScored),
        ballsFaced: Number(overrideForm.ballsFaced),
        fours: Number(overrideForm.fours),
        sixes: Number(overrideForm.sixes),
        oversBowled: Number(overrideForm.oversBowled),
        maidens: Number(overrideForm.maidens),
        runsConceded: Number(overrideForm.runsConceded),
        wicketsTaken: Number(overrideForm.wicketsTaken),
        catches: Number(overrideForm.catches),
        stumpings: Number(overrideForm.stumpings),
        runOuts: Number(overrideForm.runOuts),
      });
      setOverrideTarget(null);
      await loadAll();
    } catch (err) {
      setError(err.response?.data?.error || 'Scorecard override failed.');
    } finally {
      setSavingOverride(false);
    }
  };

  if (loading || !leaderboard) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-12 flex justify-center">
        <div className="w-10 h-10 border-4 border-amber-500 border-t-transparent rounded-full animate-spin" />
      </div>
    );
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2.5 flex-wrap">
            <h1 className="font-display text-3xl font-bold text-white">
              Live Fantasy Leaderboard &amp; Match Center
            </h1>
            {liveConnected && (
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-emerald-500/15 text-emerald-400 border border-emerald-500/30">
                <Wifi className="w-3 h-3" /> Auto-Updating Live
              </span>
            )}
          </div>
          <p className="text-sm text-slate-400 mt-1">
            {leaderboard.tournamentName} • {leaderboard.matchesPlayed} match(es) played • Powered by OOP Captain (2x) &amp; Vice-Captain (1.5x) Scoring Engine
          </p>
        </div>

        <div className="flex items-center gap-2">
          <Link
            to={`/auction/${tournamentId}`}
            className="px-4 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-white flex items-center gap-1.5"
          >
            <Gavel className="w-3.5 h-3.5 text-amber-400" /> Auction Room
          </Link>
          <Link
            to={`/squads/${tournamentId}`}
            className="px-4 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-sky-300 flex items-center gap-1.5"
          >
            <Users className="w-3.5 h-3.5" /> Manage Squads
          </Link>
        </div>
      </div>

      {error && (
        <div className="p-3.5 rounded-xl bg-rose-500/15 border border-rose-500/40 text-rose-200 text-sm">
          {error}
        </div>
      )}

      {/* Standings Table */}
      <div className="stadium-card rounded-2xl overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-800 flex items-center justify-between">
          <h2 className="font-display text-lg font-bold text-white flex items-center gap-2">
            <Trophy className="w-5 h-5 text-amber-400" /> Franchise Standings
          </h2>
          <span className="text-xs text-slate-400">Live rankings recalculate every 15s during live matches</span>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-950/70 text-[11px] uppercase tracking-wider text-slate-400 border-b border-slate-800">
              <tr>
                <th className="px-5 py-3">Rank</th>
                <th className="px-5 py-3">Franchise</th>
                <th className="px-5 py-3">Captain (2x)</th>
                <th className="px-5 py-3">Vice-Captain (1.5x)</th>
                <th className="px-5 py-3 text-center">Playing XI</th>
                <th className="px-5 py-3 text-right">Total Points</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/70">
              {leaderboard.standings.map((row) => (
                <tr key={row.team.id} className="hover:bg-slate-900/50 transition-colors">
                  <td className="px-5 py-3.5 font-display font-extrabold text-lg">
                    <span
                      className={
                        row.rank === 1
                          ? 'text-amber-400'
                          : row.rank === 2
                          ? 'text-slate-300'
                          : row.rank === 3
                          ? 'text-orange-400'
                          : 'text-slate-500'
                      }
                    >
                      #{row.rank}
                    </span>
                  </td>
                  <td className="px-5 py-3.5">
                    <Link to={`/squads/${tournamentId}?teamId=${row.team.id}`} className="hover:opacity-90">
                      <FranchiseBadge code={row.team.franchiseCode} size="sm" showName />
                    </Link>
                    <div className="text-[11px] text-slate-400 mt-0.5">
                      {row.team.aiBot ? 'AI Franchise Bot' : row.team.ownerDisplayName}
                    </div>
                  </td>
                  <td className="px-5 py-3.5">
                    <div className="flex items-center gap-1.5 text-xs font-semibold text-amber-200">
                      <Crown className="w-3.5 h-3.5 text-amber-400" />
                      {row.captainName}
                    </div>
                    <div className="text-[11px] text-slate-400 tabular-nums">
                      {row.captainPoints.toFixed(1)} pts
                    </div>
                  </td>
                  <td className="px-5 py-3.5">
                    <div className="flex items-center gap-1.5 text-xs font-semibold text-sky-200">
                      <Star className="w-3.5 h-3.5 text-sky-400" />
                      {row.viceCaptainName}
                    </div>
                    <div className="text-[11px] text-slate-400 tabular-nums">
                      {row.viceCaptainPoints.toFixed(1)} pts
                    </div>
                  </td>
                  <td className="px-5 py-3.5 text-center text-xs text-slate-300">
                    {row.playingXiSelected} / 11
                  </td>
                  <td className="px-5 py-3.5 text-right font-display text-xl font-extrabold text-emerald-400 tabular-nums">
                    {row.totalFantasyPoints.toFixed(1)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* MVP / Orange Cap / Purple Cap */}
      {leaderboard.mvpLeaders.length > 0 && (
        <div className="grid md:grid-cols-3 gap-4">
          {[
            {
              title: 'Tournament MVP Leaders',
              accent: 'text-amber-400',
              list: leaderboard.mvpLeaders.slice(0, 5),
              metric: (p) => `${p.totalFantasyPoints} pts`,
            },
            {
              title: 'Orange Cap (Runs)',
              accent: 'text-orange-400',
              list: leaderboard.orangeCapLeaders.slice(0, 5),
              metric: (p) => `${p.totalRuns} runs`,
            },
            {
              title: 'Purple Cap (Wickets)',
              accent: 'text-purple-400',
              list: leaderboard.purpleCapLeaders.slice(0, 5),
              metric: (p) => `${p.totalWickets} wkts`,
            },
          ].map((board) => (
            <div key={board.title} className="glass-panel rounded-2xl p-4">
              <h3 className={`font-display text-sm font-bold flex items-center gap-1.5 mb-3 ${board.accent}`}>
                <Flame className="w-4 h-4" /> {board.title}
              </h3>
              <div className="space-y-2">
                {board.list.length === 0 ? (
                  <p className="text-xs text-slate-500">No stats recorded yet.</p>
                ) : (
                  board.list.map((p, idx) => (
                    <div
                      key={p.playerId}
                      className="flex items-center justify-between text-xs p-2 rounded-lg bg-slate-950/60 border border-slate-800/80"
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <span className="text-slate-500 font-mono">{idx + 1}.</span>
                        <span className="font-semibold text-white truncate">{p.playerName}</span>
                        <span className="text-[10px] px-1.5 py-0.5 rounded bg-slate-800 text-slate-300">
                          {p.franchiseCode}
                        </span>
                      </div>
                      <span className={`font-bold tabular-nums shrink-0 ${board.accent}`}>
                        {board.metric(p)}
                      </span>
                    </div>
                  ))
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Automated Match Score Center */}
      <div className="glass-panel rounded-2xl p-5 space-y-5">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <h2 className="font-display text-xl font-bold text-white flex items-center gap-2">
              <Activity className="w-5 h-5 text-emerald-400" />
              Automated Match-Score Engine
            </h2>
            <p className="text-xs text-slate-400 mt-1">
              Start a live simulated match (auto-updates every 15s via Spring Scheduler) or simulate all 20 overs instantly.
              {user?.role === 'ADMIN' && ' As ADMIN, you can also override any player scorecard.'}
            </p>
          </div>

          <form onSubmit={handleStartLiveMatch} className="flex items-center gap-2">
            <input
              type="text"
              value={matchTitle}
              onChange={(e) => setMatchTitle(e.target.value)}
              placeholder={`Match #${matches.length + 1} Title (optional)`}
              className="px-3.5 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white w-56"
            />
            <button
              type="submit"
              disabled={creatingMatch}
              className="px-4 py-2 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs flex items-center gap-1.5 shrink-0 disabled:opacity-60"
            >
              <Play className="w-3.5 h-3.5 fill-current" />
              {creatingMatch ? 'Starting...' : 'Start Live Match'}
            </button>
          </form>
        </div>

        {matches.length === 0 ? (
          <div className="rounded-xl bg-slate-950/60 border border-slate-800 p-8 text-center text-sm text-slate-400">
            No fantasy matches played yet. Buy players in the auction, then click &ldquo;Start Live Match&rdquo; to watch automated score updates flow into the leaderboard!
          </div>
        ) : (
          <div className="space-y-4">
            {matches.map((match) => (
              <div key={match.id} className="rounded-2xl bg-slate-950/75 border border-slate-800 p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-display font-bold text-white">{match.title}</span>
                      <span
                        className={`px-2 py-0.5 text-[10px] font-bold uppercase rounded-full ${
                          match.status === 'LIVE'
                            ? 'bg-emerald-500/20 text-emerald-300 animate-pulse'
                            : 'bg-slate-800 text-slate-300'
                        }`}
                      >
                        {match.status} • {match.oversCompleted}/20 ov
                      </span>
                    </div>
                    <p className="text-xs text-slate-400 mt-0.5">
                      {match.venue} — <span className="text-amber-300">{match.summary}</span>
                    </p>
                  </div>

                  {match.status !== 'COMPLETED' && (
                    <button
                      onClick={() => handleSimulateFull(match.id)}
                      className="px-3.5 py-1.5 rounded-lg bg-amber-500/15 hover:bg-amber-500/25 border border-amber-500/35 text-amber-300 text-xs font-semibold flex items-center gap-1.5"
                    >
                      <FastForward className="w-3.5 h-3.5" /> Finish 20 Overs Now
                    </button>
                  )}
                </div>

                {/* Top Scorecard Performers */}
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead className="text-[10px] uppercase text-slate-500 border-b border-slate-800">
                      <tr>
                        <th className="py-2 pr-3">Player</th>
                        <th className="py-2 px-2">Batting (R/B/4s/6s)</th>
                        <th className="py-2 px-2">Bowling (O/R/W)</th>
                        <th className="py-2 px-2">Fielding</th>
                        <th className="py-2 pl-2 text-right">Base Pts</th>
                        {user?.role === 'ADMIN' && <th className="py-2 pl-2 text-right">Admin</th>}
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-800/50">
                      {match.topPerformances.slice(0, 10).map((perf) => (
                        <tr key={perf.id} className="hover:bg-slate-900/50">
                          <td className="py-2 pr-3 font-semibold text-slate-200">{perf.player.name}</td>
                          <td className="py-2 px-2 text-slate-300 tabular-nums">
                            {perf.runsScored}({perf.ballsFaced}) • {perf.fours}×4, {perf.sixes}×6
                          </td>
                          <td className="py-2 px-2 text-slate-300 tabular-nums">
                            {perf.oversBowled} ov • {perf.runsConceded}r • <strong>{perf.wicketsTaken}w</strong>
                          </td>
                          <td className="py-2 px-2 text-slate-400">
                            {perf.catches}c / {perf.stumpings}st / {perf.runOuts}ro
                          </td>
                          <td className="py-2 pl-2 text-right font-bold text-amber-400 tabular-nums">
                            {perf.baseFantasyPoints.toFixed(1)}
                          </td>
                          {user?.role === 'ADMIN' && (
                            <td className="py-2 pl-2 text-right">
                              <button
                                onClick={() => openOverrideModal(match.id, perf)}
                                className="inline-flex items-center gap-1 px-2 py-1 rounded bg-slate-800 hover:bg-slate-700 text-sky-300"
                              >
                                <Edit3 className="w-3 h-3" /> Edit
                              </button>
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Admin Scorecard Override Modal */}
      {overrideTarget && overrideForm && (
        <div
          className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setOverrideTarget(null)}
        >
          <div
            className="w-full max-w-lg stadium-card rounded-2xl p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between mb-4">
              <div>
                <h3 className="font-display text-lg font-bold text-white">
                  Admin Scorecard Override
                </h3>
                <p className="text-xs text-amber-300">{overrideTarget.perf.player.name}</p>
              </div>
              <button onClick={() => setOverrideTarget(null)} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={submitOverride} className="space-y-4 text-xs">
              <div className="grid grid-cols-4 gap-2.5">
                {[
                  ['runsScored', 'Runs'],
                  ['ballsFaced', 'Balls'],
                  ['fours', '4s'],
                  ['sixes', '6s'],
                  ['oversBowled', 'Overs'],
                  ['runsConceded', 'Runs Conc.'],
                  ['wicketsTaken', 'Wickets'],
                  ['maidens', 'Maidens'],
                  ['catches', 'Catches'],
                  ['stumpings', 'Stumpings'],
                  ['runOuts', 'Run-Outs'],
                ].map(([field, label]) => (
                  <div key={field}>
                    <label className="block text-slate-400 mb-1">{label}</label>
                    <input
                      type="number"
                      step={field === 'oversBowled' ? '0.5' : '1'}
                      min={0}
                      value={overrideForm[field]}
                      onChange={(e) => setOverrideForm({ ...overrideForm, [field]: e.target.value })}
                      className="w-full px-2.5 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                    />
                  </div>
                ))}
              </div>

              <label className="flex items-center gap-2 text-slate-300">
                <input
                  type="checkbox"
                  checked={overrideForm.dismissed}
                  onChange={(e) => setOverrideForm({ ...overrideForm, dismissed: e.target.checked })}
                />
                Dismissed (applies duck penalty if 0 runs for non-bowlers)
              </label>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setOverrideTarget(null)}
                  className="px-4 py-2 rounded-xl bg-slate-800 text-slate-300"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={savingOverride}
                  className="px-5 py-2 rounded-xl bg-amber-500 text-slate-950 font-bold"
                >
                  {savingOverride ? 'Updating...' : 'Apply & Recalculate Points'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
