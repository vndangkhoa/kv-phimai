import { Home, Tv, Flame, Bookmark, Search, Menu } from 'lucide-react';
import type { ViewportMode } from '../hooks/useViewportClass';
import type { TopTabId } from './Header';

interface MobileNavProps {
  viewportMode: ViewportMode;
  activeTab: TopTabId;
  isWatchMode: boolean;
  onSelectTab: (tab: TopTabId) => void;
  onOpenSearch: () => void;
  onOpenMenu: () => void;
}

export function MobileNav({
  viewportMode,
  activeTab,
  isWatchMode,
  onSelectTab,
  onOpenSearch,
  onOpenMenu,
}: MobileNavProps) {
  if (isWatchMode) return null;
  if (viewportMode !== 'phone' && viewportMode !== 'foldable-rail') return null;

  const tabs: Array<{ id: TopTabId; label: string; icon: (active: boolean) => React.ReactNode }> = [
    {
      id: 'home',
      label: 'Khám phá',
      icon: (active) => <Home size={19} strokeWidth={active ? 2.3 : 1.8} />,
    },
    {
      id: 'channels',
      label: 'Kênh',
      icon: (active) => <Tv size={19} strokeWidth={active ? 2.3 : 1.8} />,
    },
    {
      id: 'hot',
      label: 'Thịnh hành',
      icon: (active) => <Flame size={19} strokeWidth={active ? 2.3 : 1.8} />,
    },
    {
      id: 'library',
      label: 'Thư viện',
      icon: (active) => (
        <Bookmark
          size={19}
          strokeWidth={active ? 2.3 : 1.8}
          fill={active ? 'currentColor' : 'none'}
        />
      ),
    },
  ];

  // Foldable Outer / Short Landscape -> Vertical Leading Rail (per Apple iPhone Duo HIG)
  if (viewportMode === 'foldable-rail') {
    return (
      <nav className="apple-foldable-rail apple-glass-regular" aria-label="Điều hướng cạnh dọc">
        <button
          type="button"
          className="apple-rail-btn"
          aria-label="Mở danh mục"
          onClick={onOpenMenu}
        >
          <Menu size={19} strokeWidth={1.85} />
          <span className="apple-rail-label">Danh mục</span>
        </button>

        <div className="apple-rail-divider" aria-hidden="true" />

        {tabs.map((tab) => {
          const isActive = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              aria-current={isActive ? 'page' : undefined}
              className={`apple-rail-btn${isActive ? ' is-active' : ''}`}
              onClick={() => onSelectTab(tab.id)}
            >
              {tab.icon(isActive)}
              <span className="apple-rail-label">{tab.label}</span>
            </button>
          );
        })}

        <div className="apple-rail-divider" aria-hidden="true" />

        <button
          type="button"
          className="apple-rail-btn"
          aria-label="Tìm kiếm phim"
          onClick={onOpenSearch}
        >
          <Search size={19} strokeWidth={2} />
          <span className="apple-rail-label">Tìm</span>
        </button>
      </nav>
    );
  }

  // Phone Portrait -> Floating Liquid Glass Capsule + Detached Trailing Search Orb
  return (
    <>
      <div className="apple-scroll-fade-bottom" aria-hidden="true" />
      <div className="apple-phone-nav-dock">
        <nav className="apple-phone-capsule apple-glass-regular" aria-label="Điều hướng di động">
          {tabs.map((tab) => {
            const isActive = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                aria-current={isActive ? 'page' : undefined}
                className={`apple-phone-tab${isActive ? ' is-active' : ''}`}
                onClick={() => onSelectTab(tab.id)}
              >
                {tab.icon(isActive)}
                <span className="apple-phone-tab-label">{tab.label}</span>
              </button>
            );
          })}
        </nav>

        <button
          type="button"
          className="apple-phone-search-orb apple-glass-regular"
          aria-label="Tìm kiếm phim AI"
          onClick={onOpenSearch}
        >
          <Search size={21} strokeWidth={2.1} />
        </button>
      </div>
    </>
  );
}
