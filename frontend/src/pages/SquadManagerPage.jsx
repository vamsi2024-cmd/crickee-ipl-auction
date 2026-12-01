import React, { useEffect, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { Crown, Star, Globe, Gavel, Trophy, Save, CheckCircle2, AlertCircle } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import FranchiseBadge from '../components/FranchiseBadge';
import PlayerCardModal from '../components/PlayerCardModal';
import { formatINR, getRoleBadgeClasses } from '../utils/formatters';

export default function SquadManagerPage() {
  const { tournamentId } = useParams();
  const [searchParams] = useSearchParams();
  const { user } = useAuth();

  const [squads, setSquads] = useState([]);
  const [selectedTeamId, setSelectedTeamId] = useState(null);
  const [loading, setLoading] = useState(true);

  const [xiIds, setXiIds] = useState(new Set());
  const [captainId, setCaptainId] = useState(null);
  const [viceCaptainId, setViceCaptainId] = useState(null);
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState(null);
  const [modalPlayer, setModalPlayer] = useState(null);

  const syncSelectionFromOverview = (overview) => {
    if (!overview) return;
    const ids = new Set(overview.players.filter((p) => p.inPlayingXi).map((p) => p.player.id));
    const cap = overview.players.find((p) => p.captain)?.player.id || null;
    const vc = overview.players.find((p) => p.viceCaptain)?.player.id || null;
    setXiIds(ids);
    setCaptainId(cap);
    setViceCaptainId(vc);
  };

  const loadSquads = async (preferredTeamId = null) => {
    try {
      const { data } = await api.get(`/squads/tournament/${tournamentId}`);
      setSquads(data);

      const queryTeamId = preferredTeamId || Number(searchParams.get('teamId'));
      const ownTeam = data.find((s) => s.team.ownerUserId === user?.id);
      const initial =
        data.find((s) => s.team.id === queryTeamId) || ownTeam || data[0] || null;

      if (initial) {
        setSelectedTeamId(initial.team.id);
        syncSelectionFromOverview(initial);
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadSquads();
  }, [tournamentId]);

  const currentOverview = squads.find((s) => s.team.id === selectedTeamId);
  const canEdit =
    currentOverview &&
    (currentOverview.team.ownerUserId === user?.id || user?.role === 'ADMIN');

  const handleSelectTeam = (overview) => {
    setSelectedTeamId(overview.team.id);
    syncSelectionFromOverview(overview);
    setFeedback(null);
  };

  const togglePlayingXi = (playerId, isOverseas) => {
    if (!canEdit) return;
    const next = new Set(xiIds);
    if (next.has(playerId)) {
      next.delete(playerId);
      if (captainId === playerId) setCaptainId(null);
      if (viceCaptainId === playerId) setViceCaptainId(null);
    } else {
      if (next.size >= 11) {
        setFeedback({ type: 'error', text: 'Playing XI is already full (11 players max).' });
        return;
      }
      const overseasCount = currentOverview.players.filter(
        (sp) => next.has(sp.player.id) && sp.player.overseas
      ).length;
      if (isOverseas && overseasCount >= 4) {
        setFeedback({ type: 'error', text: 'IPL Rule: Max 4 overseas players in Playing XI.' });
        return;
      }
      next.add(playerId);
    }
    setXiIds(next);
    setFeedback(null);
  };

  const assignCaptain = (playerId) => {
    if (!canEdit) return;
    if (!xiIds.has(playerId)) {
      setFeedback({ type: 'error', text: 'Add player to Playing XI before setting as Captain.' });
      return;
    }
    setCaptainId(playerId);
    if (viceCaptainId === playerId) setViceCaptainId(null);
    setFeedback(null);
  };

  const assignViceCaptain = (playerId) => {
    if (!canEdit) return;
    if (!xiIds.has(playerId)) {
      setFeedback({ type: 'error', text: 'Add player to Playing XI before setting as Vice-Captain.' });
      return;
    }
    setViceCaptainId(playerId);
    if (captainId === playerId) setCaptainId(null);
    setFeedback(null);
  };

  const handleSaveLineup = async () => {
    if (!currentOverview) return;
    setSaving(true);
    setFeedback(null);
    try {
      const { data } = await api.put(`/squads/team/${currentOverview.team.id}/lineup`, {
        playingXiPlayerIds: Array.from(xiIds),
        captainPlayerId: captainId,
        viceCaptainPlayerId: viceCaptainId,
      });
      setSquads((prev) => prev.map((s) => (s.team.id === data.team.id ? data : s)));
      syncSelectionFromOverview(data);
      setFeedback({
        type: 'success',
        text: 'Playing XI, Captain (2x) & Vice-Captain (1.5x) saved and leaderboard recalculated!',
      });
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.error || 'Could not save lineup.',
      });
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-12 flex justify-center">
        <div className="w-10 h-10 border-4 border-amber-500 border-t-transparent rounded-full animate-spin" />
      </div>
    );
  }

  const xiOverseasCount = currentOverview
    ? currentOverview.players.filter((sp) => xiIds.has(sp.player.id) && sp.player.overseas).length
    : 0;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-bold text-white">Squad &amp; Playing XI Manager</h1>
          <p className="text-sm text-slate-400 mt-1">
            Select your Playing XI (max 4 overseas) and assign your{' '}
            <span className="text-amber-300 font-semibold">Captain (2.0x)</span> &amp;{' '}
            <span className="text-sky-300 font-semibold">Vice-Captain (1.5x)</span> fantasy multipliers.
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
            to={`/leaderboard/${tournamentId}`}
            className="px-4 py-2 rounded-xl bg-amber-500 hover:bg-amber-400 text-xs font-bold text-slate-950 flex items-center gap-1.5"
          >
            <Trophy className="w-3.5 h-3.5" /> Live Leaderboard
          </Link>
        </div>
      </div>

      {/* Franchise Selector Strip */}
      <div className="flex flex-wrap gap-2">
        {squads.map((s) => {
          const active = s.team.id === selectedTeamId;
          const isMine = s.team.ownerUserId === user?.id;
          return (
            <button
              key={s.team.id}
              onClick={() => handleSelectTeam(s)}
              className={`px-3 py-2 rounded-xl border text-xs font-semibold flex items-center gap-2 transition-all ${
                active
                  ? 'bg-amber-500/15 border-amber-400 text-white'
                  : 'bg-slate-900/70 border-slate-800 text-slate-300 hover:border-slate-600'
              }`}
            >
              <FranchiseBadge code={s.team.franchiseCode} size="xs" />
              <span>{s.team.franchiseCode}</span>
              <span className="text-slate-400">({s.players.length})</span>
              {isMine && <span className="text-[10px] text-amber-300 font-bold">YOU</span>}
            </button>
          );
        })}
      </div>

      {currentOverview && (
        <>
          {/* Team Summary Stats */}
          <div className="stadium-card rounded-2xl p-5 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <FranchiseBadge code={currentOverview.team.franchiseCode} size="lg" showName />
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-5 gap-3 text-center">
              <div className="px-3 py-2 rounded-xl bg-slate-950/70 border border-slate-800">
                <div className="text-[10px] uppercase text-slate-400">Purse Left</div>
                <div className="text-sm font-bold text-emerald-400 tabular-nums">
                  {formatINR(currentOverview.team.remainingPurseLakhs)}
                </div>
              </div>
              <div className="px-3 py-2 rounded-xl bg-slate-950/70 border border-slate-800">
                <div className="text-[10px] uppercase text-slate-400">Spent</div>
                <div className="text-sm font-bold text-amber-300 tabular-nums">
                  {formatINR(currentOverview.totalSpentLakhs)}
                </div>
              </div>
              <div className="px-3 py-2 rounded-xl bg-slate-950/70 border border-slate-800">
                <div className="text-[10px] uppercase text-slate-400">Playing XI</div>
                <div className="text-sm font-bold text-white">{xiIds.size} / 11</div>
              </div>
              <div className="px-3 py-2 rounded-xl bg-slate-950/70 border border-slate-800">
                <div className="text-[10px] uppercase text-slate-400">XI Overseas</div>
                <div className="text-sm font-bold text-indigo-300">{xiOverseasCount} / 4</div>
              </div>
              <div className="px-3 py-2 rounded-xl bg-slate-950/70 border border-slate-800">
                <div className="text-[10px] uppercase text-slate-400">Fantasy Pts</div>
                <div className="text-sm font-bold text-amber-400 tabular-nums">
                  {currentOverview.team.totalFantasyPoints.toFixed(1)}
                </div>
              </div>
            </div>

            {canEdit && (
              <button
                onClick={handleSaveLineup}
                disabled={saving}
                className="px-5 py-2.5 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 hover:from-amber-300 hover:to-orange-400 text-slate-950 font-bold text-sm flex items-center justify-center gap-2 shrink-0 disabled:opacity-60"
              >
                <Save className="w-4 h-4" />
                {saving ? 'Saving...' : 'Save Playing XI'}
              </button>
            )}
          </div>

          {feedback && (
            <div
              className={`p-3.5 rounded-xl border text-xs font-medium flex items-center gap-2 ${
                feedback.type === 'success'
                  ? 'bg-emerald-500/15 border-emerald-500/40 text-emerald-200'
                  : 'bg-rose-500/15 border-rose-500/40 text-rose-200'
              }`}
            >
              {feedback.type === 'success' ? (
                <CheckCircle2 className="w-4 h-4" />
              ) : (
                <AlertCircle className="w-4 h-4" />
              )}
              {feedback.text}
            </div>
          )}

          {/* Role Composition Bar */}
          <div className="flex flex-wrap items-center gap-3 text-xs text-slate-300">
            <span className="px-3 py-1 rounded-full bg-sky-500/10 border border-sky-500/30 text-sky-300">
              Batters: {currentOverview.batsmenCount}
            </span>
            <span className="px-3 py-1 rounded-full bg-purple-500/10 border border-purple-500/30 text-purple-300">
              All-Rounders: {currentOverview.allRoundersCount}
            </span>
            <span className="px-3 py-1 rounded-full bg-amber-500/10 border border-amber-500/30 text-amber-300">
              Wicket-Keepers: {currentOverview.wicketKeepersCount}
            </span>
            <span className="px-3 py-1 rounded-full bg-emerald-500/10 border border-emerald-500/30 text-emerald-300">
              Bowlers: {currentOverview.bowlersCount}
            </span>
          </div>

          {/* Squad Players Table */}
          {currentOverview.players.length === 0 ? (
            <div className="glass-panel rounded-2xl p-12 text-center text-slate-400">
              This franchise hasn&apos;t signed any players yet. Head to the Auction Room to start bidding!
            </div>
          ) : (
            <div className="glass-panel rounded-2xl overflow-hidden">
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="bg-slate-950/80 text-[11px] uppercase tracking-wider text-slate-400 border-b border-slate-800">
                    <tr>
                      <th className="px-4 py-3">XI</th>
                      <th className="px-4 py-3">Player</th>
                      <th className="px-4 py-3">Role</th>
                      <th className="px-4 py-3">Bought For</th>
                      <th className="px-4 py-3">C / VC Multiplier</th>
                      <th className="px-4 py-3 text-right">Fantasy Pts</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/70">
                    {currentOverview.players.map((sp) => {
                      const inXi = xiIds.has(sp.player.id);
                      const isCap = captainId === sp.player.id;
                      const isVc = viceCaptainId === sp.player.id;

                      return (
                        <tr
                          key={sp.id}
                          className={`transition-colors ${
                            inXi ? 'bg-amber-500/[0.04]' : 'hover:bg-slate-900/50'
                          }`}
                        >
                          <td className="px-4 py-3">
                            <input
                              type="checkbox"
                              disabled={!canEdit}
                              checked={inXi}
                              onChange={() => togglePlayingXi(sp.player.id, sp.player.overseas)}
                              className="w-4 h-4 rounded border-slate-600 bg-slate-900 text-amber-500 cursor-pointer disabled:cursor-not-allowed"
                            />
                          </td>
                          <td className="px-4 py-3">
                            <button
                              onClick={() => setModalPlayer(sp.player)}
                              className="text-left hover:text-amber-300 font-semibold text-white flex items-center gap-2"
                            >
                              {sp.player.name}
                              {sp.player.overseas && (
                                <Globe className="w-3.5 h-3.5 text-indigo-400" title="Overseas" />
                              )}
                              {sp.acquiredViaRtm && (
                                <span className="px-1.5 py-0.5 text-[10px] rounded bg-purple-500/20 text-purple-300">
                                  RTM
                                </span>
                              )}
                            </button>
                            <div className="text-[11px] text-slate-400">
                              {sp.player.nationality} • Rating {sp.player.overallRating}
                            </div>
                          </td>
                          <td className="px-4 py-3">
                            <span
                              className={`px-2.5 py-0.5 text-[11px] font-semibold rounded-full border ${getRoleBadgeClasses(
                                sp.player.role
                              )}`}
                            >
                              {sp.player.roleLabel}
                            </span>
                          </td>
                          <td className="px-4 py-3 font-display font-bold text-emerald-400 tabular-nums">
                            {formatINR(sp.purchasePriceLakhs)}
                          </td>
                          <td className="px-4 py-3">
                            <div className="flex items-center gap-2">
                              <button
                                type="button"
                                disabled={!canEdit || !inXi}
                                onClick={() => assignCaptain(sp.player.id)}
                                className={`px-2.5 py-1 rounded-lg text-xs font-bold flex items-center gap-1 border transition-colors ${
                                  isCap
                                    ? 'bg-amber-500 text-slate-950 border-amber-400'
                                    : 'bg-slate-900 text-slate-400 border-slate-700 hover:text-amber-300 disabled:opacity-35'
                                }`}
                              >
                                <Crown className="w-3.5 h-3.5" /> C (2x)
                              </button>
                              <button
                                type="button"
                                disabled={!canEdit || !inXi}
                                onClick={() => assignViceCaptain(sp.player.id)}
                                className={`px-2.5 py-1 rounded-lg text-xs font-bold flex items-center gap-1 border transition-colors ${
                                  isVc
                                    ? 'bg-sky-500 text-slate-950 border-sky-400'
                                    : 'bg-slate-900 text-slate-400 border-slate-700 hover:text-sky-300 disabled:opacity-35'
                                }`}
                              >
                                <Star className="w-3.5 h-3.5" /> VC (1.5x)
                              </button>
                            </div>
                          </td>
                          <td className="px-4 py-3 text-right font-display font-bold text-amber-300 tabular-nums">
                            {sp.totalFantasyPoints.toFixed(1)}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}

      <PlayerCardModal player={modalPlayer} onClose={() => setModalPlayer(null)} />
    </div>
  );
}
