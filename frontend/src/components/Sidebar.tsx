import { useEffect, useState, useMemo } from 'react';
import {
  Home,
  Tv,
  Flame,
  Clock,
  CheckCircle2,
  History,
  Bookmark,
  Compass,
  Tag,
  ChevronRight,
  ChevronDown,
  X,
} from 'lucide-react';
import type { Film, FilterState } from '../types/phimai';
import { CAT_LABEL, GENRE_GROUPS, viewsNumber } from '../utils/phimaiUtils';
import { Logo } from './Logo';
import { AppleAvatar, AppleIconButton } from './AppleUI';
import {
  getSubscribedChannels,
  SUBSCRIPTIONS_EVENT,
  type ChannelSubscription,
} from '../services/streamService';

interface SidebarProps {
  isOpen: boolean;
  isOverlayMode: boolean;
  onClose: () => void;
  activeView: 'home' | 'watch' | 'channels' | 'channel' | 'library';
  activeChannelName?: string;
  filters: FilterState;
  categories: Record<string, number>;
  allFilms: Film[];
  savedCount: number;
  historyCount: number;
  onSelectFilter: (patch: Partial<FilterState>) => void;
  onGoHome: () => void;
  onOpenChannels: () => void;
  onOpenChannel: (channelName: string) => void;
  onOpenLibrary: (tab: 'saved' | 'history') => void;
}

const CAT_ORDER = ['all', 'trung', 'hoathinh', 'fantasy', 'scifi', 'kinhdi', 'ngan', 'vietnam'];

export function Sidebar({
  isOpen,
  isOverlayMode,
  onClose,
  activeView,
  activeChannelName,
  filters,
  categories,
  allFilms,
  savedCount,
  historyCount,
  onSelectFilter,
  onGoHome,
  onOpenChannels,
  onOpenChannel,
  onOpenLibrary,
}: SidebarProps) {
  const [subscriptions, setSubscriptions] = useState<ChannelSubscription[]>(() => getSubscribedChannels());
  const [catsExpanded, setCatsExpanded] = useState(true);
  const [genresExpanded, setGenresExpanded] = useState(false);

  useEffect(() => {
    const sync = () => setSubscriptions(getSubscribedChannels());
    window.addEventListener(SUBSCRIPTIONS_EVENT, sync);
    return () => window.removeEventListener(SUBSCRIPTIONS_EVENT, sync);
  }, []);

  useEffect(() => {
    if (!isOverlayMode || !isOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [isOverlayMode, isOpen, onClose]);

  const topFeaturedChannels = useMemo(() => {
    const counts = new Map<string, { name: string; count: number; views: number }>();
    for (const f of allFilms) {
      if (!f.channel) continue;
      const prev = counts.get(f.channel);
      if (prev) {
        prev.count += 1;
        prev.views += viewsNumber(f);
      } else {
        counts.set(f.channel, { name: f.channel, count: 1, views: viewsNumber(f) });
      }
    }
    return Array.from(counts.values())
      .sort((a, b) => b.views - a.views || b.count - a.count)
      .slice(0, 6);
  }, [allFilms]);

  const choose = (patch: Partial<FilterState>) => {
    onSelectFilter(patch);
    onGoHome();
    if (isOverlayMode) onClose();
  };

  const openChannelAndClose = (name: string) => {
    onOpenChannel(name);
    if (isOverlayMode) onClose();
  };

  const openDirectoryAndClose = () => {
    onOpenChannels();
    if (isOverlayMode) onClose();
  };

  const openLibraryAndClose = (tab: 'saved' | 'history') => {
    onOpenLibrary(tab);
    if (isOverlayMode) onClose();
  };

  const navContent = (
    <nav aria-label="Danh mục chính" style={{ display: 'flex', flexDirection: 'column' }}>
      {/* Primary Navigation */}
      <div className="apple-sidebar-group">
        <button
          type="button"
          onClick={() => choose({ cat: 'all', genre: 'all', sort: 'random', fullOnly: false, channel: '', query: '' })}
          className={`apple-sidebar-item${
            activeView === 'home' &&
            filters.cat === 'all' &&
            filters.sort === 'random' &&
            !filters.fullOnly &&
            filters.genre === 'all'
              ? ' is-active'
              : ''
          }`}
        >
          <Home size={18} strokeWidth={1.85} />
          <span className="apple-sidebar-item-label">Khám phá</span>
        </button>

        <button
          type="button"
          onClick={openDirectoryAndClose}
          className={`apple-sidebar-item${activeView === 'channels' || activeView === 'channel' ? ' is-active' : ''}`}
        >
          <Tv size={18} strokeWidth={1.85} />
          <span className="apple-sidebar-item-label">Kênh Phim AI</span>
        </button>

        <button
          type="button"
          onClick={() => choose({ sort: 'hot', cat: 'all', genre: 'all' })}
          className={`apple-sidebar-item${activeView === 'home' && filters.sort === 'hot' ? ' is-active' : ''}`}
        >
          <Flame size={18} strokeWidth={1.85} />
          <span className="apple-sidebar-item-label">Đang thịnh hành</span>
        </button>

        <button
          type="button"
          onClick={() => choose({ sort: 'new', cat: 'all', genre: 'all' })}
          className={`apple-sidebar-item${activeView === 'home' && filters.sort === 'new' ? ' is-active' : ''}`}
        >
          <Clock size={18} strokeWidth={1.85} />
          <span className="apple-sidebar-item-label">Mới cập nhật</span>
        </button>

        <button
          type="button"
          onClick={() => choose({ fullOnly: !filters.fullOnly })}
          className={`apple-sidebar-item${activeView === 'home' && filters.fullOnly ? ' is-active' : ''}`}
        >
          <CheckCircle2 size={18} strokeWidth={1.85} />
          <span className="apple-sidebar-item-label">Trọn bộ FULL</span>
        </button>
      </div>

      <div className="apple-sidebar-divider" />

      {/* Personal Library */}
      <div className="apple-sidebar-group">
        <div className="apple-sidebar-heading">
          <span>Thư viện</span>
        </div>

        <button
          type="button"
          onClick={() => openLibraryAndClose('saved')}
          className={`apple-sidebar-item${activeView === 'library' && filters.sort === 'saved' ? ' is-active' : ''}`}
        >
          <Bookmark size={18} strokeWidth={1.85} />
          <span className="apple-sidebar-item-label">Phim đã lưu</span>
          {savedCount > 0 && <span className="apple-sidebar-count">{savedCount}</span>}
        </button>

        <button
          type="button"
          onClick={() => openLibraryAndClose('history')}
          className={`apple-sidebar-item${activeView === 'library' && filters.sort === 'history' ? ' is-active' : ''}`}
        >
          <History size={18} strokeWidth={1.85} />
          <span className="apple-sidebar-item-label">Lịch sử đã xem</span>
          {historyCount > 0 && <span className="apple-sidebar-count">{historyCount}</span>}
        </button>
      </div>

      <div className="apple-sidebar-divider" />

      {/* Subscribed / Featured Channels */}
      <div className="apple-sidebar-group">
        <button
          type="button"
          onClick={openDirectoryAndClose}
          className="apple-sidebar-heading"
        >
          <span>{subscriptions.length > 0 ? 'Kênh đăng ký' : 'Kênh nổi bật'}</span>
          <ChevronRight size={14} strokeWidth={2} />
        </button>

        {(subscriptions.length > 0 ? subscriptions.map((s) => s.name) : topFeaturedChannels.map((c) => c.name)).map(
          (chName) => {
            const isChActive =
              activeView === 'channel' && activeChannelName?.toLowerCase() === chName.toLowerCase();
            return (
              <button
                type="button"
                key={chName}
                onClick={() => openChannelAndClose(chName)}
                className={`apple-sidebar-item${isChActive ? ' is-active' : ''}`}
                title={chName}
              >
                <AppleAvatar name={chName} size={24} />
                <span className="apple-sidebar-item-label">{chName}</span>
              </button>
            );
          }
        )}
      </div>

      <div className="apple-sidebar-divider" />

      {/* Collapsible Categories */}
      <div className="apple-sidebar-group">
        <button
          type="button"
          onClick={() => setCatsExpanded((v) => !v)}
          aria-expanded={catsExpanded}
          className="apple-sidebar-heading"
        >
          <span>Danh mục Phim AI</span>
          {catsExpanded ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
        </button>
        {catsExpanded &&
          CAT_ORDER.map((catId) => {
            const count = catId === 'all' ? categories.all || allFilms.length || 0 : categories[catId] || 0;
            const isActive = activeView === 'home' && filters.cat === catId && catId !== 'all';
            return (
              <button
                type="button"
                key={catId}
                onClick={() => choose({ cat: catId })}
                className={`apple-sidebar-item${isActive ? ' is-active' : ''}`}
              >
                <Compass size={16} strokeWidth={1.85} />
                <span className="apple-sidebar-item-label">{CAT_LABEL[catId] || catId}</span>
                {count > 0 && <span className="apple-sidebar-count">{count}</span>}
              </button>
            );
          })}
      </div>

      <div className="apple-sidebar-divider" />

      {/* Collapsible Genres */}
      <div className="apple-sidebar-group">
        <button
          type="button"
          onClick={() => setGenresExpanded((v) => !v)}
          aria-expanded={genresExpanded}
          className="apple-sidebar-heading"
        >
          <span>Thể loại phổ biến</span>
          {genresExpanded ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
        </button>
        {genresExpanded &&
          GENRE_GROUPS.slice(0, 10).map((g) => {
            const isActive = activeView === 'home' && filters.genre === g.id;
            return (
              <button
                type="button"
                key={g.id}
                onClick={() => choose({ genre: isActive ? 'all' : g.id })}
                className={`apple-sidebar-item${isActive ? ' is-active' : ''}`}
              >
                <Tag size={15} strokeWidth={1.85} />
                <span className="apple-sidebar-item-label">{g.label}</span>
              </button>
            );
          })}
      </div>

      <div className="apple-sidebar-divider" />

      <div className="apple-sidebar-footer">
        <div>4K Adaptive Stream • Zero Ads</div>
        <div>© 2026 PhimAI Cinema</div>
      </div>
    </nav>
  );

  if (isOverlayMode) {
    return (
      <>
        <div
          className={`apple-drawer-backdrop${isOpen ? ' is-open' : ''}`}
          onClick={onClose}
          aria-hidden="true"
        />
        <aside
          className={`apple-sidebar-sheet apple-glass-regular${isOpen ? ' is-open' : ''}`}
          aria-label="Danh mục PhimAI"
          aria-hidden={!isOpen}
        >
          <div className="apple-sidebar-sheet-head">
            <Logo size={24} />
            <AppleIconButton
              variant="secondary"
              size="sm"
              label="Đóng danh mục"
              onClick={onClose}
              icon={<X size={17} strokeWidth={2} />}
            />
          </div>
          <div className="apple-sidebar-scroll">{navContent}</div>
        </aside>
      </>
    );
  }

  return (
    <aside
      className={`apple-sidebar-floating apple-glass-regular${isOpen ? '' : ' is-collapsed'}`}
      aria-label="Danh mục PhimAI"
      aria-hidden={!isOpen}
    >
      {navContent}
    </aside>
  );
}
