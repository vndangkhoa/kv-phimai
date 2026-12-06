import React, { useState, useRef, useMemo, useEffect } from 'react';
import {
  Menu,
  Search,
  X,
  Home,
  Tv,
  Flame,
  Bookmark,
  PanelLeft,
} from 'lucide-react';
import type { Film } from '../types/phimai';
import type { ViewportMode } from '../hooks/useViewportClass';
import { getThumbUrl } from '../utils/phimaiUtils';
import { Logo } from './Logo';
import { AppleIconButton, AppleAvatar } from './AppleUI';

export type TopTabId = 'home' | 'channels' | 'hot' | 'library';

interface HeaderProps {
  viewportMode: ViewportMode;
  activeTab: TopTabId;
  isWatchMode: boolean;
  isSidebarOpen: boolean;
  query: string;
  onQueryChange: (q: string) => void;
  onSubmitSearch: (q: string) => void;
  onToggleSidebar: () => void;
  onOpenSearchSheet: () => void;
  onSelectTab: (tab: TopTabId) => void;
  onOpenChannel: (channelName: string) => void;
  allFilms: Film[];
  onSelectFilm: (film: Film) => void;
  onlineCount: number;
}

export function Header({
  viewportMode,
  activeTab,
  isWatchMode,
  isSidebarOpen,
  query,
  onQueryChange,
  onSubmitSearch,
  onToggleSidebar,
  onOpenSearchSheet,
  onSelectTab,
  onOpenChannel,
  allFilms,
  onSelectFilm,
  onlineCount,
}: HeaderProps) {
  const [isFocused, setIsFocused] = useState(false);
  const [isScrolled, setIsScrolled] = useState(false);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    const onScroll = () => setIsScrolled(window.scrollY > 12);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  // Foldable rail uses its own vertical side rail on browse screens
  if (viewportMode === 'foldable-rail' && !isWatchMode) {
    return null;
  }

  // Keyboard `/` focuses desktop search or opens search sheet
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key !== '/' || e.metaKey || e.ctrlKey || e.altKey) return;
      const target = e.target as HTMLElement | null;
      if (
        target &&
        (['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName) || target.isContentEditable)
      ) {
        return;
      }
      e.preventDefault();
      if (viewportMode === 'desktop') {
        inputRef.current?.focus();
      } else {
        onOpenSearchSheet();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [viewportMode, onOpenSearchSheet]);

  const suggestions = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q || !isFocused || viewportMode !== 'desktop') return { films: [] as Film[], channels: [] as string[] };
    const matchedFilms: Film[] = [];
    const matchedChannels = new Set<string>();
    for (const f of allFilms) {
      if (f.channel && f.channel.toLowerCase().includes(q) && matchedChannels.size < 3) {
        matchedChannels.add(f.channel);
      }
      if (
        matchedFilms.length < 6 &&
        (f.title.toLowerCase().includes(q) ||
          f.channel.toLowerCase().includes(q) ||
          (f.tags || []).some((t) => t.toLowerCase().includes(q)))
      ) {
        matchedFilms.push(f);
      }
      if (matchedFilms.length >= 6 && matchedChannels.size >= 3) break;
    }
    return { films: matchedFilms, channels: Array.from(matchedChannels) };
  }, [query, isFocused, allFilms, viewportMode]);

  const handleSubmit = (e?: React.FormEvent) => {
    e?.preventDefault();
    onSubmitSearch(query);
    setIsFocused(false);
    inputRef.current?.blur();
  };

  const topTabs: Array<{ id: TopTabId; label: string; icon: React.ReactNode }> = [
    { id: 'home', label: 'Khám phá', icon: <Home size={15} strokeWidth={2} /> },
    { id: 'channels', label: 'Kênh', icon: <Tv size={15} strokeWidth={2} /> },
    { id: 'hot', label: 'Thịnh hành', icon: <Flame size={15} strokeWidth={2} /> },
    { id: 'library', label: 'Thư viện', icon: <Bookmark size={15} strokeWidth={2} /> },
  ];

  const isTabletOrFoldInner = viewportMode === 'tablet' || viewportMode === 'foldable-inner';
  const isFoldableInner = viewportMode === 'foldable-inner';
  const isPhone = viewportMode === 'phone';
  const showDropdown =
    viewportMode === 'desktop' &&
    isFocused &&
    (suggestions.films.length > 0 || suggestions.channels.length > 0);

  return (
    <>
      <div className="apple-scroll-fade-top" aria-hidden="true" />
      <div className="apple-topbar-wrap">
        <header
          className={`apple-topbar ${isScrolled ? 'apple-glass-dense' : 'apple-glass-regular'}${
            isPhone || isFoldableInner ? ' is-compact' : ''
          }`}
        >
          {/* Leading: Sidebar Toggle + Logo + Live Viewers (or collapsed Desktop tabs) */}
          <div className="apple-topbar-leading">
            <AppleIconButton
              variant="ghost"
              size="md"
              label="Mở hoặc ẩn danh mục"
              title="Danh mục (⌘\)"
              onClick={onToggleSidebar}
              icon={
                viewportMode === 'desktop' ? (
                  <PanelLeft size={19} strokeWidth={1.85} />
                ) : (
                  <Menu size={19} strokeWidth={1.85} />
                )
              }
            />

            <a
              href="/"
              onClick={(e) => {
                e.preventDefault();
                onSelectTab('home');
              }}
              aria-label="PhimAI — Trang chủ"
              style={{ display: 'inline-flex', alignItems: 'center', flexShrink: 0 }}
            >
              <Logo
                size={isPhone || isFoldableInner ? 26 : 27}
                showText={!isFoldableInner}
                showQualityBadge={!isPhone && !isFoldableInner}
              />
            </a>

            {viewportMode === 'desktop' && !isSidebarOpen && (
              <nav className="apple-top-tabs is-inline" aria-label="Điều hướng nhanh">
                {topTabs.map((tab) => {
                  const isActive = !isWatchMode && activeTab === tab.id;
                  return (
                    <button
                      key={tab.id}
                      type="button"
                      aria-current={isActive ? 'page' : undefined}
                      className={`apple-top-tab${isActive ? ' is-active' : ''}`}
                      onClick={() => onSelectTab(tab.id)}
                    >
                      {tab.icon}
                      <span>{tab.label}</span>
                    </button>
                  );
                })}
              </nav>
            )}

            {viewportMode === 'desktop' && isSidebarOpen && (
              <span className="apple-online-pill phimai-tabular" title="Người đang xem trực tuyến">
                <span className="apple-live-dot" aria-hidden="true" />
                <span>{onlineCount} đang xem</span>
              </span>
            )}
          </div>

          {/* Center: Desktop Search Bar OR Tablet/Foldable-Inner Top Pill Tab Bar */}
          <div className="apple-topbar-center">
            {viewportMode === 'desktop' && (
              <div
                className="apple-desktop-search"
                onFocusCapture={() => setIsFocused(true)}
                onBlurCapture={(e) => {
                  if (!e.currentTarget.contains(e.relatedTarget as Node | null)) {
                    setTimeout(() => setIsFocused(false), 160);
                  }
                }}
              >
                <form onSubmit={handleSubmit} className="apple-search-field">
                  <Search size={16} strokeWidth={2} style={{ color: 'var(--label-tertiary)', flexShrink: 0 }} />
                  <input
                    ref={inputRef}
                    type="search"
                    enterKeyHint="search"
                    aria-label="Tìm kiếm phim AI, kênh, thể loại"
                    placeholder="Tìm phim AI, kênh, thể loại..."
                    value={query}
                    onChange={(e) => onQueryChange(e.target.value)}
                  />
                  {query ? (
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
                  ) : (
                    <span className="apple-kbd" aria-hidden="true">
                      /
                    </span>
                  )}
                </form>

                {showDropdown && (
                  <div className="apple-search-dropdown apple-glass-dense" role="listbox" aria-label="Gợi ý tìm kiếm">
                    {suggestions.channels.map((ch) => (
                      <button
                        key={`ch-${ch}`}
                        type="button"
                        role="option"
                        aria-selected={false}
                        className="apple-search-option"
                        onMouseDown={(e) => {
                          e.preventDefault();
                          setIsFocused(false);
                          onOpenChannel(ch);
                        }}
                      >
                        <AppleAvatar name={ch} size={30} />
                        <span style={{ flex: 1, minWidth: 0, fontWeight: 600, fontSize: '13.5px' }}>
                          {ch}
                        </span>
                        <span className="apple-badge apple-badge--neutral">Kênh</span>
                      </button>
                    ))}
                    {suggestions.films.map((film) => (
                      <button
                        key={film.id}
                        type="button"
                        role="option"
                        aria-selected={false}
                        className="apple-search-option"
                        onMouseDown={(e) => {
                          e.preventDefault();
                          setIsFocused(false);
                          onSelectFilm(film);
                        }}
                      >
                        <img
                          src={getThumbUrl(film.id)}
                          alt=""
                          width={52}
                          height={29}
                          loading="lazy"
                          style={{
                            width: '52px',
                            height: '29px',
                            borderRadius: '6px',
                            objectFit: 'cover',
                            flexShrink: 0,
                            backgroundColor: '#000',
                          }}
                        />
                        <span
                          style={{
                            flex: 1,
                            minWidth: 0,
                            overflow: 'hidden',
                            textOverflow: 'ellipsis',
                            whiteSpace: 'nowrap',
                            fontSize: '13.5px',
                            fontWeight: 500,
                          }}
                        >
                          {film.title}
                        </span>
                        <span
                          style={{
                            fontSize: '12px',
                            color: 'var(--label-tertiary)',
                            flexShrink: 0,
                          }}
                        >
                          {film.channel}
                        </span>
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}

            {isTabletOrFoldInner && (
              <nav className="apple-top-tabs" aria-label="Điều hướng chính">
                {topTabs.map((tab) => {
                  const isActive = !isWatchMode && activeTab === tab.id;
                  return (
                    <button
                      key={tab.id}
                      type="button"
                      aria-current={isActive ? 'page' : undefined}
                      className={`apple-top-tab${isActive ? ' is-active' : ''}`}
                      onClick={() => onSelectTab(tab.id)}
                    >
                      {tab.icon}
                      <span>{tab.label}</span>
                    </button>
                  );
                })}
              </nav>
            )}
          </div>

          {/* Trailing: Search Button (Tablet/Foldable/Phone Watch) or Live Pill (Phone) or Library Quick Pill (Desktop) */}
          <div className="apple-topbar-trailing">
            {isPhone && !isWatchMode && (
              <span className="apple-online-pill phimai-tabular" style={{ fontSize: '11.5px', padding: '4px 8px' }}>
                <span className="apple-live-dot" aria-hidden="true" />
                <span>{onlineCount}</span>
              </span>
            )}

            {(isTabletOrFoldInner || (isPhone && isWatchMode)) && (
              <AppleIconButton
                variant="secondary"
                size="md"
                label="Tìm kiếm phim"
                onClick={onOpenSearchSheet}
                icon={<Search size={18} strokeWidth={2} />}
              />
            )}

            {viewportMode === 'desktop' && (
              <AppleIconButton
                variant={activeTab === 'library' && !isWatchMode ? 'secondary' : 'ghost'}
                size="md"
                label="Thư viện đã lưu & lịch sử"
                onClick={() => onSelectTab('library')}
                icon={
                  <Bookmark
                    size={18}
                    strokeWidth={1.85}
                    color={activeTab === 'library' && !isWatchMode ? 'var(--accent)' : undefined}
                    fill={activeTab === 'library' && !isWatchMode ? 'var(--accent)' : 'none'}
                  />
                }
              />
            )}
          </div>
        </header>
      </div>
    </>
  );
}
