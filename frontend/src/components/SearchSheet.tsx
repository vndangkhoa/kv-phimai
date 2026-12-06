import React, { useEffect, useMemo, useRef } from 'react';
import { Search, X, ArrowRight } from 'lucide-react';
import type { Film } from '../types/phimai';
import { CAT_LABEL, GENRE_GROUPS, getThumbUrl } from '../utils/phimaiUtils';
import { AppleAvatar, AppleButton, AppleIconButton } from './AppleUI';

interface SearchSheetProps {
  isOpen: boolean;
  query: string;
  allFilms: Film[];
  onQueryChange: (q: string) => void;
  onSubmitSearch: (q: string) => void;
  onSelectFilm: (film: Film) => void;
  onOpenChannel: (channelName: string) => void;
  onClose: () => void;
}

export function SearchSheet({
  isOpen,
  query,
  allFilms,
  onQueryChange,
  onSubmitSearch,
  onSelectFilm,
  onOpenChannel,
  onClose,
}: SearchSheetProps) {
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!isOpen) return;
    const t = setTimeout(() => inputRef.current?.focus(), 40);
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => {
      clearTimeout(t);
      window.removeEventListener('keydown', onKey);
    };
  }, [isOpen, onClose]);

  const results = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return { films: [] as Film[], channels: [] as string[] };
    const films: Film[] = [];
    const channels = new Set<string>();
    for (const f of allFilms) {
      if (f.channel && f.channel.toLowerCase().includes(q) && channels.size < 4) {
        channels.add(f.channel);
      }
      if (
        films.length < 10 &&
        (f.title.toLowerCase().includes(q) ||
          f.channel.toLowerCase().includes(q) ||
          (f.tags || []).some((t) => t.toLowerCase().includes(q)))
      ) {
        films.push(f);
      }
      if (films.length >= 10 && channels.size >= 4) break;
    }
    return { films, channels: Array.from(channels) };
  }, [query, allFilms]);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onSubmitSearch(query);
    onClose();
  };

  return (
    <div
      className="apple-search-sheet-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="Tìm kiếm PhimAI"
      onClick={onClose}
    >
      <div
        className="apple-search-sheet apple-glass-regular"
        onClick={(e) => e.stopPropagation()}
      >
        <form onSubmit={handleSubmit} style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
          <div className="apple-search-field" style={{ flex: 1, height: '44px' }}>
            <Search size={17} strokeWidth={2} style={{ color: 'var(--label-tertiary)', flexShrink: 0 }} />
            <input
              ref={inputRef}
              type="search"
              enterKeyHint="search"
              aria-label="Tìm kiếm phim AI, kênh, thể loại"
              placeholder="Tìm tên phim, kênh, thể loại..."
              value={query}
              onChange={(e) => onQueryChange(e.target.value)}
            />
            {query && (
              <button
                type="button"
                className="apple-search-clear"
                aria-label="Xóa từ khóa"
                onClick={() => {
                  onQueryChange('');
                  inputRef.current?.focus();
                }}
              >
                <X size={14} strokeWidth={2} />
              </button>
            )}
          </div>
          <AppleIconButton
            variant="secondary"
            size="lg"
            label="Đóng tìm kiếm"
            onClick={onClose}
            icon={<X size={18} strokeWidth={2} />}
          />
        </form>

        {!query.trim() ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', padding: '4px 2px' }}>
            <div style={{ fontSize: '12px', fontWeight: 700, color: 'var(--label-tertiary)' }}>
              Gợi ý thể loại phổ biến
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
              {GENRE_GROUPS.slice(0, 8).map((g) => (
                <button
                  key={g.id}
                  type="button"
                  className="phimai-filter-chip"
                  onClick={() => {
                    onQueryChange(g.id);
                    onSubmitSearch(g.id);
                    onClose();
                  }}
                >
                  {g.label}
                </button>
              ))}
            </div>
          </div>
        ) : (
          <div className="apple-search-sheet-results">
            {results.channels.map((ch) => (
              <button
                key={`sheet-ch-${ch}`}
                type="button"
                className="apple-search-option"
                onClick={() => {
                  onOpenChannel(ch);
                  onClose();
                }}
              >
                <AppleAvatar name={ch} size={34} />
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ fontWeight: 600, fontSize: '14px' }}>{ch}</div>
                  <div style={{ fontSize: '12px', color: 'var(--label-tertiary)' }}>Mở trang kênh</div>
                </div>
                <ArrowRight size={15} style={{ color: 'var(--label-tertiary)' }} />
              </button>
            ))}

            {results.films.map((film) => (
              <button
                key={`sheet-film-${film.id}`}
                type="button"
                className="apple-search-option"
                onClick={() => {
                  onSelectFilm(film);
                  onClose();
                }}
              >
                <img
                  src={getThumbUrl(film.id)}
                  alt=""
                  width={64}
                  height={36}
                  loading="lazy"
                  style={{
                    width: '64px',
                    height: '36px',
                    borderRadius: '8px',
                    objectFit: 'cover',
                    flexShrink: 0,
                    backgroundColor: '#000',
                  }}
                />
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div
                    style={{
                      fontSize: '14px',
                      fontWeight: 600,
                      overflow: 'hidden',
                      textOverflow: 'ellipsis',
                      whiteSpace: 'nowrap',
                    }}
                  >
                    {film.title}
                  </div>
                  <div style={{ fontSize: '12px', color: 'var(--label-secondary)' }}>
                    {film.channel} • {CAT_LABEL[film.cat] || film.cat}
                  </div>
                </div>
              </button>
            ))}

            {results.films.length === 0 && results.channels.length === 0 && (
              <div style={{ padding: '20px 8px', textAlign: 'center', color: 'var(--label-secondary)', fontSize: '14px' }}>
                Không thấy phim khớp trực tiếp cho &ldquo;{query}&rdquo;.
              </div>
            )}

            <div style={{ paddingTop: '6px' }}>
              <AppleButton
                variant="primary"
                size="md"
                label={`Xem tất cả kết quả cho "${query.trim()}"`}
                onClick={() => {
                  onSubmitSearch(query);
                  onClose();
                }}
                style={{ width: '100%' }}
              />
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
