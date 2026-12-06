import { useEffect, useMemo, useState, useCallback, useRef } from 'react';
import { ChevronRight, Film as FilmIcon, RotateCcw, Trash2, Bookmark, History } from 'lucide-react';
import type { Film, FilterState } from './types/phimai';
import { useViewportClass } from './hooks/useViewportClass';
import { Header, type TopTabId } from './components/Header';
import { Sidebar } from './components/Sidebar';
import { MobileNav } from './components/MobileNav';
import { SearchSheet } from './components/SearchSheet';
import { HeroShowcase } from './components/HeroShowcase';
import { VideoCard } from './components/VideoCard';
import { WatchPage } from './components/WatchPage';
import { ChannelPage } from './components/ChannelPage';
import { ChannelsDirectoryPage } from './components/ChannelsDirectoryPage';
import { PersistentPlayer } from './components/PersistentPlayer';
import { BackendSetupNotice } from './components/BackendSetupNotice';
import {
  AppleButton,
  AppleEmptyState,
  AppleIconButton,
  AppleSegmentedControl,
  AppleSkeleton,
} from './components/AppleUI';
import {
  CAT_LABEL,
  GENRE_GROUPS,
  genreMatch,
  getEpisodeInfo,
  getSeriesEpisodes,
  stackSeriesForGrid,
  viewsNumber,
} from './utils/phimaiUtils';

const DEFAULT_FILTERS: FilterState = {
  query: '',
  cat: 'all',
  genre: 'all',
  fullOnly: false,
  mood: 'all',
  time: 'all',
  familyMode: false,
  sort: 'random',
  channel: '',
};

const FALLBACK_SEED_FILMS: Film[] = [
  {
    id: 'dqCGNrQ6N_o',
    rank: 9450,
    title: 'Phàm Nhân Tu Tiên: Đại Chiến Hư Thiên Điện (Trọn Bộ FULL 4K AI)',
    channel: 'Tiểu Hổ Tu Tiên',
    views: '428,500',
    dur: '4 giờ 15 phút FULL',
    cat: 'trung',
    tool: 'Seedance • Kling • Thuyết minh',
    blurb: 'Hàn Lập bước vào Hư Thiên Điện tranh đoạt Hư Thiên Đỉnh cùng quần hùng Nguyên Anh kỳ trong siêu phẩm hoạt hình 3D AI trọn bộ.',
    tags: ['tu tiên', 'huyền huyễn', 'trọn bộ'],
  },
  {
    id: 'WHzTarsWiXs',
    rank: 9448,
    title: 'THE LAST SIGNAL — Tín Hiệu Cuối Cùng Từ Sao Hỏa',
    channel: 'MYTHRA',
    views: '812,000',
    dur: '28 phút',
    cat: 'scifi',
    tool: 'Veo • Sora • Runway',
    blurb: 'Trạm nghiên cứu liên hành tinh mất liên lạc sau khi giải mã cấu trúc cổ đại dưới bề mặt Sao Hỏa.',
    tags: ['viễn tưởng', 'không gian'],
  },
  {
    id: 'gHVq_PRcpYc',
    rank: 9445,
    title: 'Hào Khí Đông A — Đại Chiến Bạch Đằng Giang (Phim Lịch Sử Việt Nam AI)',
    channel: 'Thước Phim Sử Việt',
    views: '654,200',
    dur: '42 phút FULL',
    cat: 'vietnam',
    tool: 'Veo • Kling • Lồng tiếng',
    blurb: 'Tái hiện trận thủy chiến Bạch Đằng lịch sử với hàng ngàn chiến thuyền và cọc gỗ dưới sự chỉ huy của Hưng Đạo Đại Vương.',
    tags: ['cổ trang', 'chiến thần', 'việt nam'],
  },
];

type RouteView = 'home' | 'watch' | 'channels' | 'channel' | 'library';

function parseRouteFromLocation(): {
  view: RouteView;
  videoId: string;
  t: number;
  channelId: string;
  channel: string;
  query: string;
  sort: FilterState['sort'];
  cat: string;
  genre: string;
  fullOnly: boolean;
} {
  const path = window.location.pathname || '/';
  const params = new URLSearchParams(window.location.search || '');
  const v = params.get('v') || '';
  const t = parseFloat(params.get('t') || '0') || 0;
  const channel = params.get('channel') || '';
  const query = params.get('q') || '';
  const rawSort = params.get('sort') || 'random';
  const validSorts: Array<FilterState['sort']> = ['random', 'new', 'hot', 'topview', 'saved', 'history'];
  const sort: FilterState['sort'] = validSorts.includes(rawSort as FilterState['sort'])
    ? (rawSort as FilterState['sort'])
    : 'random';
  const cat = params.get('cat') || 'all';
  const genre = params.get('genre') || 'all';
  const fullOnly = params.get('full') === '1' || params.get('full') === 'true';

  if (path === '/watch' && v) {
    return {
      view: 'watch',
      videoId: v,
      t,
      channelId: '',
      channel: '',
      query: '',
      sort: 'random',
      cat: 'all',
      genre: 'all',
      fullOnly: false,
    };
  }
  if (path === '/channels') {
    return {
      view: 'channels',
      videoId: '',
      t: 0,
      channelId: '',
      channel: '',
      query: '',
      sort: 'random',
      cat: 'all',
      genre: 'all',
      fullOnly: false,
    };
  }
  if (path.startsWith('/channel/')) {
    const seg = path.slice('/channel/'.length).replace(/\/+$/, '');
    let decoded = seg;
    try {
      decoded = decodeURIComponent(seg);
    } catch {
      // ignore
    }
    if (decoded) {
      return {
        view: 'channel',
        videoId: '',
        t: 0,
        channelId: decoded,
        channel: '',
        query: '',
        sort: 'random',
        cat: 'all',
        genre: 'all',
        fullOnly: false,
      };
    }
  }
  if (path === '/library' || sort === 'saved' || sort === 'history') {
    return {
      view: 'library',
      videoId: '',
      t: 0,
      channelId: '',
      channel,
      query,
      sort: sort === 'history' ? 'history' : 'saved',
      cat: 'all',
      genre: 'all',
      fullOnly: false,
    };
  }
  return { view: 'home', videoId: '', t: 0, channelId: '', channel, query, sort, cat, genre, fullOnly };
}

export function App() {
  const viewport = useViewportClass();
  const initialRoute = useMemo(() => parseRouteFromLocation(), []);

  const [allFilms, setAllFilms] = useState<Film[]>(FALLBACK_SEED_FILMS);
  const [loading, setLoading] = useState(true);
  const [shownCount, setShownCount] = useState(24);
  const [filters, setFiltersState] = useState<FilterState>(() => ({
    ...DEFAULT_FILTERS,
    channel: initialRoute.channel,
    query: initialRoute.query,
    sort: initialRoute.sort,
    cat: initialRoute.cat,
    genre: initialRoute.genre,
    fullOnly: initialRoute.fullOnly,
  }));

  const [routeView, setRouteView] = useState<RouteView>(initialRoute.view);
  const [channelRouteId, setChannelRouteId] = useState<string>(initialRoute.channelId);
  const [watchVideoId, setWatchVideoId] = useState<string>(initialRoute.videoId);
  const [watchInitialTime, setWatchInitialTime] = useState<number>(initialRoute.t);
  const [activeFilm, setActiveFilm] = useState<Film | null>(() => {
    if (initialRoute.videoId) {
      return (
        FALLBACK_SEED_FILMS.find((f) => f.id === initialRoute.videoId) || {
          id: initialRoute.videoId,
          rank: 0,
          title: 'Đang tải phim AI...',
          channel: 'PhimAI',
          views: '0',
          dur: '',
          cat: 'fantasy',
          tool: 'AI',
          blurb: '',
          tags: [],
        }
      );
    }
    return null;
  });

  // Player shared runtime state
  const [currentPlaySec, setCurrentPlaySec] = useState<number>(0);
  const [externalSeekSec, setExternalSeekSec] = useState<{ sec: number; nonce: number } | null>(null);
  const [sleepMinutes, setSleepMinutes] = useState<number>(0);

  // Adaptive navigation states
  const [isSidebarOpen, setIsSidebarOpen] = useState<boolean>(() =>
    typeof window !== 'undefined' && initialRoute.view !== 'watch' ? window.innerWidth >= 1180 : false
  );
  const [isSearchSheetOpen, setIsSearchSheetOpen] = useState(false);

  // Catalog metadata
  const [manifestCategories, setManifestCategories] = useState<Record<string, number>>({});
  const [onlineCount, setOnlineCount] = useState(48);
  const [backendConfigured, setBackendConfigured] = useState(true);
  const [hotCounts, setHotCounts] = useState<Record<string, number>>({});
  const [ratings, setRatings] = useState<Record<string, { s: number; n: number }>>({});

  // User Saved & History
  const [savedIds, setSavedIds] = useState<Set<string>>(() => {
    try {
      const raw = JSON.parse(localStorage.getItem('phimaihot_saved') || '[]');
      return new Set(Array.isArray(raw) ? raw : []);
    } catch {
      return new Set();
    }
  });
  const [historyIds, setHistoryIds] = useState<string[]>(() => {
    try {
      const raw = JSON.parse(localStorage.getItem('phimaihot_history') || '[]');
      return Array.isArray(raw) ? raw : [];
    } catch {
      return [];
    }
  });
  const [confirmClearHistory, setConfirmClearHistory] = useState(false);

  const chipBarRef = useRef<HTMLDivElement>(null);
  const loadMoreTriggerRef = useRef<HTMLDivElement>(null);

  // Close overlay drawer automatically when resizing down out of desktop
  const prevViewportModeRef = useRef(viewport.mode);
  useEffect(() => {
    const prevMode = prevViewportModeRef.current;
    prevViewportModeRef.current = viewport.mode;
    if (prevMode === 'desktop' && viewport.mode !== 'desktop') {
      setIsSidebarOpen(false);
    } else if (prevMode !== 'desktop' && viewport.mode === 'desktop' && routeView !== 'watch') {
      setIsSidebarOpen(true);
    }
  }, [viewport.mode, routeView]);

  // Desktop Cmd+\ / Ctrl+\ shortcut for sidebar toggle
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key === '\\') {
        e.preventDefault();
        setIsSidebarOpen((v) => !v);
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  // Sleep timer shutdown
  useEffect(() => {
    if (sleepMinutes <= 0) return;
    const timer = setTimeout(() => {
      const vid = document.querySelector('#persistent-player-host video') as HTMLVideoElement | null;
      const aud = document.querySelector('#persistent-player-host audio') as HTMLAudioElement | null;
      vid?.pause();
      aud?.pause();
      setSleepMinutes(0);
    }, sleepMinutes * 60 * 1000);
    return () => clearTimeout(timer);
  }, [sleepMinutes]);

  const mergeFilmsIntoCatalog = useCallback((incoming: Film[]) => {
    if (!Array.isArray(incoming) || incoming.length === 0) return;
    setAllFilms((prev) => {
      const byId = new Map<string, Film>();
      for (const f of prev) if (f?.id) byId.set(f.id, f);
      let changed = false;
      for (const f of incoming) {
        if (!f?.id) continue;
        const ex = byId.get(f.id);
        if (!ex) {
          changed = true;
          byId.set(f.id, { ...f, tags: Array.isArray(f.tags) ? f.tags : [] });
        } else if (
          ex.rank !== f.rank ||
          ex.title !== f.title ||
          (f.blurbLong && f.blurbLong !== ex.blurbLong)
        ) {
          changed = true;
          byId.set(f.id, {
            ...ex,
            ...f,
            blurbLong: f.blurbLong || ex.blurbLong,
            tags: f.tags?.length ? f.tags : ex.tags || [],
          });
        }
      }
      if (!changed && prev.length > FALLBACK_SEED_FILMS.length) {
        return prev;
      }
      return Array.from(byId.values()).sort((a, b) => b.rank - a.rank);
    });
  }, []);

  const syncLatestCatalog = useCallback(async () => {
    try {
      const [mfRes, latestRes] = await Promise.allSettled([
        fetch('/api/manifest', { cache: 'no-store' }).then((r) => (r.ok ? r.json() : null)),
        fetch('/api/films?limit=60&page=1&sort=new', { cache: 'no-store' }).then((r) => (r.ok ? r.json() : null)),
      ]);
      if (mfRes.status === 'fulfilled' && mfRes.value?.cats) {
        setManifestCategories(mfRes.value.cats);
      }
      if (latestRes.status === 'fulfilled' && Array.isArray(latestRes.value?.items)) {
        mergeFilmsIntoCatalog(latestRes.value.items as Film[]);
      }
    } catch {
      // ignore transient poll failures
    }
  }, [mergeFilmsIntoCatalog]);

  useEffect(() => {
    let cancelled = false;
    let lastSyncAt = Date.now();

    async function boot() {
      try {
        const [mfRes, initialRes] = await Promise.allSettled([
          fetch('/api/manifest').then((r) => (r.ok ? r.json() : null)),
          fetch('/api/films?limit=60&page=1').then((r) => (r.ok ? r.json() : null)),
        ]);

        if (!cancelled && mfRes.status === 'fulfilled' && mfRes.value?.cats) {
          setManifestCategories(mfRes.value.cats);
        }

        if (!cancelled && initialRes.status === 'fulfilled' && initialRes.value?.items) {
          mergeFilmsIntoCatalog(initialRes.value.items as Film[]);
        }
      } finally {
        if (!cancelled) setLoading(false);
      }

      Promise.allSettled([
        fetch('/api/stats').then((r) => (r.ok ? r.json() : null)),
        fetch('/api/hot').then((r) => (r.ok ? r.json() : null)),
        fetch('/api/ratings').then((r) => (r.ok ? r.json() : null)),
        fetch('/api/health').then((r) => (r.ok ? r.json() : null)),
      ]).then((res) => {
        if (cancelled) return;
        const [st, ht, rt, hl] = res;
        if (st.status === 'fulfilled' && st.value?.online) setOnlineCount(Number(st.value.online));
        if (ht.status === 'fulfilled' && ht.value?.counts) setHotCounts(ht.value.counts);
        if (rt.status === 'fulfilled' && rt.value?.ratings) setRatings(rt.value.ratings);
        if (hl.status === 'fulfilled' && hl.value && typeof hl.value.backendConfigured === 'boolean') {
          setBackendConfigured(hl.value.backendConfigured);
        }
      });

      try {
        const fullRes = await fetch('/api/films?limit=10000&page=1');
        if (fullRes.ok) {
          const fullJson = await fullRes.json();
          if (!cancelled && Array.isArray(fullJson.items)) {
            mergeFilmsIntoCatalog(fullJson.items);
          }
        }
      } catch {
        // ignore
      }
    }

    void boot();

    const timer = window.setInterval(() => {
      if (cancelled || document.visibilityState === 'hidden') return;
      lastSyncAt = Date.now();
      void syncLatestCatalog();
    }, 45_000);

    const onVisibility = () => {
      if (cancelled || document.visibilityState !== 'visible') return;
      if (Date.now() - lastSyncAt >= 15_000) {
        lastSyncAt = Date.now();
        void syncLatestCatalog();
      }
    };
    document.addEventListener('visibilitychange', onVisibility);

    return () => {
      cancelled = true;
      window.clearInterval(timer);
      document.removeEventListener('visibilitychange', onVisibility);
    };
  }, [mergeFilmsIntoCatalog, syncLatestCatalog]);

  useEffect(() => {
    if (!watchVideoId) return;
    const match = allFilms.find((f) => f.id === watchVideoId);
    if (match) {
      setActiveFilm(match);
    } else if (!activeFilm || activeFilm.id !== watchVideoId) {
      fetch(`/api/films/${encodeURIComponent(watchVideoId)}`)
        .then((r) => (r.ok ? r.json() : null))
        .then((data) => {
          if (data?.id) setActiveFilm(data as Film);
        })
        .catch(() => {});
    }
  }, [watchVideoId, allFilms]);

  useEffect(() => {
    const onPopState = () => {
      const parsed = parseRouteFromLocation();
      if (parsed.view === 'watch' && parsed.videoId) {
        setRouteView('watch');
        setWatchVideoId(parsed.videoId);
        setWatchInitialTime(parsed.t);
        const found = allFilms.find((f) => f.id === parsed.videoId);
        if (found) setActiveFilm(found);
      } else if (parsed.view === 'channels') {
        setRouteView('channels');
      } else if (parsed.view === 'channel' && parsed.channelId) {
        setRouteView('channel');
        setChannelRouteId(parsed.channelId);
      } else if (parsed.view === 'library') {
        setRouteView('library');
        setFiltersState((prev) => ({ ...prev, sort: parsed.sort }));
      } else {
        setRouteView('home');
        setFiltersState((prev) => ({
          ...prev,
          sort: parsed.sort,
          cat: parsed.cat,
          genre: parsed.genre,
          fullOnly: parsed.fullOnly,
          query: parsed.query,
          channel: parsed.channel,
        }));
      }
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, [allFilms]);

  const setFilters = useCallback((patch: Partial<FilterState>) => {
    setFiltersState((prev) => ({ ...prev, ...patch }));
    setShownCount(24);
  }, []);

  const recordHistory = useCallback((filmId: string) => {
    setHistoryIds((prev) => {
      const next = [filmId, ...prev.filter((id) => id !== filmId)].slice(0, 30);
      try {
        localStorage.setItem('phimaihot_history', JSON.stringify(next));
      } catch {
        // ignore
      }
      return next;
    });
  }, []);

  const clearHistory = useCallback(() => {
    setHistoryIds([]);
    setConfirmClearHistory(false);
    try {
      localStorage.removeItem('phimaihot_history');
    } catch {
      // ignore
    }
  }, []);

  const handleOpenWatch = useCallback(
    (picked: Film, seekSec = 0) => {
      const film = picked.stackedEpisodes?.[0] ?? picked;
      setIsSidebarOpen(false);
      setActiveFilm(film);
      setWatchVideoId(film.id);
      setWatchInitialTime(seekSec);
      setRouteView('watch');
      recordHistory(film.id);
      const url = `/watch?v=${encodeURIComponent(film.id)}${seekSec > 0 ? `&t=${Math.floor(seekSec)}` : ''}`;
      if (`${window.location.pathname}${window.location.search}` !== url) {
        window.history.pushState({ view: 'watch', videoId: film.id }, '', url);
      }
      window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
    },
    [recordHistory]
  );

  const handleOpenChannel = useCallback((channelName: string) => {
    if (!channelName) return;
    setChannelRouteId(channelName);
    setRouteView('channel');
    if (window.innerWidth < 1180) setIsSidebarOpen(false);
    const url = `/channel/${encodeURIComponent(channelName)}`;
    if (window.location.pathname !== url) {
      window.history.pushState({ view: 'channel', channelId: channelName }, '', url);
    }
    window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
  }, []);

  const handleOpenChannels = useCallback(() => {
    setRouteView('channels');
    if (window.innerWidth < 1180) setIsSidebarOpen(false);
    if (window.location.pathname !== '/channels') {
      window.history.pushState({ view: 'channels' }, '', '/channels');
    }
    window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
  }, []);

  const handleOpenLibrary = useCallback(
    (tab: 'saved' | 'history' = 'saved') => {
      setConfirmClearHistory(false);
      setFilters({ sort: tab, cat: 'all', genre: 'all', fullOnly: false, channel: '', query: '' });
      setRouteView('library');
      if (window.innerWidth < 1180) setIsSidebarOpen(false);
      const url = `/?sort=${tab}`;
      if (`${window.location.pathname}${window.location.search}` !== url) {
        window.history.pushState({ view: 'library', tab }, '', url);
      }
      window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
    },
    [setFilters]
  );

  const handleGoHome = useCallback((targetUrl = '/') => {
    setRouteView('home');
    setIsSidebarOpen(window.innerWidth >= 1180);
    if (`${window.location.pathname}${window.location.search}` !== targetUrl) {
      window.history.pushState({ view: 'home' }, '', targetUrl);
    }
    window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
  }, []);

  const handleSelectTopTab = useCallback(
    (tab: TopTabId) => {
      if (tab === 'home') {
        setFilters(DEFAULT_FILTERS);
        handleGoHome('/');
      } else if (tab === 'channels') {
        handleOpenChannels();
      } else if (tab === 'hot') {
        setFilters({ ...DEFAULT_FILTERS, sort: 'hot' });
        handleGoHome('/?sort=hot');
      } else if (tab === 'library') {
        handleOpenLibrary(filters.sort === 'history' ? 'history' : 'saved');
      }
    },
    [setFilters, handleGoHome, handleOpenChannels, handleOpenLibrary, filters.sort]
  );

  const toggleSave = useCallback((id: string) => {
    setSavedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      try {
        localStorage.setItem('phimaihot_saved', JSON.stringify(Array.from(next)));
      } catch {
        // ignore
      }
      return next;
    });
  }, []);

  const filteredFilms = useMemo(() => {
    const q = filters.query.trim().toLowerCase();
    let list = allFilms.filter((f) => {
      if (filters.familyMode && f.adult) return false;
      if (filters.cat !== 'all' && f.cat !== filters.cat) return false;
      if (filters.genre !== 'all' && !genreMatch(f, filters.genre)) return false;
      if (filters.fullOnly && !/full|trọn/i.test(f.dur || '')) return false;
      if (filters.channel && f.channel !== filters.channel) return false;
      if ((routeView === 'library' && filters.sort === 'saved') || filters.sort === 'saved') {
        if (!savedIds.has(f.id)) return false;
      }
      if ((routeView === 'library' && filters.sort === 'history') || filters.sort === 'history') {
        if (!historyIds.includes(f.id)) return false;
      }
      if (q) {
        const hay = `${f.title} ${f.channel} ${f.blurb} ${(f.tags || []).join(' ')} ${f.tool}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    if (filters.sort === 'hot') {
      list = [...list].sort(
        (a, b) => (hotCounts[b.id] || 0) - (hotCounts[a.id] || 0) || viewsNumber(b) - viewsNumber(a)
      );
    } else if (filters.sort === 'topview') {
      list = [...list].sort((a, b) => viewsNumber(b) - viewsNumber(a));
    } else if (filters.sort === 'history') {
      const order = new Map(historyIds.map((id, idx) => [id, idx]));
      list = [...list].sort((a, b) => (order.get(a.id) ?? 999) - (order.get(b.id) ?? 999));
    } else {
      list = [...list].sort((a, b) => b.rank - a.rank);
    }

    return list;
  }, [allFilms, filters, routeView, savedIds, historyIds, hotCounts]);

  const gridFilms = useMemo(() => stackSeriesForGrid(filteredFilms), [filteredFilms]);
  const visibleFilms = useMemo(() => gridFilms.slice(0, shownCount), [gridFilms, shownCount]);
  const hasMore = shownCount < gridFilms.length;

  useEffect(() => {
    if ((routeView !== 'home' && routeView !== 'library') || !hasMore) return;
    const el = loadMoreTriggerRef.current;
    if (!el || typeof IntersectionObserver === 'undefined') return;
    const obs = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting) {
          setShownCount((c) => Math.min(gridFilms.length, c + 24));
        }
      },
      { rootMargin: '320px' }
    );
    obs.observe(el);
    return () => obs.disconnect();
  }, [routeView, hasMore, gridFilms.length]);

  const categories = useMemo(() => {
    if (Object.keys(manifestCategories).length > 0) return manifestCategories;
    const out: Record<string, number> = {};
    for (const f of allFilms) out[f.cat] = (out[f.cat] || 0) + 1;
    return out;
  }, [manifestCategories, allFilms]);

  const quickChips = [
    {
      id: 'all',
      label: 'Tất cả',
      active:
        filters.cat === 'all' &&
        filters.genre === 'all' &&
        filters.sort !== 'hot' &&
        !filters.fullOnly &&
        !filters.channel,
    },
    { id: 'hot', label: 'Đang thịnh hành', active: filters.sort === 'hot' },
    { id: 'full', label: 'Trọn bộ FULL', active: filters.fullOnly },
    { id: 'cat:ngan', label: 'Phim ngắn', active: filters.cat === 'ngan' },
    { id: 'cat:trung', label: CAT_LABEL.trung, active: filters.cat === 'trung' },
    { id: 'cat:hoathinh', label: CAT_LABEL.hoathinh, active: filters.cat === 'hoathinh' },
    { id: 'cat:fantasy', label: CAT_LABEL.fantasy, active: filters.cat === 'fantasy' },
    { id: 'cat:scifi', label: CAT_LABEL.scifi, active: filters.cat === 'scifi' },
    { id: 'cat:kinhdi', label: CAT_LABEL.kinhdi, active: filters.cat === 'kinhdi' },
    { id: 'cat:vietnam', label: CAT_LABEL.vietnam, active: filters.cat === 'vietnam' },
    ...GENRE_GROUPS.slice(0, 6).map((g) => ({
      id: `genre:${g.id}`,
      label: g.label,
      active: filters.genre === g.id,
    })),
  ];

  const handleChipClick = (chipId: string) => {
    if (chipId === 'all') {
      setFilters(DEFAULT_FILTERS);
    } else if (chipId === 'hot') {
      setFilters({ sort: filters.sort === 'hot' ? 'random' : 'hot' });
    } else if (chipId === 'full') {
      setFilters({ fullOnly: !filters.fullOnly });
    } else if (chipId.startsWith('cat:')) {
      const cat = chipId.slice(4);
      setFilters({ cat: filters.cat === cat ? 'all' : cat, genre: 'all' });
    } else if (chipId.startsWith('genre:')) {
      const g = chipId.slice(6);
      setFilters({ genre: filters.genre === g ? 'all' : g });
    }
  };

  const currentFilmIndex = useMemo(
    () =>
      activeFilm
        ? gridFilms.findIndex(
            (f) =>
              f.id === activeFilm.id ||
              Boolean(f.stackedEpisodes?.some((ep) => ep.id === activeFilm.id))
          )
        : -1,
    [activeFilm, gridFilms]
  );

  const activeSeriesEpisodes = useMemo(
    () => (activeFilm ? getSeriesEpisodes(activeFilm, allFilms) : []),
    [activeFilm, allFilms]
  );

  const fetchedSeriesIdsRef = useRef<Set<string>>(new Set());

  useEffect(() => {
    if (routeView !== 'watch' || !activeFilm) return;
    const epInfo = getEpisodeInfo(activeFilm.title, activeFilm.channel);
    if (epInfo.epNum === null && activeSeriesEpisodes.length < 2) return;
    const seriesCacheKey = epInfo.baseKey ? `${epInfo.baseKey}||${activeFilm.channel}` : activeFilm.id;
    if (fetchedSeriesIdsRef.current.has(seriesCacheKey)) return;
    fetchedSeriesIdsRef.current.add(seriesCacheKey);

    let cancelled = false;
    fetch(`/api/films/${encodeURIComponent(activeFilm.id)}/episodes`)
      .then((r) => (r.ok ? r.json() : null))
      .then((data) => {
        if (!cancelled && data?.ok && Array.isArray(data.episodes) && data.episodes.length > 0) {
          mergeFilmsIntoCatalog(data.episodes as Film[]);
        }
      })
      .catch(() => {});

    return () => {
      cancelled = true;
    };
  }, [
    routeView,
    activeFilm?.id,
    activeFilm?.title,
    activeFilm?.channel,
    activeSeriesEpisodes.length,
    mergeFilmsIntoCatalog,
  ]);

  const handleNextFilm = useCallback(() => {
    if (!activeFilm) return;
    if (activeSeriesEpisodes.length > 1) {
      const epIdx = activeSeriesEpisodes.findIndex((e) => e.id === activeFilm.id);
      if (epIdx >= 0 && epIdx + 1 < activeSeriesEpisodes.length) {
        const nextEp = activeSeriesEpisodes[epIdx + 1];
        try {
          localStorage.removeItem(`phimai_pos_${nextEp.id}`);
        } catch {
          // ignore
        }
        handleOpenWatch(nextEp, 0);
        return;
      }
    }

    if (gridFilms.length === 0) return;
    const sameSeriesIds = new Set(activeSeriesEpisodes.map((e) => e.id));
    const startIdx = currentFilmIndex >= 0 ? currentFilmIndex : -1;
    for (let offset = 1; offset <= gridFilms.length; offset++) {
      const cand = gridFilms[(startIdx + offset) % gridFilms.length];
      const candIds = cand.stackedEpisodes ? cand.stackedEpisodes.map((ep) => ep.id) : [cand.id];
      if (!candIds.includes(activeFilm.id) && !candIds.some((id) => sameSeriesIds.has(id))) {
        handleOpenWatch(cand, 0);
        return;
      }
    }
  }, [activeFilm, activeSeriesEpisodes, gridFilms, currentFilmIndex, handleOpenWatch]);

  const handlePrevFilm = useCallback(() => {
    if (!activeFilm) return;
    if (activeSeriesEpisodes.length > 1) {
      const epIdx = activeSeriesEpisodes.findIndex((e) => e.id === activeFilm.id);
      if (epIdx > 0) {
        handleOpenWatch(activeSeriesEpisodes[epIdx - 1], 0);
        return;
      }
    }
    if (gridFilms.length === 0) return;
    const prevIdx = currentFilmIndex > 0 ? currentFilmIndex - 1 : gridFilms.length - 1;
    handleOpenWatch(gridFilms[prevIdx], 0);
  }, [activeFilm, activeSeriesEpisodes, gridFilms, currentFilmIndex, handleOpenWatch]);

  const isWatchMode = routeView === 'watch' && Boolean(activeFilm);
  const activeTopTab: TopTabId =
    routeView === 'channels' || routeView === 'channel'
      ? 'channels'
      : routeView === 'library' || filters.sort === 'saved' || filters.sort === 'history'
        ? 'library'
        : filters.sort === 'hot'
          ? 'hot'
          : 'home';

  const isUnfilteredHome =
    routeView === 'home' &&
    !filters.query.trim() &&
    filters.cat === 'all' &&
    filters.genre === 'all' &&
    !filters.fullOnly &&
    !filters.channel &&
    filters.sort === 'random';

  const heroCandidates = useMemo(() => {
    const popularPool = allFilms.filter((f) => viewsNumber(f) >= 15_000);
    const source = popularPool.length >= 6 ? popularPool : allFilms;
    const sorted = [...source].sort(
      (a, b) =>
        (hotCounts[b.id] || 0) - (hotCounts[a.id] || 0) ||
        viewsNumber(b) - viewsNumber(a) ||
        b.rank - a.rank
    );
    return stackSeriesForGrid(sorted).slice(0, 8);
  }, [allFilms, hotCounts]);

  const mainClasses = [
    'apple-main',
    viewport.mode === 'desktop' && isSidebarOpen && !isWatchMode ? 'has-desktop-sidebar' : '',
    viewport.mode === 'phone' ? 'is-phone' : '',
    viewport.mode === 'foldable-rail' ? 'is-foldable-rail' : '',
    isWatchMode ? 'is-watch' : '',
  ]
    .filter(Boolean)
    .join(' ');

  return (
    <div style={{ minHeight: '100dvh', backgroundColor: 'var(--bg-canvas)', color: 'var(--label-primary)', position: 'relative' }}>
      <div className="apple-ambient-wash" aria-hidden="true" />
      <a href="#main-content" className="apple-skip-link">
        Chuyển đến nội dung chính
      </a>

      <Header
        viewportMode={viewport.mode}
        activeTab={activeTopTab}
        isWatchMode={isWatchMode}
        isSidebarOpen={isSidebarOpen}
        query={filters.query}
        onQueryChange={(q) => {
          setFilters({ query: q });
          if (routeView !== 'home' && q.trim()) handleGoHome();
        }}
        onSubmitSearch={(q) => {
          setFilters({ query: q });
          handleGoHome();
        }}
        onToggleSidebar={() => setIsSidebarOpen((v) => !v)}
        onOpenSearchSheet={() => setIsSearchSheetOpen(true)}
        onSelectTab={handleSelectTopTab}
        onOpenChannel={handleOpenChannel}
        allFilms={allFilms}
        onSelectFilm={(f) => handleOpenWatch(f)}
        onlineCount={onlineCount}
      />

      <Sidebar
        isOpen={isSidebarOpen}
        isOverlayMode={isWatchMode || viewport.mode !== 'desktop'}
        onClose={() => setIsSidebarOpen(false)}
        activeView={routeView}
        activeChannelName={channelRouteId}
        filters={filters}
        categories={categories}
        allFilms={allFilms}
        savedCount={savedIds.size}
        historyCount={historyIds.length}
        onSelectFilter={(patch) => setFilters(patch)}
        onGoHome={() => handleGoHome('/')}
        onOpenChannels={handleOpenChannels}
        onOpenChannel={handleOpenChannel}
        onOpenLibrary={handleOpenLibrary}
      />

      <main id="main-content" className={mainClasses}>
        {!backendConfigured && (
          <div className="apple-page-container" style={{ paddingBottom: 0 }}>
            <BackendSetupNotice />
          </div>
        )}

        {isWatchMode && activeFilm ? (
          <WatchPage
            film={activeFilm}
            allFilms={allFilms}
            currentTimeSec={currentPlaySec}
            saved={savedIds.has(activeFilm.id)}
            rating={ratings[activeFilm.id]}
            onToggleSave={toggleSave}
            onSelectFilm={(f) => handleOpenWatch(f)}
            onOpenChannel={handleOpenChannel}
            onBackHome={() => handleGoHome('/')}
            onFilterByPatch={(patch) => {
              setFilters(patch);
              handleGoHome('/');
            }}
            onSeekToSec={(sec) => setExternalSeekSec({ sec, nonce: Date.now() })}
            onRateSuccess={(id, nextRating) => setRatings((prev) => ({ ...prev, [id]: nextRating }))}
            onMergeFilms={mergeFilmsIntoCatalog}
          />
        ) : routeView === 'channels' ? (
          <ChannelsDirectoryPage
            onOpenChannel={handleOpenChannel}
            onBackHome={() => handleGoHome('/')}
          />
        ) : routeView === 'channel' && channelRouteId ? (
          <ChannelPage
            channelId={channelRouteId}
            allFilms={allFilms}
            savedIds={savedIds}
            onToggleSave={toggleSave}
            onOpenFilm={(f) => handleOpenWatch(f)}
            onOpenChannel={handleOpenChannel}
            onBackHome={() => handleGoHome('/')}
            onOpenDirectory={handleOpenChannels}
          />
        ) : routeView === 'library' ? (
          <div className="apple-page-container">
            <div className="phimai-screening-bar">
              <div className="phimai-home-heading-group">
                <h1 className="phimai-home-heading">Thư viện của bạn</h1>
                <span className="phimai-home-count phimai-tabular">
                  {gridFilms.length.toLocaleString('vi-VN')} phim
                </span>
              </div>

              <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
                <AppleSegmentedControl
                  size={viewport.mode === 'phone' ? 'sm' : 'md'}
                  label="Chế độ thư viện"
                  value={filters.sort === 'history' ? 'history' : 'saved'}
                  onChange={(nextTab) => handleOpenLibrary(nextTab)}
                  options={[
                    { value: 'saved', label: `Đã lưu (${savedIds.size})` },
                    { value: 'history', label: `Lịch sử (${historyIds.length})` },
                  ]}
                />

                {filters.sort === 'history' && historyIds.length > 0 && (
                  confirmClearHistory ? (
                    <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                      <AppleButton
                        variant="primary"
                        size="sm"
                        pill
                        label="Xác nhận xóa"
                        onClick={clearHistory}
                      />
                      <AppleButton
                        variant="secondary"
                        size="sm"
                        pill
                        label="Hủy"
                        onClick={() => setConfirmClearHistory(false)}
                      />
                    </div>
                  ) : (
                    <AppleButton
                      variant="secondary"
                      size="sm"
                      pill
                      label="Xóa lịch sử"
                      icon={<Trash2 size={14} strokeWidth={2} />}
                      onClick={() => setConfirmClearHistory(true)}
                    />
                  )
                )}
              </div>
            </div>

            {visibleFilms.length === 0 ? (
              <div style={{ padding: '40px 8px' }}>
                <AppleEmptyState
                  icon={
                    filters.sort === 'history' ? (
                      <History size={28} strokeWidth={1.8} />
                    ) : (
                      <Bookmark size={28} strokeWidth={1.8} />
                    )
                  }
                  title={
                    filters.sort === 'history'
                      ? 'Chưa có lịch sử xem'
                      : 'Chưa có phim đã lưu'
                  }
                  description={
                    filters.sort === 'history'
                      ? 'Các bộ phim AI bạn mở xem sẽ tự động xuất hiện tại đây để tiếp tục bất cứ lúc nào.'
                      : 'Nhấn biểu tượng lưu trên thẻ phim hoặc trong trang xem để đưa vào danh sách Xem sau.'
                  }
                  actions={
                    <AppleButton
                      variant="primary"
                      size="md"
                      pill
                      label="Khám phá kho phim"
                      onClick={() => handleSelectTopTab('home')}
                    />
                  }
                />
              </div>
            ) : (
              <>
                <div className="phimai-video-grid">
                  {visibleFilms.map((film) => (
                    <VideoCard
                      key={film.id}
                      film={film}
                      saved={savedIds.has(film.id)}
                      onToggleSave={toggleSave}
                      onOpenFilm={(f) => handleOpenWatch(f)}
                      onFilterChannel={(ch) => handleOpenChannel(ch)}
                    />
                  ))}
                </div>
                {hasMore && (
                  <div ref={loadMoreTriggerRef} style={{ padding: '24px 0', textAlign: 'center' }}>
                    <AppleButton
                      variant="secondary"
                      size="md"
                      pill
                      label={`Tải thêm (${gridFilms.length - visibleFilms.length} phim)`}
                      onClick={() => setShownCount((c) => c + 30)}
                    />
                  </div>
                )}
              </>
            )}
          </div>
        ) : (
          <div className="apple-page-container">
            {isUnfilteredHome && heroCandidates.length > 0 && (
              <HeroShowcase
                films={heroCandidates}
                savedIds={savedIds}
                onOpenFilm={(f) => handleOpenWatch(f)}
                onToggleSave={toggleSave}
              />
            )}

            <div className="phimai-screening-bar">
              <div className="phimai-home-heading-group">
                <h1 className="phimai-home-heading">
                  {filters.channel
                    ? filters.channel
                    : filters.sort === 'hot' && filters.cat === 'all'
                      ? 'Đang Thịnh Hành'
                      : filters.cat !== 'all'
                        ? CAT_LABEL[filters.cat] || filters.cat
                        : 'Kho Phim AI Chọn Lọc'}
                </h1>
                <span className="phimai-home-count phimai-tabular">
                  {gridFilms.length.toLocaleString('vi-VN')} tựa phim
                </span>
              </div>

              <AppleSegmentedControl
                size={viewport.mode === 'phone' ? 'sm' : 'md'}
                label="Sắp xếp danh sách phim"
                value={
                  filters.sort === 'hot' || filters.sort === 'new' || filters.sort === 'topview'
                    ? filters.sort
                    : 'random'
                }
                onChange={(nextSort) => setFilters({ sort: nextSort })}
                options={[
                  { value: 'random', label: 'Đề xuất' },
                  { value: 'hot', label: 'Thịnh hành' },
                  { value: 'new', label: 'Mới nhất' },
                  { value: 'topview', label: 'Nhiều xem' },
                ]}
              />
            </div>

            <div className="phimai-chip-rail-wrap">
              <div ref={chipBarRef} className="phimai-chip-rail">
                {quickChips.map((chip) => (
                  <button
                    type="button"
                    key={chip.id}
                    onClick={() => handleChipClick(chip.id)}
                    className={`phimai-filter-chip${chip.active ? ' is-active' : ''}`}
                  >
                    {chip.label}
                  </button>
                ))}
                {filters.channel && (
                  <button
                    type="button"
                    onClick={() => setFilters({ channel: '' })}
                    className="phimai-filter-chip is-active"
                  >
                    Kênh: {filters.channel} ✕
                  </button>
                )}
              </div>

              {viewport.mode !== 'phone' && (
                <AppleIconButton
                  variant="secondary"
                  size="sm"
                  label="Cuộn thêm thể loại"
                  onClick={() => chipBarRef.current?.scrollBy({ left: 240, behavior: 'smooth' })}
                  icon={<ChevronRight size={16} strokeWidth={2} />}
                />
              )}
            </div>

            {(filters.query || filters.channel || filters.cat !== 'all' || filters.genre !== 'all' || filters.fullOnly) && (
              <div
                style={{
                  marginBottom: '16px',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  flexWrap: 'wrap',
                  gap: '10px',
                }}
              >
                <span className="phimai-tabular" style={{ fontSize: '13.5px', color: 'var(--label-secondary)' }}>
                  Hiển thị <strong style={{ color: 'var(--label-primary)' }}>{gridFilms.length}</strong> bộ phim
                  {filters.channel ? ` từ kênh "${filters.channel}"` : ''}
                  {filters.query ? ` cho "${filters.query}"` : ''}
                </span>
                <AppleButton
                  variant="ghost"
                  size="sm"
                  pill
                  label="Đặt lại bộ lọc"
                  icon={<RotateCcw size={14} strokeWidth={2} />}
                  onClick={() => setFilters(DEFAULT_FILTERS)}
                />
              </div>
            )}

            {loading && visibleFilms.length === 0 ? (
              <div className="phimai-video-grid">
                {Array.from({ length: 12 }).map((_, i) => (
                  <div key={i} className="phimai-card">
                    <AppleSkeleton width="100%" height={172} radius={12} />
                    <div style={{ display: 'flex', gap: '10px', marginTop: '10px' }}>
                      <AppleSkeleton width={36} height={36} radius="50%" />
                      <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: '8px' }}>
                        <AppleSkeleton width="90%" height={15} radius={6} />
                        <AppleSkeleton width="62%" height={12} radius={6} />
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            ) : visibleFilms.length === 0 ? (
              <div style={{ padding: '36px 8px' }}>
                <AppleEmptyState
                  icon={<FilmIcon size={30} strokeWidth={1.8} />}
                  title="Không tìm thấy phim phù hợp"
                  description="Thử từ khóa khác hoặc đặt lại bộ lọc để quay về toàn bộ danh mục phim AI."
                  actions={
                    <AppleButton
                      variant="primary"
                      size="md"
                      pill
                      label={`Xem toàn bộ ${allFilms.length} phim`}
                      onClick={() => setFilters(DEFAULT_FILTERS)}
                    />
                  }
                />
              </div>
            ) : (
              <>
                <div className="phimai-video-grid">
                  {visibleFilms.map((film) => (
                    <VideoCard
                      key={film.id}
                      film={film}
                      saved={savedIds.has(film.id)}
                      onToggleSave={toggleSave}
                      onOpenFilm={(f) => handleOpenWatch(f)}
                      onFilterChannel={(ch) => handleOpenChannel(ch)}
                    />
                  ))}
                </div>
                {hasMore && (
                  <div ref={loadMoreTriggerRef} style={{ padding: '26px 0', textAlign: 'center' }}>
                    <AppleButton
                      variant="secondary"
                      size="md"
                      pill
                      label={`Tải thêm phim (${gridFilms.length - visibleFilms.length} phim còn lại)`}
                      onClick={() => setShownCount((c) => c + 30)}
                    />
                  </div>
                )}
              </>
            )}
          </div>
        )}
      </main>

      <MobileNav
        viewportMode={viewport.mode}
        activeTab={activeTopTab}
        isWatchMode={isWatchMode}
        onSelectTab={handleSelectTopTab}
        onOpenSearch={() => setIsSearchSheetOpen(true)}
        onOpenMenu={() => setIsSidebarOpen(true)}
      />

      <SearchSheet
        isOpen={isSearchSheetOpen}
        query={filters.query}
        allFilms={allFilms}
        onQueryChange={(q) => setFilters({ query: q })}
        onSubmitSearch={(q) => {
          setFilters({ query: q });
          handleGoHome('/');
        }}
        onSelectFilm={(f) => handleOpenWatch(f)}
        onOpenChannel={(ch) => handleOpenChannel(ch)}
        onClose={() => setIsSearchSheetOpen(false)}
      />

      <PersistentPlayer
        activeFilm={activeFilm}
        isWatchPage={isWatchMode}
        viewportMode={viewport.mode}
        initialTimeSec={watchInitialTime}
        sleepMinutes={sleepMinutes}
        onSelectSleepMinutes={setSleepMinutes}
        onNext={handleNextFilm}
        onPrev={handlePrevFilm}
        onVideoEnd={handleNextFilm}
        onTimeUpdate={setCurrentPlaySec}
        onExpandToWatch={(f, cur) => handleOpenWatch(f, cur)}
        onCloseMiniPlayer={() => {
          setActiveFilm(null);
          setWatchVideoId('');
        }}
        externalSeekSec={externalSeekSec}
      />
    </div>
  );
}

export default App;
