import { useEffect, useMemo, useState } from 'react';
import { Play, Bookmark, Sparkles } from 'lucide-react';
import type { Film } from '../types/phimai';
import { CAT_LABEL, formatViewsVN, getThumbUrl } from '../utils/phimaiUtils';
import { AppleButton } from './AppleUI';

interface HeroShowcaseProps {
  films: Film[];
  savedIds: Set<string>;
  onOpenFilm: (film: Film) => void;
  onToggleSave: (id: string) => void;
}

export function HeroShowcase({
  films,
  savedIds,
  onOpenFilm,
  onToggleSave,
}: HeroShowcaseProps) {
  const [badIds, setBadIds] = useState<Set<string>>(() => new Set());
  const spotlight = useMemo(
    () => films.filter((f) => !badIds.has(f.id)).slice(0, 4),
    [films, badIds]
  );
  const [activeIdx, setActiveIdx] = useState(0);

  const markBad = (id: string) => {
    setBadIds((prev) => {
      if (prev.has(id)) return prev;
      const next = new Set(prev);
      next.add(id);
      return next;
    });
  };

  const checkThumbImage = (id: string, img: HTMLImageElement) => {
    // YouTube returns a 120x90 grey placeholder when a thumbnail resolution is missing/unavailable
    if (img.naturalWidth <= 120 && img.naturalHeight <= 90) {
      markBad(id);
    }
  };

  useEffect(() => {
    if (activeIdx >= spotlight.length) {
      setActiveIdx(0);
    }
  }, [activeIdx, spotlight.length]);

  useEffect(() => {
    if (spotlight.length < 2) return;
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return;
    const timer = window.setInterval(() => {
      setActiveIdx((i) => (i + 1) % spotlight.length);
    }, 8000);
    return () => window.clearInterval(timer);
  }, [spotlight.length]);

  const hero = spotlight[activeIdx] || spotlight[0];
  if (!hero) return null;

  const isSaved = savedIds.has(hero.id);
  const firstTool = (hero.tool || 'AI Cinema').split('•')[0].trim();

  return (
    <section className="phimai-hero" aria-label="Phim AI nổi bật">
      <img
        src={getThumbUrl(hero.id)}
        alt={hero.title}
        className="phimai-hero-backdrop"
        onError={() => markBad(hero.id)}
        onLoad={(e) => checkThumbImage(hero.id, e.currentTarget)}
      />
      <div className="phimai-hero-scrim" aria-hidden="true" />

      <div className="phimai-hero-content">
        <div className="phimai-hero-copy">
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
            <span
              className="apple-glass-clear"
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: '5px',
                padding: '4px 10px',
                borderRadius: '999px',
                fontSize: '11.5px',
                fontWeight: 700,
              }}
            >
              <Sparkles size={12} color="#ffd875" />
              <span>Chiếu rạp AI</span>
            </span>
            <span
              className="phimai-tabular"
              style={{
                fontSize: '12px',
                fontWeight: 600,
                color: '#ffd875',
              }}
            >
              {firstTool}
            </span>
          </div>

          <h2 className="phimai-hero-title">{hero.title}</h2>

          <div className="phimai-hero-meta phimai-tabular">
            <span style={{ fontWeight: 600, color: '#ffffff' }}>{hero.channel}</span>
            <span>•</span>
            <span>{formatViewsVN(hero.views)}</span>
            {hero.dur && (
              <>
                <span>•</span>
                <span>{hero.dur}</span>
              </>
            )}
            <span>•</span>
            <span>{CAT_LABEL[hero.cat] || hero.cat}</span>
          </div>

          {hero.blurb && <p className="phimai-hero-blurb">{hero.blurb}</p>}

          <div className="phimai-hero-footer-row">
            <div className="phimai-hero-actions">
              <AppleButton
                variant="primary"
                size="md"
                pill
                label="Phát ngay"
                icon={<Play size={16} fill="currentColor" strokeWidth={1.8} />}
                onClick={() => onOpenFilm(hero)}
              />
              <AppleButton
                variant="glass-clear"
                size="md"
                pill
                label={isSaved ? 'Đã lưu' : 'Xem sau'}
                icon={
                  <Bookmark
                    size={15}
                    strokeWidth={1.85}
                    fill={isSaved ? '#ffd875' : 'none'}
                    color={isSaved ? '#ffd875' : '#ffffff'}
                  />
                }
                onClick={() => onToggleSave(hero.id)}
              />
            </div>

            {spotlight.length > 1 && (
              <div className="phimai-hero-thumbs" role="tablist" aria-label="Chọn phim nổi bật">
                {spotlight.map((item, idx) => (
                  <button
                    key={item.id}
                    type="button"
                    role="tab"
                    aria-selected={idx === activeIdx}
                    aria-label={`Xem nổi bật: ${item.title}`}
                    className={`phimai-hero-thumb-btn${idx === activeIdx ? ' is-active' : ''}`}
                    onClick={() => setActiveIdx(idx)}
                  >
                    <img
                      src={getThumbUrl(item.id)}
                      alt=""
                      loading="lazy"
                      onError={() => markBad(item.id)}
                      onLoad={(e) => checkThumbImage(item.id, e.currentTarget)}
                    />
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
