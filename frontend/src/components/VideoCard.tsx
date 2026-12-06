import React, { memo, useState, useEffect, useRef } from 'react';
import { Bookmark, BadgeCheck, Layers, Play } from 'lucide-react';
import type { Film } from '../types/phimai';
import { schedulePrefetch } from '../services/streamService';
import { AppleAvatar } from './AppleUI';
import {
  getThumbUrl,
  formatViewsVN,
  CAT_LABEL,
  getEpisodeInfo,
  getEpisodeNumber,
} from '../utils/phimaiUtils';

const MAX_EP_CHIPS = 4;

interface VideoCardProps {
  film: Film;
  saved: boolean;
  onToggleSave: (id: string) => void;
  onOpenFilm: (film: Film) => void;
  onFilterChannel?: (channel: string) => void;
}

const DEFAULT_THUMB =
  'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="320" height="180" viewBox="0 0 320 180"%3E%3Crect fill="%231c1c1e" width="320" height="180"/%3E%3Cpath fill="%23ff453a" d="M142 65v50l42-25z"/%3E%3C/svg%3E';

export const VideoCard = memo(function VideoCard({
  film,
  saved,
  onToggleSave,
  onOpenFilm,
  onFilterChannel,
}: VideoCardProps) {
  const [imgErr, setImgErr] = useState(false);
  const [progressPct, setProgressPct] = useState<number>(0);

  useEffect(() => {
    try {
      const pos = parseFloat(localStorage.getItem(`phimai_pos_${film.id}`) || '0');
      const dur = parseFloat(localStorage.getItem(`phimai_dur_${film.id}`) || '0');
      if (dur > 0 && pos > 5) {
        const pct = Math.min(100, Math.round((pos / dur) * 100));
        if (pct > 3 && pct < 98) setProgressPct(pct);
      }
    } catch {
      // ignore
    }
  }, [film.id]);

  const handleOpen = (e: React.MouseEvent) => {
    e.preventDefault();
    onOpenFilm(film);
  };

  const prefetchCancelRef = useRef<() => void>(() => {});
  const startPrefetch = (delayMs: number) => {
    prefetchCancelRef.current();
    prefetchCancelRef.current = schedulePrefetch(film.id, delayMs);
  };
  const cancelPrefetch = () => prefetchCancelRef.current();
  useEffect(() => () => prefetchCancelRef.current(), []);

  const thumbUrl = imgErr ? DEFAULT_THUMB : getThumbUrl(film.id);
  const firstTool = (film.tool || 'AI').split('•')[0].trim();
  const isFresh = Boolean(film.tags?.includes('moi-nhat') || film.rank > 9258);

  const episodes = film.stackedEpisodes && film.stackedEpisodes.length > 1 ? film.stackedEpisodes : null;
  const seriesTitle = episodes ? getEpisodeInfo(film.title, film.channel).baseTitle : '';
  const displayTitle = seriesTitle || film.title;
  const epLabel = (ep: Film, idx: number) => `Tập ${getEpisodeNumber(ep) ?? idx + 1}`;
  const firstEp = episodes ? getEpisodeNumber(episodes[0]) : null;
  const lastEp = episodes ? getEpisodeNumber(episodes[episodes.length - 1]) : null;

  const openEpisode = (e: React.MouseEvent, ep: Film) => {
    e.preventDefault();
    e.stopPropagation();
    onOpenFilm(ep);
  };

  return (
    <article
      className="phimai-card"
      onPointerEnter={(e) => {
        if (e.pointerType === 'mouse') startPrefetch(160);
      }}
      onPointerLeave={cancelPrefetch}
      onTouchStart={() => startPrefetch(0)}
      onFocus={() => startPrefetch(0)}
    >
      <div className={`phimai-card-stack${episodes ? ' is-stacked' : ''}`}>
        {episodes && (
          <>
            <div className="phimai-card-stack-layer phimai-card-stack-layer-2" aria-hidden="true" />
            <div className="phimai-card-stack-layer phimai-card-stack-layer-1" aria-hidden="true" />
          </>
        )}

        <div className="phimai-card-thumb">
          <a
            href={`/watch?v=${encodeURIComponent(film.id)}`}
            onClick={handleOpen}
            className="phimai-card-thumb-link"
          >
            <img
              src={thumbUrl}
              alt={film.title}
              loading="lazy"
              decoding="async"
              onError={() => setImgErr(true)}
              onLoad={(e) => {
                if (e.currentTarget.naturalWidth <= 120 && e.currentTarget.naturalHeight <= 90) {
                  setImgErr(true);
                }
              }}
              className="phimai-card-thumb-img"
            />

            <div className="phimai-card-play-hover" aria-hidden="true">
              <div className="phimai-card-play-orb apple-glass-clear">
                <Play size={18} fill="#ffffff" color="#ffffff" style={{ marginLeft: '2px' }} />
              </div>
            </div>

            {/* Single clean top-left badge: MỚI if fresh, else AI tool pill */}
            <div className="phimai-card-top-badges">
              {isFresh ? (
                <span className="phimai-badge-new">MỚI</span>
              ) : (
                <span className="phimai-badge-tool">{firstTool}</span>
              )}
            </div>

            {/* Duration Badge */}
            {film.dur && <div className="phimai-card-duration phimai-tabular">{film.dur}</div>}

            {/* Stacked series episode count */}
            {episodes && (
              <div className="phimai-card-stack-badge" data-testid="stack-badge">
                <Layers size={13} strokeWidth={1.85} />
                <span>{episodes.length} tập</span>
              </div>
            )}

            {/* Watch Progress Bar */}
            {progressPct > 0 && (
              <div className="phimai-card-progress-track">
                <div className="phimai-card-progress-fill" style={{ width: `${progressPct}%` }} />
              </div>
            )}
          </a>

          {/* Save Bookmark Quick Action */}
          <button
            type="button"
            className={`phimai-card-save-btn${saved ? ' is-saved' : ''}`}
            onClick={(e) => {
              e.preventDefault();
              e.stopPropagation();
              onToggleSave(film.id);
            }}
            title={saved ? 'Bỏ khỏi Xem sau' : 'Lưu xem sau'}
            aria-label={saved ? 'Bỏ khỏi Xem sau' : 'Lưu xem sau'}
          >
            <Bookmark
              size={16}
              strokeWidth={1.9}
              color={saved ? '#ffd875' : '#ffffff'}
              fill={saved ? '#ffd875' : 'none'}
            />
          </button>
        </div>
      </div>

      {/* Metadata Row */}
      <div className="phimai-card-body">
        <AppleAvatar
          size={36}
          name={film.channel || 'PhimAI'}
          alt={`Xem kênh ${film.channel || 'PhimAI'}`}
          onClick={() => onFilterChannel?.(film.channel)}
        />

        <div className="phimai-card-text">
          <a
            href={`/watch?v=${encodeURIComponent(film.id)}`}
            onClick={handleOpen}
          >
            <h3 className="phimai-card-title" title={film.title}>
              {displayTitle}
            </h3>
          </a>

          <button
            type="button"
            onClick={() => onFilterChannel?.(film.channel)}
            className="phimai-card-channel"
          >
            <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
              {film.channel}
            </span>
            <BadgeCheck size={13} strokeWidth={2} style={{ color: 'var(--accent)', flexShrink: 0 }} />
          </button>

          <div className="phimai-card-meta phimai-tabular">
            <span>{formatViewsVN(film.views)}</span>
            <span aria-hidden="true">•</span>
            {episodes ? (
              <span>
                {firstEp !== null && lastEp !== null && lastEp !== firstEp
                  ? `Tập ${firstEp}–${lastEp}`
                  : `${episodes.length} tập`}
              </span>
            ) : (
              <span>{CAT_LABEL[film.cat] || film.cat}</span>
            )}
          </div>

          {episodes && (
            <div className="phimai-card-ep-chips">
              {episodes.slice(0, MAX_EP_CHIPS).map((ep, idx) => (
                <a
                  key={ep.id}
                  href={`/watch?v=${encodeURIComponent(ep.id)}`}
                  onClick={(e) => openEpisode(e, ep)}
                  className="phimai-card-ep-chip"
                  title={ep.title}
                >
                  {epLabel(ep, idx)}
                </a>
              ))}
              {episodes.length > MAX_EP_CHIPS && (
                <a
                  href={`/watch?v=${encodeURIComponent(episodes[MAX_EP_CHIPS].id)}`}
                  onClick={(e) => openEpisode(e, episodes[MAX_EP_CHIPS])}
                  className="phimai-card-ep-chip"
                  style={{ color: 'var(--accent)', borderColor: 'var(--accent-border)' }}
                  title={`Xem tiếp từ ${epLabel(episodes[MAX_EP_CHIPS], MAX_EP_CHIPS)}`}
                >
                  +{episodes.length - MAX_EP_CHIPS}
                </a>
              )}
            </div>
          )}
        </div>
      </div>
    </article>
  );
});
