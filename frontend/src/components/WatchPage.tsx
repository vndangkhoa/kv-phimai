import React, { useEffect, useState, useMemo, useRef } from 'react';
import {
  Star,
  Bookmark,
  Share2,
  Maximize2,
  BadgeCheck,
  Clock,
  Send,
  ArrowLeft,
  UserPlus,
  Check,
  RefreshCw,
} from 'lucide-react';
import type { Film, FilterState } from '../types/phimai';
import {
  CAT_LABEL,
  dedupeAndContiguousEpisodes,
  formatClock,
  formatViewsVN,
  getEpisodeInfo,
  getEpisodeNumber,
  getSeriesEpisodes,
  getThumbUrl,
  isBlockedEpisodeTitle,
} from '../utils/phimaiUtils';
import {
  fetchVideoStream,
  schedulePrefetch,
  isChannelSubscribed,
  toggleChannelSubscription,
  SUBSCRIPTIONS_EVENT,
} from '../services/streamService';
import { AppleAvatar, AppleBadge, AppleButton } from './AppleUI';

interface CommentItem {
  id: string | number;
  name: string;
  text: string;
  s: number;
  d: string;
}

interface WatchPageProps {
  film: Film;
  allFilms: Film[];
  currentTimeSec: number;
  saved: boolean;
  rating?: { s: number; n: number };
  onToggleSave: (id: string) => void;
  onSelectFilm: (film: Film) => void;
  onOpenChannel: (channelName: string) => void;
  onBackHome: () => void;
  onFilterByPatch: (patch: Partial<FilterState>) => void;
  onSeekToSec: (sec: number) => void;
  onRateSuccess: (id: string, rating: { s: number; n: number }) => void;
  onMergeFilms?: (films: Film[]) => void;
}

export function WatchPage({
  film,
  allFilms,
  currentTimeSec,
  saved,
  rating,
  onToggleSave,
  onSelectFilm,
  onOpenChannel,
  onBackHome,
  onFilterByPatch,
  onSeekToSec,
  onRateSuccess,
  onMergeFilms,
}: WatchPageProps) {
  const [expandedDesc, setExpandedDesc] = useState(false);
  const [wideMode, setWideMode] = useState(false);
  const [copiedToast, setCopiedToast] = useState(false);
  const [sideFilter, setSideFilter] = useState<'all' | 'cat' | 'channel' | 'full'>('all');

  const [richBlurbLong, setRichBlurbLong] = useState<string>(film.blurbLong || '');
  const [streamMeta, setStreamMeta] = useState<{ title?: string; channel?: string; viewCount?: number }>({});
  const [apiRelated, setApiRelated] = useState<Film[]>([]);
  const [apiSeries, setApiSeries] = useState<Film[]>([]);
  const [comments, setComments] = useState<CommentItem[]>([]);
  const [commentName, setCommentName] = useState('');
  const [commentText, setCommentText] = useState('');
  const [attachTimestamp, setAttachTimestamp] = useState(true);
  const [postingComment, setPostingComment] = useState(false);
  const [hoverStar, setHoverStar] = useState(0);
  const [isMobile, setIsMobile] = useState(() =>
    typeof window !== 'undefined' ? window.innerWidth <= 1040 : false
  );
  const [subscribed, setSubscribed] = useState(() => isChannelSubscribed(film.channel));
  const [discoveringEps, setDiscoveringEps] = useState(false);
  const [discoverMsg, setDiscoverMsg] = useState<string | null>(null);
  const chipBarRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    setSubscribed(isChannelSubscribed(film.channel));
    const sync = () => setSubscribed(isChannelSubscribed(film.channel));
    window.addEventListener(SUBSCRIPTIONS_EVENT, sync);
    return () => window.removeEventListener(SUBSCRIPTIONS_EVENT, sync);
  }, [film.channel]);

  useEffect(() => {
    const check = () => setIsMobile(window.innerWidth <= 1040);
    window.addEventListener('resize', check);
    return () => window.removeEventListener('resize', check);
  }, []);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (['INPUT', 'TEXTAREA'].includes((e.target as HTMLElement)?.tagName)) return;
      if (e.key.toLowerCase() === 't') {
        e.preventDefault();
        setWideMode((prev) => !prev);
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
    setExpandedDesc(false);
    setRichBlurbLong(film.blurbLong || '');
    setStreamMeta({});
    setDiscoverMsg(null);
  }, [film.id, film.blurbLong]);

  useEffect(() => {
    let cancelled = false;
    setComments([]);
    setApiRelated([]);
    setApiSeries([]);

    fetch('/api/view', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ id: film.id }),
    }).catch(() => {});

    fetchVideoStream(film.id)
      .then((res) => {
        if (cancelled || !res) return;
        if (res.film?.blurbLong) setRichBlurbLong(res.film.blurbLong);
        if (res.film?.title || res.title || res.film?.channel || res.author) {
          setStreamMeta({
            title: res.film?.title || res.title,
            channel: res.film?.channel || res.author,
            viewCount: res.viewCount,
          });
        }
        if (Array.isArray(res.related) && res.related.length > 0) setApiRelated(res.related);
        if (Array.isArray(res.series) && res.series.length > 0) {
          setApiSeries(res.series);
          onMergeFilms?.(res.series);
        }
      })
      .catch(() => {});

    fetch(`/api/comments?id=${encodeURIComponent(film.id)}`)
      .then((r) => (r.ok ? r.json() : null))
      .then((data) => {
        if (!cancelled && data && Array.isArray(data.items)) {
          setComments(
            data.items.map((c: Record<string, unknown>) => ({
              id: (c.id as string | number) || Math.random(),
              name: String(c.name || c.n || 'Khán giả'),
              text: String(c.text || c.t || ''),
              s: Number(c.s || 0),
              d: String(c.d || ''),
            }))
          );
        }
      })
      .catch(() => {});

    return () => {
      cancelled = true;
    };
  }, [film.id]);

  const seriesEpisodes = useMemo(() => {
    const localEps = getSeriesEpisodes(film, allFilms);
    const byId = new Map<string, Film>();
    for (const ep of apiSeries) {
      if (ep?.id && !isBlockedEpisodeTitle(ep.title)) byId.set(ep.id, ep);
    }
    for (const ep of localEps) {
      if (ep?.id && !byId.has(ep.id) && !isBlockedEpisodeTitle(ep.title)) byId.set(ep.id, ep);
    }
    if (!byId.has(film.id) && !isBlockedEpisodeTitle(film.title)) byId.set(film.id, film);

    const list = dedupeAndContiguousEpisodes(Array.from(byId.values()), film.id);
    if (list.length < 2 && getEpisodeNumber(film) === null) return [];
    return list;
  }, [apiSeries, film, allFilms]);

  const currentEpIdx = useMemo(
    () => seriesEpisodes.findIndex((ep) => ep.id === film.id),
    [seriesEpisodes, film.id]
  );

  const nextSeriesEpisode = useMemo(
    () =>
      currentEpIdx >= 0 && currentEpIdx + 1 < seriesEpisodes.length
        ? seriesEpisodes[currentEpIdx + 1]
        : null,
    [seriesEpisodes, currentEpIdx]
  );

  useEffect(() => {
    if (!nextSeriesEpisode?.id) return;
    return schedulePrefetch(nextSeriesEpisode.id, 5000);
  }, [nextSeriesEpisode?.id]);

  const handleDiscoverMoreEpisodes = async () => {
    if (discoveringEps) return;
    setDiscoveringEps(true);
    setDiscoverMsg(null);
    try {
      const res = await fetch(`/api/films/${encodeURIComponent(film.id)}/episodes?force=1`, {
        method: 'POST',
      });
      if (res.ok) {
        const data = await res.json();
        if (Array.isArray(data?.episodes) && data.episodes.length > 0) {
          setApiSeries(data.episodes as Film[]);
          onMergeFilms?.(data.episodes as Film[]);
        }
        const added = Number(data?.added || 0);
        setDiscoverMsg(added > 0 ? `Đã thêm ${added} tập mới!` : 'Đã cập nhật đủ tập mới nhất');
      }
    } catch {
      setDiscoverMsg('Không thể tìm thêm tập lúc này');
    } finally {
      setDiscoveringEps(false);
    }
  };

  const displayTitle =
    film.title && film.title !== 'Đang tải phim AI...'
      ? film.title
      : streamMeta.title || film.title;
  const displayChannel =
    film.channel && film.channel !== 'PhimAI'
      ? film.channel
      : streamMeta.channel || film.channel;
  const displayViews =
    film.views && film.views !== '0'
      ? film.views
      : streamMeta.viewCount && streamMeta.viewCount > 0
        ? String(streamMeta.viewCount)
        : film.views;

  const channelFilmCount = useMemo(
    () => allFilms.filter((f) => f.channel === displayChannel).length,
    [allFilms, displayChannel]
  );

  const relatedList = useMemo(() => {
    const currentBaseKey = getEpisodeInfo(film.title, film.channel).baseKey;
    const sameSeriesIds = new Set<string>([film.id, ...seriesEpisodes.map((e) => e.id)]);
    const seen = new Set<string>(sameSeriesIds);
    const seenSeriesKeys = new Set<string>();
    const currentTags = new Set(film.tags || []);

    const tryAccept = (cand: Film, target: Film[]): boolean => {
      if (!cand?.id || seen.has(cand.id)) return false;
      if (isBlockedEpisodeTitle(cand.title)) return false;

      const candInfo = getEpisodeInfo(cand.title, cand.channel);
      if (currentBaseKey && candInfo.baseKey === currentBaseKey) return false;
      if (candInfo.baseKey && seenSeriesKeys.has(candInfo.baseKey)) return false;

      seen.add(cand.id);
      if (candInfo.baseKey) seenSeriesKeys.add(candInfo.baseKey);
      target.push(cand);
      return true;
    };

    const base: Film[] = [];
    for (const rel of apiRelated) {
      tryAccept(rel, base);
    }

    const hasSharedTag = (f: Film) =>
      Array.isArray(f.tags) && f.tags.some((t) => currentTags.has(t));

    for (const f of allFilms) {
      if (base.length >= 36) break;
      if (hasSharedTag(f)) tryAccept(f, base);
    }
    for (const f of allFilms) {
      if (base.length >= 36) break;
      if (f.cat === film.cat || f.channel === film.channel) tryAccept(f, base);
    }
    for (const f of allFilms) {
      if (base.length >= 40) break;
      tryAccept(f, base);
    }

    if (sideFilter === 'cat') return base.filter((f) => f.cat === film.cat);
    if (sideFilter === 'channel') {
      const sameChFromBase = base.filter((f) => f.channel === film.channel);
      const restSameCh: Film[] = [];
      for (const f of allFilms) {
        if (restSameCh.length >= 30) break;
        if (f.channel === film.channel) tryAccept(f, restSameCh);
      }
      const mergedCh = [...sameChFromBase, ...restSameCh];
      return mergedCh.length > 0 ? mergedCh : base;
    }
    if (sideFilter === 'full') {
      const fullFromBase = base.filter((f) => /full|trọn/i.test(f.dur || ''));
      if (fullFromBase.length >= 12) return fullFromBase;
      const extraFull: Film[] = [...fullFromBase];
      for (const f of allFilms) {
        if (extraFull.length >= 24) break;
        if (/full|trọn/i.test(f.dur || '')) tryAccept(f, extraFull);
      }
      return extraFull;
    }
    return base;
  }, [apiRelated, allFilms, film.id, film.title, film.cat, film.channel, film.tags, sideFilter, seriesEpisodes]);

  const avgStars = rating && rating.n > 0 ? (rating.s / rating.n).toFixed(1) : '5.0';

  const handleRate = async (stars: number) => {
    try {
      const res = await fetch('/api/rate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ id: film.id, stars }),
      });
      if (res.ok) {
        const json = await res.json();
        if (json.rating) onRateSuccess(film.id, json.rating);
      }
    } catch {
      // ignore
    }
  };

  const handlePostComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!commentText.trim() || postingComment) return;
    setPostingComment(true);
    try {
      const res = await fetch('/api/comments', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          id: film.id,
          name: commentName.trim() || 'Khán giả PhimAI',
          text: commentText.trim(),
          s: attachTimestamp ? Math.floor(currentTimeSec) : 0,
        }),
      });
      if (res.ok) {
        const json = await res.json();
        if (json.item) {
          setComments((prev) => [
            {
              id: json.item.id || Date.now(),
              name: json.item.name || commentName.trim() || 'Khán giả PhimAI',
              text: json.item.text || commentText.trim(),
              s: Number(json.item.s || 0),
              d: json.item.d || 'Vừa xong',
            },
            ...prev,
          ]);
        }
        setCommentText('');
      }
    } catch {
      // ignore
    } finally {
      setPostingComment(false);
    }
  };

  const handleShare = async () => {
    const shareUrl = `${window.location.origin}/watch?v=${encodeURIComponent(film.id)}`;
    try {
      if (navigator.share) {
        await navigator.share({ title: film.title, url: shareUrl });
        return;
      }
    } catch {
      // fallback copy
    }
    try {
      await navigator.clipboard.writeText(shareUrl);
      setCopiedToast(true);
      setTimeout(() => setCopiedToast(false), 2000);
    } catch {
      // ignore
    }
  };

  return (
    <div>
      {/* Theater Mode Top Wide Player Banner */}
      {wideMode && (
        <div style={{ width: '100%', backgroundColor: '#000000', display: 'flex', justifyContent: 'center', borderBottom: '1px solid var(--separator)' }}>
          <div style={{ width: '100%', maxWidth: '1720px', aspectRatio: '16/9', maxHeight: 'calc(100dvh - 140px)', position: 'relative' }}>
            <div id="watch-player-slot" style={{ width: '100%', height: '100%' }} />
          </div>
        </div>
      )}

      <div className="watch-page-container">
        {/* Left / Main Column */}
        <div className="watch-main" style={{ minWidth: 0, width: '100%' }}>
          {!wideMode && (
            <div className="watch-player-frame">
              <div id="watch-player-slot" style={{ width: '100%', height: '100%' }} />
            </div>
          )}

          <div className="watch-main-inner">
            {/* Back Navigation + Title */}
            <div style={{ marginTop: '14px' }}>
              <div style={{ marginBottom: '8px' }}>
                <AppleButton
                  variant="ghost"
                  size="sm"
                  label="Danh sách phim"
                  icon={<ArrowLeft size={14} strokeWidth={2} />}
                  onClick={onBackHome}
                />
              </div>

              <h1
                style={{
                  fontSize: isMobile ? '18px' : '21px',
                  fontWeight: 800,
                  letterSpacing: '-0.02em',
                  lineHeight: 1.3,
                  color: 'var(--label-primary)',
                  marginBottom: '8px',
                }}
              >
                {displayTitle}
              </h1>

              {(film.rank > 0 || film.tool) && (
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap', marginBottom: '6px' }}>
                  {film.rank > 0 && (
                    <span
                      className="apple-badge apple-badge--accent phimai-tabular"
                      style={{ fontFamily: 'var(--font-mono)' }}
                    >
                      #{film.rank}
                    </span>
                  )}
                  {film.tool && <AppleBadge variant="neutral" label={film.tool} />}
                </div>
              )}
            </div>

            {/* Channel & Actions Row */}
            <div className="watch-meta-row">
              <div className="watch-channel-strip">
                <div
                  onClick={() => onOpenChannel(displayChannel)}
                  style={{ display: 'flex', alignItems: 'center', gap: '10px', cursor: 'pointer', minWidth: 0 }}
                  title={`Mở trang kênh ${displayChannel}`}
                >
                  <AppleAvatar size={40} name={displayChannel || 'PhimAI'} alt={displayChannel || 'PhimAI'} />
                  <div style={{ minWidth: 0 }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '5px', fontWeight: 700, fontSize: '15px', color: 'var(--label-primary)' }}>
                      <span>{displayChannel}</span>
                      <BadgeCheck size={14} strokeWidth={2} style={{ color: 'var(--accent)', flexShrink: 0 }} />
                    </div>
                    <div className="phimai-tabular" style={{ fontSize: '12px', color: 'var(--label-tertiary)' }}>
                      {channelFilmCount} phim trong kho
                    </div>
                  </div>
                </div>

                <AppleButton
                  variant={subscribed ? 'secondary' : 'primary'}
                  size="sm"
                  pill
                  label={subscribed ? 'Đã đăng ký' : 'Đăng ký'}
                  icon={subscribed ? <Check size={14} strokeWidth={2} /> : <UserPlus size={14} strokeWidth={2} />}
                  onClick={() => {
                    const res = toggleChannelSubscription({
                      name: displayChannel,
                      thumbnail: getThumbUrl(film.id),
                    });
                    setSubscribed(res.subscribed);
                  }}
                />

                <AppleButton
                  variant="secondary"
                  size="sm"
                  pill
                  label="Trang kênh"
                  onClick={() => onOpenChannel(displayChannel)}
                />
              </div>

              <div className="watch-actions-strip">
                {/* 5-Star Rating Pill */}
                <div className="watch-rating-pill phimai-tabular" title="Chấm điểm bộ phim">
                  <div style={{ display: 'flex', alignItems: 'center', gap: '1px' }}>
                    {[1, 2, 3, 4, 5].map((star) => {
                      const active = (hoverStar || Math.round(Number(avgStars))) >= star;
                      return (
                        <button
                          type="button"
                          key={star}
                          className="phimai-star-btn"
                          onMouseEnter={() => setHoverStar(star)}
                          onMouseLeave={() => setHoverStar(0)}
                          onClick={() => handleRate(star)}
                          aria-label={`Đánh giá ${star} sao`}
                        >
                          <Star
                            size={15}
                            strokeWidth={1.9}
                            color={active ? 'var(--accent)' : 'var(--label-tertiary)'}
                            fill={active ? 'var(--accent)' : 'none'}
                          />
                        </button>
                      );
                    })}
                  </div>
                  <span style={{ fontSize: '13px', fontWeight: 700, color: 'var(--accent)' }}>{avgStars}</span>
                  {rating && rating.n > 0 && (
                    <span style={{ fontSize: '11.5px', color: 'var(--label-tertiary)' }}>({rating.n})</span>
                  )}
                </div>

                <AppleButton
                  variant={saved ? 'primary' : 'secondary'}
                  size="sm"
                  pill
                  label={saved ? 'Đã lưu' : 'Xem sau'}
                  icon={<Bookmark size={14} strokeWidth={2} fill={saved ? 'currentColor' : 'none'} />}
                  onClick={() => onToggleSave(film.id)}
                />

                {!isMobile && (
                  <AppleButton
                    variant={wideMode ? 'primary' : 'secondary'}
                    size="sm"
                    pill
                    label={wideMode ? 'Mặc định' : 'Rạp phim'}
                    title="Chế độ rạp chiếu (t)"
                    icon={<Maximize2 size={14} strokeWidth={2} />}
                    onClick={() => setWideMode((v) => !v)}
                  />
                )}

                <AppleButton
                  variant="secondary"
                  size="sm"
                  pill
                  label={copiedToast ? 'Đã chép link!' : 'Chia sẻ'}
                  icon={<Share2 size={14} strokeWidth={2} />}
                  onClick={handleShare}
                />
              </div>
            </div>

            {/* Series Episodes Strip */}
            {(seriesEpisodes.length >= 2 || getEpisodeNumber(film) !== null) && (
              <div className="phimai-surface-card" data-testid="series-episodes-strip" style={{ marginTop: '14px' }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '8px', marginBottom: '10px' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                    <span className="phimai-tabular" style={{ fontSize: '14px', fontWeight: 700, color: 'var(--label-primary)' }}>
                      Các phần cùng bộ ({Math.max(seriesEpisodes.length, 1)} tập)
                    </span>
                    {nextSeriesEpisode && (
                      <AppleBadge
                        variant="accent"
                        label={`Phát tiếp: Tập ${getEpisodeNumber(nextSeriesEpisode) ?? currentEpIdx + 2}`}
                      />
                    )}
                    {discoverMsg && <AppleBadge variant="emerald" label={discoverMsg} />}
                  </div>

                  <AppleButton
                    variant="secondary"
                    size="sm"
                    pill
                    data-testid="discover-episodes-btn"
                    isLoading={discoveringEps}
                    icon={<RefreshCw size={13} strokeWidth={2} />}
                    label={discoveringEps ? 'Đang tìm tập...' : 'Tìm thêm tập'}
                    onClick={handleDiscoverMoreEpisodes}
                  />
                </div>

                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
                  {(seriesEpisodes.length > 0 ? seriesEpisodes : [film]).map((ep, idx) => (
                    <button
                      type="button"
                      key={ep.id}
                      data-testid={`series-ep-${idx + 1}`}
                      onClick={() => onSelectFilm(ep)}
                      className={`phimai-ep-chip${ep.id === film.id ? ' active' : ''}`}
                    >
                      <span>Tập {getEpisodeNumber(ep) ?? idx + 1}</span>
                      {ep.dur && (
                        <span style={{ opacity: ep.id === film.id ? 0.85 : 0.72, fontSize: '11.5px' }}>
                          ({ep.dur})
                        </span>
                      )}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Description Card */}
            <div
              className="phimai-surface-card"
              onClick={() => !expandedDesc && setExpandedDesc(true)}
              style={{ marginTop: '14px', cursor: expandedDesc ? 'default' : 'pointer' }}
            >
              <div className="phimai-tabular" style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', fontSize: '13px', fontWeight: 600, color: 'var(--label-primary)' }}>
                <span>{formatViewsVN(displayViews)}</span>
                {film.dur && <span>• {film.dur}</span>}
                <span>• {CAT_LABEL[film.cat] || film.cat}</span>
                {film.tool && <span style={{ color: 'var(--label-secondary)' }}>• {film.tool}</span>}
              </div>

              <div
                style={{
                  marginTop: '8px',
                  fontSize: '14px',
                  lineHeight: 1.55,
                  maxWidth: '68ch',
                  color: 'var(--label-secondary)',
                  display: expandedDesc ? 'block' : '-webkit-box',
                  WebkitLineClamp: expandedDesc ? 'unset' : 3,
                  WebkitBoxOrient: 'vertical',
                  overflow: 'hidden',
                }}
              >
                {richBlurbLong || film.blurb || 'Phim AI chọn lọc chất lượng cao.'}
              </div>

              {Array.isArray(film.tags) && film.tags.length > 0 && (
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px', marginTop: '10px' }}>
                  {film.tags.map((tag) => (
                    <button
                      type="button"
                      key={tag}
                      className="phimai-tag-pill"
                      onClick={(e) => {
                        e.stopPropagation();
                        onFilterByPatch({ query: tag });
                      }}
                    >
                      #{tag}
                    </button>
                  ))}
                </div>
              )}

              <button
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  setExpandedDesc((v) => !v);
                }}
                style={{
                  marginTop: '10px',
                  background: 'none',
                  border: 'none',
                  padding: 0,
                  color: 'var(--accent)',
                  fontWeight: 700,
                  fontSize: '13px',
                  cursor: 'pointer',
                }}
              >
                {expandedDesc ? 'Thu gọn mô tả' : 'Xem thêm mô tả...'}
              </button>
            </div>

            {/* Timestamped Comments Section */}
            <div style={{ marginTop: '20px' }}>
              <h2 className="phimai-tabular" style={{ fontSize: '17px', fontWeight: 700, color: 'var(--label-primary)', marginBottom: '12px' }}>
                Bình luận ({comments.length})
              </h2>

              <form
                onSubmit={handlePostComment}
                className="phimai-surface-card"
                style={{ display: 'flex', flexDirection: 'column', gap: '10px', marginBottom: '16px' }}
              >
                <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
                  <input
                    type="text"
                    aria-label="Tên hiển thị"
                    placeholder="Tên hiển thị"
                    value={commentName}
                    onChange={(e) => setCommentName(e.target.value)}
                    className="apple-input"
                    style={{ flex: '0 1 180px' }}
                  />
                  <input
                    type="text"
                    aria-label="Nội dung bình luận"
                    placeholder="Chia sẻ cảm nhận hoặc đánh dấu tình tiết hay..."
                    value={commentText}
                    onChange={(e) => setCommentText(e.target.value)}
                    className="apple-input"
                    style={{ flex: '1 1 260px' }}
                  />
                </div>

                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '8px' }}>
                  <AppleButton
                    variant={attachTimestamp ? 'primary' : 'secondary'}
                    size="sm"
                    pill
                    label={`Gắn mốc giờ (${formatClock(currentTimeSec)})`}
                    icon={<Clock size={14} strokeWidth={2} />}
                    onClick={() => setAttachTimestamp((v) => !v)}
                  />

                  <AppleButton
                    type="submit"
                    variant="primary"
                    size="sm"
                    pill
                    label="Gửi bình luận"
                    isLoading={postingComment}
                    isDisabled={!commentText.trim()}
                    icon={<Send size={14} strokeWidth={2} />}
                  />
                </div>
              </form>

              {comments.length === 0 ? (
                <div style={{ color: 'var(--label-tertiary)', fontSize: '13.5px', padding: '4px 2px' }}>
                  Chưa có bình luận nào. Hãy là người đầu tiên chia sẻ cảm nhận!
                </div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                  {comments.map((c) => (
                    <div
                      key={c.id}
                      className="phimai-surface-card"
                      style={{ display: 'flex', gap: '12px', alignItems: 'flex-start', padding: '12px 14px' }}
                    >
                      <AppleAvatar size={36} name={c.name || 'Khán giả'} />
                      <div style={{ flex: 1, minWidth: 0 }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                          <span style={{ fontSize: '13.5px', fontWeight: 700, color: 'var(--label-primary)' }}>
                            {c.name}
                          </span>
                          {c.s > 0 && (
                            <button
                              type="button"
                              onClick={() => onSeekToSec(c.s)}
                              className="apple-badge apple-badge--accent phimai-tabular"
                              style={{ fontFamily: 'var(--font-mono)', cursor: 'pointer' }}
                            >
                              {formatClock(c.s)}
                            </button>
                          )}
                          {c.d && (
                            <span style={{ fontSize: '11.5px', color: 'var(--label-tertiary)' }}>{c.d}</span>
                          )}
                        </div>
                        <p style={{ marginTop: '4px', fontSize: '13.5px', lineHeight: 1.5, color: 'var(--label-secondary)' }}>
                          {c.text}
                        </p>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>

        {/* Right Column: Up-Next Related Panel */}
        <aside className="watch-secondary" style={{ minWidth: 0 }}>
          <h2 style={{ fontSize: '16px', fontWeight: 700, color: 'var(--label-primary)', marginBottom: '10px' }}>
            Phim đề xuất tiếp theo
          </h2>

          <div ref={chipBarRef} className="phimai-chip-rail" style={{ marginBottom: '12px' }}>
            {[
              { id: 'all', label: 'Tất cả' },
              { id: 'cat', label: 'Cùng chuyên mục' },
              { id: 'channel', label: 'Cùng kênh' },
              { id: 'full', label: 'Trọn bộ' },
            ].map((chip) => (
              <button
                type="button"
                key={chip.id}
                onClick={() => setSideFilter(chip.id as 'all' | 'cat' | 'channel' | 'full')}
                className={`phimai-filter-chip${sideFilter === chip.id ? ' is-active' : ''}`}
                style={{ height: '30px', fontSize: '12.5px', padding: '0 12px' }}
              >
                {chip.label}
              </button>
            ))}
          </div>

          <div className="yt-related-list">
            {relatedList.map((rel) => (
              <a
                key={rel.id}
                href={`/watch?v=${encodeURIComponent(rel.id)}`}
                onPointerEnter={(e) => {
                  if (e.pointerType === 'mouse') schedulePrefetch(rel.id, 160);
                }}
                onTouchStart={() => schedulePrefetch(rel.id, 0)}
                onFocus={() => schedulePrefetch(rel.id, 0)}
                onClick={(e) => {
                  e.preventDefault();
                  onSelectFilm(rel);
                }}
                className="yt-related-card"
              >
                <div className="yt-related-thumb-container">
                  <img src={getThumbUrl(rel.id)} alt={rel.title} loading="lazy" />
                  {rel.dur && <span className="yt-related-duration">{rel.dur}</span>}
                </div>
                <div className="yt-related-info">
                  <div className="yt-related-title">{rel.title}</div>
                  <div className="yt-related-channel">{rel.channel}</div>
                  <div className="yt-related-meta">
                    {formatViewsVN(rel.views)} • {CAT_LABEL[rel.cat] || rel.cat}
                  </div>
                </div>
              </a>
            ))}
          </div>
        </aside>
      </div>
    </div>
  );
}
