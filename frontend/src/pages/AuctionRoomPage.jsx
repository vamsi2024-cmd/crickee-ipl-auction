import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  Gavel,
  Play,
  Pause,
  FastForward,
  Sparkles,
  Wifi,
  WifiOff,
  Bot,
  Globe,
  Flame,
  Trophy,
  Users,
  Shield,
  CheckCircle2,
  XCircle,
  Zap,
  Copy,
  Check,
  Info,
} from 'lucide-react';
import api from '../api/client';
import { createStompClient } from '../api/websocket';
import { useAuth } from '../context/AuthContext';
import FranchiseBadge from '../components/FranchiseBadge';
import CountdownRing from '../components/CountdownRing';
import SoldOverlay from '../components/SoldOverlay';
import PlayerCardModal from '../components/PlayerCardModal';
import {
  formatINR,
  getIncrementSlab,
  getInitials,
  getRoleBadgeClasses,
} from '../utils/formatters';
import { soundFx } from '../utils/soundEffects';

export default function AuctionRoomPage() {
  const { tournamentId } = useParams();
  const { user } = useAuth();

  const [state, setState] = useState(null);
  const [loading, setLoading] = useState(true);
  const [connected, setConnected] = useState(false);
  const [toast, setToast] = useState(null);
  const [overlayBanner, setOverlayBanner] = useState(null);
  const [activityLog, setActivityLog] = useState([]);
  const [activeTab, setActiveTab] = useState('upcoming');
  const [modalPlayer, setModalPlayer] = useState(null);
  const [biddingBusy, setBiddingBusy] = useState(false);
  const [copiedCode, setCopiedCode] = useState(false);

  const stompRef = useRef(null);
  const overlayTimerRef = useRef(null);

  const showToast = useCallback((message, tone = 'info') => {
    setToast({ message, tone });
    setTimeout(() => {
      setToast((prev) => (prev?.message === message ? null : prev));
    }, 3500);
  }, []);

  const pushLog = useCallback((text, type = 'INFO') => {
    setActivityLog((prev) => [
      { id: `${Date.now()}-${Math.random()}`, text, type, time: new Date().toLocaleTimeString() },
      ...prev.slice(0, 29),
    ]);
  }, []);

  const fetchState = useCallback(async () => {
    try {
      const { data } = await api.get(`/auctions/${tournamentId}/state`);
      setState(data);
    } catch (err) {
      showToast(err.response?.data?.error || 'Failed to load auction room', 'error');
    } finally {
      setLoading(false);
    }
  }, [tournamentId, showToast]);

  const triggerOverlay = useCallback((banner) => {
    setOverlayBanner(banner);
    if (overlayTimerRef.current) clearTimeout(overlayTimerRef.current);
    overlayTimerRef.current = setTimeout(() => setOverlayBanner(null), 2600);
  }, []);

  // Connect STOMP WebSocket
  useEffect(() => {
    fetchState();

    const client = createStompClient({
      onConnect: (stomp) => {
        setConnected(true);

        stomp.subscribe(`/topic/auction/${tournamentId}`, (msg) => {
          const event = JSON.parse(msg.body);

          if (event.eventType === 'TIMER_TICK') {
            if (event.remainingSeconds > 0 && event.remainingSeconds <= 5) {
              soundFx.playTick(true);
            } else if (event.remainingSeconds > 5 && event.remainingSeconds <= 10) {
              soundFx.playTick(false);
            }
            setState((prev) =>
              prev
                ? {
                    ...prev,
                    remainingSeconds: event.remainingSeconds,
                    totalTimerSeconds: event.totalTimerSeconds || prev.totalTimerSeconds,
                    timerPhase: event.timerPhase || prev.timerPhase,
                  }
                : prev
            );
            return;
          }

          if (event.message) {
            pushLog(event.message, event.eventType);
          }

          if (event.eventType === 'BID_PLACED') {
            soundFx.playBid();
            setState((prev) => {
              if (!prev) return prev;
              const updatedBids = event.latestBid
                ? [event.latestBid, ...(prev.currentLotBids || []).filter((b) => b.id !== event.latestBid.id)]
                : prev.currentLotBids;
              return {
                ...prev,
                currentLot: event.currentLot || prev.currentLot,
                remainingSeconds: event.remainingSeconds ?? prev.remainingSeconds,
                totalTimerSeconds: event.totalTimerSeconds ?? prev.totalTimerSeconds,
                timerPhase: event.timerPhase || 'BIDDING',
                currentLotBids: updatedBids,
                tournament: event.teams
                  ? { ...prev.tournament, teams: event.teams }
                  : prev.tournament,
              };
            });
            return;
          }

          if (event.eventType === 'RTM_OFFERED') {
            soundFx.playRtmFanfare();
            fetchState();
            return;
          }

          if (event.eventType === 'LOT_SOLD' || event.eventType === 'LOT_SOLD_RTM') {
            if (event.eventType === 'LOT_SOLD_RTM') {
              soundFx.playRtmFanfare();
            } else {
              soundFx.playGavelSold();
            }
            if (event.currentLot) {
              triggerOverlay({
                type: event.eventType,
                playerName: event.currentLot.player.name,
                teamCode: event.currentLot.highestBidderTeam?.franchiseCode,
                priceLakhs: event.currentLot.currentBidLakhs,
              });
            }
            fetchState();
            return;
          }

          if (event.eventType === 'LOT_UNSOLD') {
            soundFx.playUnsold();
            if (event.currentLot) {
              triggerOverlay({
                type: 'LOT_UNSOLD',
                playerName: event.currentLot.player.name,
              });
            }
            fetchState();
            return;
          }

          // LOT_STARTED, AUCTION_PAUSED, AUCTION_RESUMED, AUCTION_COMPLETED
          fetchState();
        });

        stomp.subscribe('/user/queue/errors', (msg) => {
          const payload = JSON.parse(msg.body);
          if (payload?.error) {
            showToast(payload.error, 'error');
          }
        });
      },
      onDisconnect: () => setConnected(false),
      onError: () => setConnected(false),
    });

    stompRef.current = client;
    return () => {
      if (overlayTimerRef.current) clearTimeout(overlayTimerRef.current);
      client.deactivate();
    };
  }, [tournamentId, fetchState, pushLog, showToast, triggerOverlay]);

  if (loading || !state) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-12 flex items-center justify-center">
        <div className="w-10 h-10 border-4 border-amber-500 border-t-transparent rounded-full animate-spin" />
      </div>
    );
  }

  const { tournament, currentLot, remainingSeconds, totalTimerSeconds, timerPhase } = state;
  const myTeam = tournament.teams.find((t) => t.ownerUserId === user?.id);
  const isHostOrAdmin = tournament.hostUserId === user?.id || user?.role === 'ADMIN';
  const isLive = tournament.status === 'LIVE' || tournament.status === 'ACCELERATED_ROUND';
  const isAlreadyLeading = myTeam && currentLot?.highestBidderTeam?.id === myTeam.id;
  const isMyRtmTurn =
    currentLot?.status === 'RTM_PENDING' && myTeam && currentLot?.rtmEligibleTeam?.id === myTeam.id;

  const incrementSlab = currentLot
    ? currentLot.currentBidLakhs > 0
      ? getIncrementSlab(currentLot.currentBidLakhs)
      : 0
    : 0;

  const handlePlaceBid = async (customAmount = null) => {
    if (!currentLot || !myTeam) return;
    const amountLakhs = customAmount ?? currentLot.nextMinimumBidLakhs;

    setBiddingBusy(true);
    try {
      // Use low-latency STOMP when connected, fallback to REST
      if (stompRef.current?.connected) {
        stompRef.current.publish({
          destination: `/app/auction/${tournamentId}/bid`,
          body: JSON.stringify({ lotId: currentLot.id, amountLakhs }),
        });
      } else {
        await api.post(`/auctions/${tournamentId}/bid`, { lotId: currentLot.id, amountLakhs });
      }
    } catch (err) {
      showToast(err.response?.data?.error || 'Bid rejected', 'error');
    } finally {
      setTimeout(() => setBiddingBusy(false), 250);
    }
  };

  const handleRtmDecision = async (useRtm) => {
    if (!currentLot) return;
    try {
      await api.post(`/auctions/${tournamentId}/rtm`, {
        lotId: currentLot.id,
        useRtm,
      });
    } catch (err) {
      showToast(err.response?.data?.error || 'RTM action failed', 'error');
    }
  };

  const auctionAction = async (endpoint, successMsg) => {
    try {
      const { data } = await api.post(`/auctions/${tournamentId}/${endpoint}`);
      setState(data);
      if (successMsg) showToast(successMsg, 'success');
    } catch (err) {
      showToast(err.response?.data?.error || 'Action failed', 'error');
    }
  };

  const handleAddBot = async () => {
    try {
      await api.post(`/tournaments/${tournamentId}/bots`, { count: 1 });
      await fetchState();
      showToast('Added 1 AI rival franchise to the auction table!', 'success');
    } catch (err) {
      showToast(err.response?.data?.error || 'Could not add bot', 'error');
    }
  };

  const copyRoomCode = () => {
    navigator.clipboard?.writeText(tournament.roomCode);
    setCopiedCode(true);
    setTimeout(() => setCopiedCode(false), 1800);
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-5 space-y-5">
      <SoldOverlay banner={overlayBanner} />

      {/* Toast Notification */}
      {toast && (
        <div
          className={`fixed bottom-5 right-5 z-50 px-4 py-3 rounded-xl border text-sm font-medium shadow-2xl ${
            toast.tone === 'error'
              ? 'bg-rose-950/95 border-rose-500/50 text-rose-200'
              : toast.tone === 'success'
              ? 'bg-emerald-950/95 border-emerald-500/50 text-emerald-200'
              : 'bg-slate-900/95 border-amber-500/40 text-amber-200'
          }`}
        >
          {toast.message}
        </div>
      )}

      {/* Room Header & Controls */}
      <div className="glass-panel rounded-2xl p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div className="flex flex-wrap items-center gap-3">
          <div>
            <div className="flex items-center gap-2.5 flex-wrap">
              <h1 className="font-display text-xl sm:text-2xl font-bold text-white">{tournament.name}</h1>
              <span
                className={`px-2.5 py-0.5 text-[11px] font-bold uppercase rounded-full border ${
                  isLive
                    ? 'bg-emerald-500/15 text-emerald-300 border-emerald-500/35 animate-pulse'
                    : tournament.status === 'PAUSED'
                    ? 'bg-amber-500/15 text-amber-300 border-amber-500/35'
                    : 'bg-sky-500/15 text-sky-300 border-sky-500/35'
                }`}
              >
                {tournament.status.replace('_', ' ')}
              </span>
              <span
                className={`inline-flex items-center gap-1 text-[11px] font-semibold px-2 py-0.5 rounded-full ${
                  connected ? 'bg-emerald-500/10 text-emerald-400' : 'bg-rose-500/10 text-rose-400'
                }`}
              >
                {connected ? <Wifi className="w-3 h-3" /> : <WifiOff className="w-3 h-3" />}
                {connected ? 'STOMP Live' : 'Reconnecting'}
              </span>
            </div>

            <div className="mt-1 flex flex-wrap items-center gap-3 text-xs text-slate-400">
              <button
                onClick={copyRoomCode}
                className="inline-flex items-center gap-1 font-mono text-amber-300 hover:text-amber-200"
              >
                Room: <strong>{tournament.roomCode}</strong>
                {copiedCode ? <Check className="w-3 h-3 text-emerald-400" /> : <Copy className="w-3 h-3" />}
              </button>
              <span>•</span>
              <span>
                Progress: <strong className="text-slate-200">{state.completedLots}/{state.totalLots}</strong> lots
              </span>
              <span>•</span>
              <span>
                Unsold: <strong className="text-rose-300">{state.unsoldCount}</strong>
              </span>
              {myTeam && (
                <>
                  <span>•</span>
                  <span className="inline-flex items-center gap-1.5">
                    Your Franchise: <FranchiseBadge code={myTeam.franchiseCode} size="xs" />
                    <strong className="text-emerald-400 tabular-nums">
                      {formatINR(myTeam.remainingPurseLakhs)}
                    </strong>
                  </span>
                </>
              )}
            </div>
          </div>
        </div>

        {/* Navigation + Auctioneer Controls */}
        <div className="flex flex-wrap items-center gap-2">
          {isHostOrAdmin && tournament.status === 'LOBBY' && (
            <>
              {tournament.teams.length < tournament.maxTeams && (
                <button
                  onClick={handleAddBot}
                  className="px-3 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-sky-300 flex items-center gap-1.5 border border-sky-500/30"
                >
                  <Bot className="w-3.5 h-3.5" /> +1 AI Bot
                </button>
              )}
              <button
                onClick={() => auctionAction('start', 'Auction is LIVE! Let the bidding begin!')}
                className="px-4 py-2 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs flex items-center gap-1.5 shadow-lg shadow-emerald-500/20"
              >
                <Play className="w-3.5 h-3.5 fill-current" /> Start Live Auction
              </button>
            </>
          )}

          {isHostOrAdmin && tournament.status === 'PAUSED' && (
            <button
              onClick={() => auctionAction('start', 'Auction resumed!')}
              className="px-4 py-2 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-xs flex items-center gap-1.5"
            >
              <Play className="w-3.5 h-3.5 fill-current" /> Resume
            </button>
          )}

          {isHostOrAdmin && isLive && (
            <>
              <button
                onClick={() => auctionAction('pause', 'Auction paused')}
                className="px-3 py-2 rounded-xl bg-amber-500/15 hover:bg-amber-500/25 border border-amber-500/35 text-amber-300 font-semibold text-xs flex items-center gap-1.5"
              >
                <Pause className="w-3.5 h-3.5" /> Pause
              </button>
              <button
                onClick={() => auctionAction('resolve-now')}
                title="Drop the gavel immediately on the current player"
                className="px-3 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-slate-200 font-semibold text-xs flex items-center gap-1.5"
              >
                <FastForward className="w-3.5 h-3.5 text-amber-400" /> Hammer Now
              </button>
            </>
          )}

          {isHostOrAdmin && state.unsoldCount > 0 && (
            <button
              onClick={() => auctionAction('accelerated', 'Accelerated Unsold Round started (25% off base price)!')}
              className="px-3 py-2 rounded-xl bg-purple-500/15 hover:bg-purple-500/25 border border-purple-500/35 text-purple-300 font-semibold text-xs flex items-center gap-1.5"
            >
              <Zap className="w-3.5 h-3.5" /> Accelerated Round ({state.unsoldCount})
            </button>
          )}

          {isHostOrAdmin && tournament.status !== 'COMPLETED' && tournament.status !== 'LOBBY' && (
            <button
              onClick={() => auctionAction('complete', 'Auction concluded!')}
              className="px-3 py-2 rounded-xl bg-rose-500/15 hover:bg-rose-500/25 border border-rose-500/35 text-rose-300 font-semibold text-xs"
            >
              End Auction
            </button>
          )}

          <Link
            to={`/squads/${tournamentId}`}
            className="px-3 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-white flex items-center gap-1.5"
          >
            <Users className="w-3.5 h-3.5 text-sky-400" /> Squads
          </Link>
          <Link
            to={`/leaderboard/${tournamentId}`}
            className="px-3 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-amber-300 flex items-center gap-1.5"
          >
            <Trophy className="w-3.5 h-3.5" /> Leaderboard
          </Link>
        </div>
      </div>

      {/* Main 3-Column Auction Floor */}
      <div className="grid lg:grid-cols-12 gap-5">
        {/* LEFT + CENTER: Live Player Spotlight & Bidding Console */}
        <div className="lg:col-span-8 space-y-5">
          {currentLot ? (
            <div className="stadium-card rounded-3xl p-5 sm:p-7 relative overflow-hidden">
              {/* Top Strip */}
              <div className="flex flex-wrap items-center justify-between gap-2 mb-5">
                <div className="flex items-center gap-2 flex-wrap">
                  <span className="px-3 py-1 rounded-full bg-amber-500/15 border border-amber-500/35 text-amber-300 text-xs font-bold uppercase tracking-wider">
                    Lot #{currentLot.lotOrder} • {currentLot.player.setLabel}
                  </span>
                  {currentLot.acceleratedLot && (
                    <span className="px-2.5 py-1 rounded-full bg-purple-500/20 border border-purple-500/40 text-purple-300 text-xs font-bold">
                      ⚡ Accelerated Round
                    </span>
                  )}
                  <span
                    className={`px-2.5 py-1 rounded-full text-xs font-semibold border ${getRoleBadgeClasses(
                      currentLot.player.role
                    )}`}
                  >
                    {currentLot.player.roleLabel}
                  </span>
                  {currentLot.player.overseas && (
                    <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-indigo-500/20 border border-indigo-500/35 text-indigo-300 text-xs font-semibold">
                      <Globe className="w-3 h-3" /> Overseas
                    </span>
                  )}
                </div>

                <button
                  onClick={() => setModalPlayer(currentLot.player)}
                  className="inline-flex items-center gap-1 text-xs text-slate-300 hover:text-amber-300 font-medium"
                >
                  <Info className="w-3.5 h-3.5" /> Full Profile
                </button>
              </div>

              {/* Player Info + Countdown Timer */}
              <div className="flex flex-col sm:flex-row items-center sm:items-start justify-between gap-6">
                <div className="flex items-center gap-4 text-center sm:text-left">
                  <div className="w-24 h-24 rounded-3xl bg-gradient-to-br from-amber-400/25 via-slate-800 to-sky-500/25 border-2 border-amber-400/40 flex flex-col items-center justify-center shrink-0 shadow-xl">
                    <span className="font-display text-3xl font-extrabold text-amber-300">
                      {getInitials(currentLot.player.name)}
                    </span>
                    <span className="inline-flex items-center gap-0.5 text-[11px] font-bold text-emerald-400 mt-0.5">
                      <Flame className="w-3 h-3" /> {currentLot.player.overallRating}
                    </span>
                  </div>

                  <div>
                    <h2 className="font-display text-2xl sm:text-4xl font-extrabold text-white tracking-tight">
                      {currentLot.player.name}
                    </h2>
                    <p className="text-sm text-slate-400 mt-1">
                      {currentLot.player.nationality} • Age {currentLot.player.age} •{' '}
                      {currentLot.player.battingStyle}
                    </p>
                    <div className="mt-2.5 flex flex-wrap items-center justify-center sm:justify-start gap-2 text-xs">
                      <span className="px-2.5 py-1 rounded-lg bg-slate-950/80 border border-slate-800 text-slate-300">
                        Base: <strong className="text-amber-400 tabular-nums">{formatINR(currentLot.basePriceLakhs)}</strong>
                      </span>
                      {currentLot.player.previousFranchise && (
                        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-slate-950/80 border border-slate-800 text-slate-300">
                          RTM Team: <FranchiseBadge code={currentLot.player.previousFranchise} size="xs" />
                        </span>
                      )}
                    </div>
                  </div>
                </div>

                <div className="shrink-0">
                  <CountdownRing
                    remainingSeconds={remainingSeconds}
                    totalSeconds={totalTimerSeconds}
                    phase={timerPhase}
                  />
                </div>
              </div>

              {/* Quick Career Stats */}
              <div className="mt-6 grid grid-cols-3 sm:grid-cols-6 gap-2.5 text-center">
                {[
                  ['Matches', currentLot.player.matchesPlayed],
                  ['Runs', currentLot.player.totalRuns.toLocaleString()],
                  ['Avg', currentLot.player.battingAverage?.toFixed(1)],
                  ['SR', currentLot.player.strikeRate?.toFixed(1)],
                  ['Wickets', currentLot.player.totalWickets],
                  ['Econ', currentLot.player.economyRate > 0 ? currentLot.player.economyRate.toFixed(2) : '-'],
                ].map(([label, val]) => (
                  <div key={label} className="rounded-xl bg-slate-950/75 border border-slate-800/80 py-2 px-1">
                    <div className="text-[10px] uppercase tracking-wider text-slate-400">{label}</div>
                    <div className="text-sm font-bold text-white tabular-nums mt-0.5">{val}</div>
                  </div>
                ))}
              </div>

              {/* Current Bid Banner */}
              <div className="mt-6 rounded-2xl bg-slate-950/90 border border-slate-800 p-4 sm:p-5 flex flex-col sm:flex-row items-center justify-between gap-4">
                <div>
                  <div className="text-xs font-semibold uppercase tracking-widest text-slate-400">
                    {currentLot.currentBidLakhs > 0 ? 'Current Highest Bid' : 'Opening Bid Waiting'}
                  </div>
                  <div className="mt-1 font-display text-3xl sm:text-4xl font-extrabold text-amber-400 tabular-nums">
                    {currentLot.currentBidLakhs > 0
                      ? formatINR(currentLot.currentBidLakhs)
                      : formatINR(currentLot.basePriceLakhs)}
                  </div>
                </div>

                <div className="text-center sm:text-right">
                  <div className="text-xs uppercase tracking-wider text-slate-400 mb-1.5">
                    {currentLot.highestBidderTeam ? 'Leading Franchise' : 'No Bids Yet'}
                  </div>
                  {currentLot.highestBidderTeam ? (
                    <div className="inline-flex items-center gap-2">
                      <FranchiseBadge
                        code={currentLot.highestBidderTeam.franchiseCode}
                        size="lg"
                        showName
                      />
                      {currentLot.highestBidderTeam.aiBot && (
                        <span className="px-2 py-0.5 text-[10px] rounded bg-slate-800 text-slate-400">
                          AI
                        </span>
                      )}
                    </div>
                  ) : (
                    <span className="text-sm text-slate-500 italic">Raise your paddle to open!</span>
                  )}
                </div>
              </div>

              {/* RTM Decision Banner */}
              {currentLot.status === 'RTM_PENDING' && (
                <div className="mt-5 rounded-2xl bg-purple-950/60 border-2 border-purple-500/60 p-5 space-y-3">
                  <div className="flex items-center justify-between gap-3 flex-wrap">
                    <div className="flex items-center gap-2.5">
                      <Sparkles className="w-6 h-6 text-purple-300" />
                      <div>
                        <div className="font-display text-lg font-bold text-purple-200">
                          RIGHT TO MATCH (RTM) ACTIVE!
                        </div>
                        <p className="text-xs text-purple-200/80">
                          {currentLot.rtmEligibleTeam?.teamName} can match{' '}
                          <strong>{formatINR(currentLot.currentBidLakhs)}</strong> to reclaim{' '}
                          {currentLot.player.name}.
                        </p>
                      </div>
                    </div>
                    <FranchiseBadge code={currentLot.rtmEligibleTeam?.franchiseCode} size="md" />
                  </div>

                  {isMyRtmTurn ? (
                    <div className="grid sm:grid-cols-2 gap-3 pt-1">
                      <button
                        onClick={() => handleRtmDecision(true)}
                        className="py-3 px-4 rounded-xl bg-purple-500 hover:bg-purple-400 text-white font-bold text-sm flex items-center justify-center gap-2 shadow-lg shadow-purple-500/30"
                      >
                        <CheckCircle2 className="w-4 h-4" />
                        USE RTM CARD ({formatINR(currentLot.currentBidLakhs)})
                      </button>
                      <button
                        onClick={() => handleRtmDecision(false)}
                        className="py-3 px-4 rounded-xl bg-slate-800 hover:bg-slate-700 text-slate-200 font-semibold text-sm flex items-center justify-center gap-2"
                      >
                        <XCircle className="w-4 h-4 text-rose-400" />
                        Decline RTM
                      </button>
                    </div>
                  ) : (
                    <div className="text-xs text-purple-300 italic">
                      Waiting for {currentLot.rtmEligibleTeam?.teamName} to decide...
                    </div>
                  )}
                </div>
              )}

              {/* Bidding Action Deck */}
              {currentLot.status === 'LIVE' && (
                <div className="mt-5">
                  {myTeam ? (
                    <div className="space-y-3">
                      <div className="grid sm:grid-cols-4 gap-3">
                        <button
                          disabled={!isLive || isAlreadyLeading || biddingBusy}
                          onClick={() => handlePlaceBid(currentLot.nextMinimumBidLakhs)}
                          className={`sm:col-span-2 py-4 px-5 rounded-2xl font-display font-extrabold text-lg flex items-center justify-center gap-2.5 transition-all shadow-xl ${
                            isAlreadyLeading
                              ? 'bg-emerald-500/20 border-2 border-emerald-500/50 text-emerald-300 cursor-default'
                              : 'bg-gradient-to-r from-amber-400 via-amber-500 to-orange-500 hover:from-amber-300 hover:to-orange-400 text-slate-950 shadow-amber-500/25 active:scale-[0.98] disabled:opacity-50'
                          }`}
                        >
                          <Gavel className="w-5 h-5" />
                          {isAlreadyLeading ? (
                            'YOU LEAD THE BID!'
                          ) : (
                            <span className="tabular-nums">
                              BID {formatINR(currentLot.nextMinimumBidLakhs)}
                              {incrementSlab > 0 && (
                                <span className="ml-1.5 text-xs font-bold opacity-80">
                                  (+{formatINR(incrementSlab)})
                                </span>
                              )}
                            </span>
                          )}
                        </button>

                        <button
                          disabled={!isLive || isAlreadyLeading || biddingBusy}
                          onClick={() => handlePlaceBid(currentLot.nextMinimumBidLakhs + 50)}
                          className="py-3.5 px-4 rounded-2xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-white font-bold text-sm disabled:opacity-40 transition-colors tabular-nums"
                        >
                          Jump +₹50 L
                          <div className="text-[11px] font-normal text-amber-300">
                            {formatINR(currentLot.nextMinimumBidLakhs + 50)}
                          </div>
                        </button>

                        <button
                          disabled={!isLive || isAlreadyLeading || biddingBusy}
                          onClick={() => handlePlaceBid(currentLot.nextMinimumBidLakhs + 100)}
                          className="py-3.5 px-4 rounded-2xl bg-slate-800 hover:bg-slate-700 border border-slate-700 text-white font-bold text-sm disabled:opacity-40 transition-colors tabular-nums"
                        >
                          Power +₹1 Cr
                          <div className="text-[11px] font-normal text-amber-300">
                            {formatINR(currentLot.nextMinimumBidLakhs + 100)}
                          </div>
                        </button>
                      </div>

                      <div className="flex flex-wrap items-center justify-between text-[11px] text-slate-400 px-1">
                        <span>
                          IPL Slabs: &lt;1Cr (+5L) • 1–2Cr (+10L) • 2–5Cr (+20L) • 5Cr+ (+25L)
                        </span>
                        <span>
                          Your Purse: <strong className="text-emerald-400">{formatINR(myTeam.remainingPurseLakhs)}</strong> •
                          Squad {myTeam.squadCount}/{tournament.maxSquadSize} •
                          Overseas {myTeam.overseasCount}/{tournament.maxOverseasPlayers} •
                          RTM: <strong className="text-purple-300">{myTeam.rtmCardsRemaining}</strong>
                        </span>
                      </div>
                    </div>
                  ) : (
                    <div className="p-4 rounded-2xl bg-slate-950/70 border border-slate-800 text-center text-sm text-slate-400">
                      You are spectating this auction room. Join a franchise from the Lobby before an auction begins to place bids.
                    </div>
                  )}
                </div>
              )}
            </div>
          ) : (
            <div className="stadium-card rounded-3xl p-10 text-center space-y-4">
              <Gavel className="w-12 h-12 text-amber-400 mx-auto" />
              <h2 className="font-display text-2xl font-bold text-white">
                {tournament.status === 'LOBBY'
                  ? 'Auction Room Ready in Lobby'
                  : tournament.status === 'COMPLETED'
                  ? 'Auction Completed!'
                  : 'Preparing Next Player Lot...'}
              </h2>
              <p className="text-sm text-slate-400 max-w-md mx-auto">
                {tournament.status === 'LOBBY'
                  ? `Share Room Code ${tournament.roomCode} with friends or click "Start Live Auction" to bring the Marquee Set onto the podium!`
                  : tournament.status === 'COMPLETED'
                  ? 'All squads are locked! Set your Playing XI, Captain (2x) & Vice-Captain (1.5x) and simulate live matches in the Leaderboard.'
                  : 'Next player will enter momentarily.'}
              </p>
              {tournament.status === 'COMPLETED' && (
                <div className="flex justify-center gap-3 pt-2">
                  <Link
                    to={`/squads/${tournamentId}`}
                    className="px-5 py-2.5 rounded-xl bg-amber-500 text-slate-950 font-bold text-sm"
                  >
                    Manage Playing XI &amp; C/VC
                  </Link>
                  <Link
                    to={`/leaderboard/${tournamentId}`}
                    className="px-5 py-2.5 rounded-xl bg-slate-800 text-white font-semibold text-sm border border-slate-700"
                  >
                    Open Match Center &amp; Leaderboard
                  </Link>
                </div>
              )}
            </div>
          )}

          {/* Bottom Lots Explorer Tabs */}
          <div className="glass-panel rounded-2xl p-4 sm:p-5">
            <div className="flex items-center gap-2 border-b border-slate-800 pb-3 mb-4">
              {[
                ['upcoming', `Upcoming Queue (${state.upcomingLots.length})`],
                ['sold', `Sold Players (${state.soldLots.length})`],
                ['unsold', `Unsold Pool (${state.unsoldLots.length})`],
              ].map(([key, label]) => (
                <button
                  key={key}
                  onClick={() => setActiveTab(key)}
                  className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-colors ${
                    activeTab === key
                      ? 'bg-amber-500/20 text-amber-300 border border-amber-500/35'
                      : 'text-slate-400 hover:text-white'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>

            <div className="max-h-72 overflow-y-auto space-y-2 pr-1">
              {activeTab === 'upcoming' &&
                state.upcomingLots.map((lot) => (
                  <div
                    key={lot.id}
                    onClick={() => setModalPlayer(lot.player)}
                    className="cursor-pointer flex items-center justify-between p-2.5 rounded-xl bg-slate-950/60 hover:bg-slate-900 border border-slate-800/80 text-xs"
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <span className="font-mono text-slate-500 w-7">#{lot.lotOrder}</span>
                      <span className="font-semibold text-white truncate">{lot.player.name}</span>
                      <span className={`px-2 py-0.5 text-[10px] rounded-full border ${getRoleBadgeClasses(lot.player.role)}`}>
                        {lot.player.roleLabel}
                      </span>
                      <span className="hidden sm:inline text-slate-500">{lot.player.setLabel}</span>
                    </div>
                    <span className="font-bold text-amber-400 tabular-nums shrink-0">
                      Base {formatINR(lot.basePriceLakhs)}
                    </span>
                  </div>
                ))}

              {activeTab === 'sold' &&
                (state.soldLots.length === 0 ? (
                  <p className="text-xs text-slate-500 py-6 text-center">No players sold yet.</p>
                ) : (
                  [...state.soldLots].reverse().map((lot) => (
                    <div
                      key={lot.id}
                      onClick={() => setModalPlayer(lot.player)}
                      className="cursor-pointer flex items-center justify-between p-2.5 rounded-xl bg-slate-950/60 hover:bg-slate-900 border border-slate-800/80 text-xs"
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        <FranchiseBadge code={lot.highestBidderTeam?.franchiseCode} size="xs" />
                        <span className="font-semibold text-white truncate">{lot.player.name}</span>
                        {lot.soldViaRtm && (
                          <span className="px-1.5 py-0.5 text-[10px] rounded bg-purple-500/20 text-purple-300 font-bold">
                            RTM
                          </span>
                        )}
                      </div>
                      <span className="font-bold text-emerald-400 tabular-nums">
                        {formatINR(lot.currentBidLakhs)}
                      </span>
                    </div>
                  ))
                ))}

              {activeTab === 'unsold' &&
                (state.unsoldLots.length === 0 ? (
                  <p className="text-xs text-slate-500 py-6 text-center">No unsold players yet.</p>
                ) : (
                  state.unsoldLots.map((lot) => (
                    <div
                      key={lot.id}
                      onClick={() => setModalPlayer(lot.player)}
                      className="cursor-pointer flex items-center justify-between p-2.5 rounded-xl bg-slate-950/60 hover:bg-slate-900 border border-slate-800/80 text-xs"
                    >
                      <div className="flex items-center gap-2">
                        <span className="font-semibold text-slate-200">{lot.player.name}</span>
                        <span className="text-slate-500">{lot.player.roleLabel}</span>
                      </div>
                      <span className="text-rose-400 font-semibold">UNSOLD (Base {formatINR(lot.basePriceLakhs)})</span>
                    </div>
                  ))
                ))}
            </div>
          </div>
        </div>

        {/* RIGHT SIDEBAR: Live Bid Feed + Franchise Purse Tracker */}
        <div className="lg:col-span-4 space-y-5">
          {/* Live Bid History for Current Lot */}
          <div className="glass-panel rounded-2xl p-4">
            <div className="flex items-center justify-between mb-3">
              <h3 className="font-display text-sm font-bold text-white flex items-center gap-1.5">
                <Gavel className="w-4 h-4 text-amber-400" /> Live Bid Feed
              </h3>
              <span className="text-[11px] text-slate-400">
                {state.currentLotBids?.length || 0} bids on lot
              </span>
            </div>

            <div className="space-y-2 max-h-56 overflow-y-auto pr-1">
              {state.currentLotBids?.length > 0 ? (
                state.currentLotBids.map((bid, idx) => (
                  <div
                    key={bid.id}
                    className={`flex items-center justify-between p-2.5 rounded-xl border text-xs ${
                      idx === 0
                        ? 'bg-amber-500/15 border-amber-500/40'
                        : 'bg-slate-950/60 border-slate-800/80'
                    }`}
                  >
                    <div className="flex items-center gap-2 min-w-0">
                      <FranchiseBadge code={bid.franchiseCode} size="xs" />
                      <span className="font-medium text-slate-200 truncate">
                        {bid.teamName}
                      </span>
                      {bid.aiBot && <Bot className="w-3 h-3 text-slate-500 shrink-0" />}
                    </div>
                    <span className="font-display font-bold text-amber-300 tabular-nums shrink-0">
                      {formatINR(bid.amountLakhs)}
                    </span>
                  </div>
                ))
              ) : (
                <div className="text-xs text-slate-500 text-center py-6">
                  Waiting for opening bid...
                </div>
              )}
            </div>

            {activityLog.length > 0 && (
              <div className="mt-3 pt-3 border-t border-slate-800/80">
                <div className="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1.5">
                  Auction Ticker
                </div>
                <div className="space-y-1 max-h-24 overflow-y-auto text-[11px] text-slate-400">
                  {activityLog.slice(0, 6).map((item) => (
                    <div key={item.id} className="truncate">
                      <span className="text-slate-600 mr-1.5">{item.time}</span>
                      {item.text}
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>

          {/* Franchise Purse & Squad Tracker */}
          <div className="glass-panel rounded-2xl p-4">
            <div className="flex items-center justify-between mb-3">
              <h3 className="font-display text-sm font-bold text-white flex items-center gap-1.5">
                <Shield className="w-4 h-4 text-sky-400" /> Franchise Purse Board
              </h3>
              <span className="text-[11px] text-slate-400">
                {tournament.teams.length} Teams
              </span>
            </div>

            <div className="space-y-2.5 max-h-[420px] overflow-y-auto pr-1">
              {tournament.teams.map((tm) => {
                const isMine = tm.ownerUserId === user?.id;
                const spentPct = Math.min(
                  100,
                  Math.round(((tournament.budgetPurseLakhs - tm.remainingPurseLakhs) / tournament.budgetPurseLakhs) * 100)
                );

                return (
                  <Link
                    key={tm.id}
                    to={`/squads/${tournamentId}?teamId=${tm.id}`}
                    className={`block p-3 rounded-xl border transition-colors ${
                      isMine
                        ? 'bg-amber-500/10 border-amber-500/40'
                        : 'bg-slate-950/60 border-slate-800/80 hover:border-slate-700'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2 min-w-0">
                        <FranchiseBadge code={tm.franchiseCode} size="xs" />
                        <span className="text-xs font-bold text-white truncate">
                          {tm.teamName}
                        </span>
                        {tm.aiBot && <Bot className="w-3 h-3 text-slate-500 shrink-0" />}
                        {isMine && (
                          <span className="text-[10px] font-bold text-amber-300 bg-amber-500/15 px-1.5 rounded">
                            YOU
                          </span>
                        )}
                      </div>
                      <span className="font-display font-bold text-sm text-emerald-400 tabular-nums shrink-0">
                        {formatINR(tm.remainingPurseLakhs)}
                      </span>
                    </div>

                    <div className="mt-2 h-1.5 rounded-full bg-slate-800 overflow-hidden">
                      <div
                        className="h-full bg-gradient-to-r from-amber-400 to-orange-500 rounded-full transition-all"
                        style={{ width: `${100 - spentPct}%` }}
                      />
                    </div>

                    <div className="mt-2 flex items-center justify-between text-[11px] text-slate-400">
                      <span>
                        Squad: <strong className="text-slate-200">{tm.squadCount}/{tournament.maxSquadSize}</strong>
                      </span>
                      <span>
                        OS: <strong className="text-indigo-300">{tm.overseasCount}/{tournament.maxOverseasPlayers}</strong>
                      </span>
                      <span>
                        RTM: <strong className="text-purple-300">{tm.rtmCardsRemaining}</strong>
                      </span>
                    </div>
                  </Link>
                );
              })}
            </div>
          </div>
        </div>
      </div>

      <PlayerCardModal player={modalPlayer} onClose={() => setModalPlayer(null)} />
    </div>
  );
}
