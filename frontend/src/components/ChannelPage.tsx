import React, { useState, useEffect, useCallback, useMemo } from 'react';
import {
  Film as FilmIcon,
  CheckCircle2,
  ListVideo,
  Info,
  BadgeCheck,
  UserPlus,
  Check,
  Share2,
  ArrowLeft,
  Play,
  Search,
  X,
} from 'lucide-react';
import type { ChannelDetailResponse, Film } from '../types/phimai';
import {
  fetchChannelDetail,
  isChannelSubscribed,
  toggleChannelSubscription,
  SUBSCRIPTIONS_EVENT,
} from '../services/streamService';
import { VideoCard } from './VideoCard';
import { CAT_LABEL, formatViewsVN, getThumbUrl } from '../utils/phimaiUtils';
import {
  AppleAvatar,
  AppleBadge,
  AppleButton,
  AppleEmptyState,
  AppleSegmentedControl,
  AppleSkeleton,
} from './AppleUI';

type ChannelTab = 'videos' | 'full' | 'playlists' | 'about' | 'search';
type ChannelSort = 'newest' | 'popular' | 'oldest';

interface ChannelPageProps {
  channelId: string;
  allFilms: Film[];
  savedIds: Set<string>;
  onToggleSave: (id: string) => void;
  onOpenFilm: (film: Film) => void;
  onOpenChannel: (channelName: string) => void;
  onBackHome: () => void;
  onOpenDirectory: () => void;
}

function formatSubscribers(count?: number): string {
  if (!count || count <= 0) return '';
  if (count >= 1_000_000) return `${(count / 1_000_000).toFixed(2)} Tr người đăng ký`;
  if (count >= 1_000) return `${(count / 1_000).toFixed(1)} N người đăng ký`;
  return `${count} người đăng ký`;
}

function formatTotalViewsCount(n?: number): string {
  if (!n || n <= 0) return '0 lượt xem';
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)} Tr lượt xem`;
  if (n >= 1_000) return `${Math.round(n / 1_000).toLocaleString('vi-VN')} N lượt xem`;
  return `${n.toLocaleString('vi-VN')} lượt xem`;
}

function hashChannelColor(name: string): string {
  const palette = [
    'linear-gradient(135deg, #9e0610, #1c1c1e)',
    'linear-gradient(135deg, #243b6b, #121216)',
    'linear-gradient(135deg, #43286b, #1c1c1e)',
    'linear-gradient(135deg, #0d5c46, #121216)',
    'linear-gradient(135deg, #6b4c14, #1c1c1e)',
    'linear-gradient(135deg, #164863, #121216)',
  ];
  let sum = 0;
  for (let i = 0; i < name.length; i++) sum += name.charCodeAt(i);
  return palette[sum % palette.length];
}

export function ChannelPage({
  channelId,
  allFilms,
  savedIds,
  onToggleSave,
  onOpenFilm,
  onOpenChannel,
  onBackHome,
  onOpenDirectory,
}: ChannelPageProps) {
  const decodedId = useMemo(() => {
    try {
      return decodeURIComponent(channelId);
    } catch {
      return channelId;
    }
  }, [channelId]);

  const [channel, setChannel] = useState<ChannelDetailResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [activeTab, setActiveTab] = useState<ChannelTab>('videos');
  const [sortBy, setSortBy] = useState<ChannelSort>('newest');
  const [searchInput, setSearchInput] = useState('');
  const [submittedSearch, setSubmittedSearch] = useState('');
  const [subscribed, setSubscribed] = useState(false);
  const [copiedToast, setCopiedToast] = useState(false);
  const [expandedPlaylistId, setExpandedPlaylistId] = useState<string | null>(null);
  const [isMobile, setIsMobile] = useState(() =>
    typeof window !== 'undefined' ? window.innerWidth <= 680 : false
  );

  useEffect(() => {
    const check = () => setIsMobile(window.innerWidth <= 680);
    window.addEventListener('resize', check);
    return () => window.removeEventListener('resize', check);
  }, []);

  useEffect(() => {
    setActiveTab('videos');
    setSortBy('newest');
    setSearchInput('');
    setSubmittedSearch('');
    setExpandedPlaylistId(null);
    window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
  }, [decodedId]);

  const loadChannel = useCallback(async () => {
    setLoading(true);
    try {
      const data = await fetchChannelDetail(decodedId, {
        sort: sortBy,
        tab: activeTab === 'full' ? 'full' : 'videos',
        q: activeTab === 'search' ? submittedSearch : '',
      });
      if (data) {
        setChannel(data);
        setSubscribed(isChannelSubscribed(data.name));
      } else {
        setChannel(null);
      }
    } catch {
      setChannel(null);
    } finally {
      setLoading(false);
    }
  }, [decodedId, sortBy, activeTab, submittedSearch]);

  useEffect(() => {
    void loadChannel();
  }, [loadChannel]);

  useEffect(() => {
    const syncSub = () => {
      const name = channel?.name || decodedId;
      setSubscribed(isChannelSubscribed(name));
    };
    window.addEventListener(SUBSCRIPTIONS_EVENT, syncSub);
    return () => window.removeEventListener(SUBSCRIPTIONS_EVENT, syncSub);
  }, [channel?.name, decodedId]);

  const fallbackFilms = useMemo(() => {
    const targetLower = decodedId.toLowerCase();
    return allFilms.filter((f) => f.channel?.toLowerCase() === targetLower);
  }, [allFilms, decodedId]);

  const displayName = channel?.name || fallbackFilms[0]?.channel || decodedId;
  const displayFilms = channel?.films || fallbackFilms;
  const bannerImage =
    channel?.bannerUrl ||
    channel?.banner ||
    (displayFilms[0] ? getThumbUrl(displayFilms[0].id) : '');
  const avatarImage = channel?.avatarUrl || '';
  const playlists = channel?.playlists || [];

  const handleToggleSub = () => {
    const res = toggleChannelSubscription({
      name: displayName,
      authorId: channel?.authorId,
      thumbnail: channel?.avatarUrl || channel?.thumbnail,
    });
    setSubscribed(res.subscribed);
  };

  const handleSearchSubmit = (e?: React.FormEvent) => {
    e?.preventDefault();
    const q = searchInput.trim();
    if (!q) {
      setSubmittedSearch('');
      if (activeTab === 'search') setActiveTab('videos');
      return;
    }
    setSubmittedSearch(q);
    setActiveTab('search');
  };

  const handleShare = async () => {
    const shareUrl = `${window.location.origin}/channel/${encodeURIComponent(displayName)}`;
    try {
      await navigator.clipboard.writeText(shareUrl);
      setCopiedToast(true);
      setTimeout(() => setCopiedToast(false), 2000);
    } catch {
      // ignore
    }
  };

  if (loading && !channel && fallbackFilms.length === 0) {
    return (
      <div className="apple-page-container">
        <AppleSkeleton width="100%" height={180} radius={20} />
        <div style={{ display: 'flex', alignItems: 'center', gap: '16px', margin: '20px 0 24px' }}>
          <AppleSkeleton width={72} height={72} radius="50%" />
          <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: '10px' }}>
            <AppleSkeleton width={240} height={24} radius={8} />
            <AppleSkeleton width={180} height={14} radius={8} />
          </div>
        </div>
        <div className="phimai-video-grid">
          {Array.from({ length: 8 }).map((_, i) => (
            <AppleSkeleton key={i} width="100%" height={200} radius={16} />
          ))}
        </div>
      </div>
    );
  }

  if (!loading && !channel && fallbackFilms.length === 0) {
    return (
      <div className="apple-page-container" style={{ paddingTop: '48px' }}>
        <AppleEmptyState
          icon={<FilmIcon size={32} strokeWidth={1.8} />}
          title={`Không tìm thấy kênh "${decodedId}"`}
          description="Kênh này chưa có trong kho PhimAI hoặc đã thay đổi tên."
          actions={
            <>
              <AppleButton variant="primary" pill label="Khám phá tất cả kênh" onClick={onOpenDirectory} />
              <AppleButton variant="secondary" pill label="Về trang chủ" onClick={onBackHome} />
            </>
          }
        />
      </div>
    );
  }

  const tabs: Array<{ id: ChannelTab; label: string; icon: React.ReactNode; count?: number }> = [
    { id: 'videos', label: 'Phim đã đăng', icon: <FilmIcon size={15} strokeWidth={1.9} />, count: channel?.count },
    { id: 'full', label: 'Trọn bộ FULL', icon: <CheckCircle2 size={15} strokeWidth={1.9} />, count: channel?.fullCount },
    { id: 'playlists', label: 'Bộ sưu tập', icon: <ListVideo size={15} strokeWidth={1.9} />, count: playlists.length || undefined },
    { id: 'about', label: 'Giới thiệu', icon: <Info size={15} strokeWidth={1.9} /> },
  ];

  return (
    <div className="apple-page-container">
      {/* Breadcrumb Strip */}
      <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap', marginBottom: '12px' }}>
        <AppleButton
          variant="ghost"
          size="sm"
          label="Khám phá"
          icon={<ArrowLeft size={14} strokeWidth={2} />}
          onClick={onBackHome}
        />
        <AppleButton
          variant="secondary"
          size="sm"
          pill
          label="Tất cả kênh Phim AI"
          onClick={onOpenDirectory}
        />
      </div>

      {/* Cinematic Channel Hero Banner */}
      <div
        style={{
          position: 'relative',
          width: '100%',
          height: isMobile ? '138px' : 'clamp(160px, 18vw, 220px)',
          borderRadius: isMobile ? '16px' : '22px',
          overflow: 'hidden',
          background: hashChannelColor(displayName),
          border: '1px solid var(--separator)',
          boxShadow: 'var(--card-shadow)',
        }}
      >
        {bannerImage && (
          <img
            src={bannerImage}
            alt={displayName}
            style={{
              width: '100%',
              height: '100%',
              objectFit: 'cover',
              filter: 'brightness(0.74)',
              display: 'block',
            }}
            onError={(e) => {
              (e.currentTarget as HTMLImageElement).style.display = 'none';
            }}
          />
        )}
        <div
          aria-hidden="true"
          style={{
            position: 'absolute',
            inset: 0,
            background: 'linear-gradient(180deg, rgba(0, 0, 0, 0.08) 0%, rgba(0, 0, 0, 0.84) 100%)',
          }}
        />
        {channel?.categories && channel.categories.length > 0 && (
          <div
            style={{
              position: 'absolute',
              right: '14px',
              bottom: '12px',
              display: 'flex',
              gap: '6px',
              flexWrap: 'wrap',
            }}
          >
            {channel.categories.map((cat) => (
              <span
                key={cat}
                className="apple-glass-clear"
                style={{
                  padding: '4px 10px',
                  borderRadius: '999px',
                  fontSize: '11.5px',
                  fontWeight: 600,
                }}
              >
                {CAT_LABEL[cat] || cat}
              </span>
            ))}
          </div>
        )}
      </div>

      {/* Channel Header Info */}
      <div
        style={{
          display: 'flex',
          alignItems: isMobile ? 'flex-start' : 'center',
          justifyContent: 'space-between',
          flexWrap: 'wrap',
          gap: '16px',
          padding: '18px 0 16px',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: isMobile ? '14px' : '18px', minWidth: 0 }}>
          <AppleAvatar
            size={isMobile ? 60 : 72}
            src={avatarImage || undefined}
            name={displayName}
            alt={displayName}
          />

          <div style={{ minWidth: 0 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
              <h1
                style={{
                  fontSize: isMobile ? '22px' : '28px',
                  fontWeight: 800,
                  letterSpacing: '-0.02em',
                  lineHeight: 1.12,
                  color: 'var(--label-primary)',
                  wordBreak: 'break-word',
                }}
              >
                {displayName}
              </h1>
              <BadgeCheck size={19} strokeWidth={2} style={{ color: 'var(--accent)', flexShrink: 0 }} />
            </div>

            <div
              className="phimai-tabular"
              style={{
                fontSize: '13px',
                color: 'var(--label-secondary)',
                display: 'flex',
                gap: '8px',
                flexWrap: 'wrap',
                marginTop: '5px',
              }}
            >
              {channel?.subCount ? <span>{formatSubscribers(channel.subCount)} •</span> : null}
              <span>
                <strong style={{ color: 'var(--label-primary)' }}>{channel?.count || displayFilms.length}</strong> bộ phim
              </span>
              <span>•</span>
              <span>{formatTotalViewsCount(channel?.totalViews)}</span>
              {channel?.fullCount ? (
                <>
                  <span>•</span>
                  <span>{channel.fullCount} phim FULL</span>
                </>
              ) : null}
            </div>

            {channel?.description && (
              <p
                style={{
                  fontSize: '13px',
                  color: 'var(--label-tertiary)',
                  marginTop: '6px',
                  maxWidth: '66ch',
                  display: '-webkit-box',
                  WebkitLineClamp: 2,
                  WebkitBoxOrient: 'vertical',
                  overflow: 'hidden',
                }}
              >
                {channel.description}
              </p>
            )}
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
          <AppleButton
            variant={subscribed ? 'secondary' : 'primary'}
            size="md"
            pill
            label={subscribed ? 'Đã đăng ký' : 'Đăng ký kênh'}
            icon={subscribed ? <Check size={15} strokeWidth={2} /> : <UserPlus size={15} strokeWidth={2} />}
            onClick={handleToggleSub}
          />
          <AppleButton
            variant="secondary"
            size="md"
            pill
            label={copiedToast ? 'Đã chép link!' : 'Chia sẻ'}
            icon={<Share2 size={15} strokeWidth={2} />}
            onClick={handleShare}
          />
        </div>
      </div>

      {/* Tabs Rail & Inline Channel Search */}
      <div className="phimai-channel-tabs-bar">
        <div className="phimai-tab-rail" role="tablist" aria-label="Mục trong kênh">
          {tabs.map((tab) => {
            const isActive = (activeTab === 'search' ? 'videos' : activeTab) === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={isActive}
                className={`phimai-tab-pill${isActive ? ' is-active' : ''}`}
                onClick={() => {
                  setExpandedPlaylistId(null);
                  setActiveTab(tab.id);
                }}
              >
                {tab.icon}
                <span>{tab.label}</span>
                {tab.count ? <AppleBadge variant="neutral" label={tab.count} /> : null}
              </button>
            );
          })}
        </div>

        <form onSubmit={handleSearchSubmit} style={{ width: isMobile ? '100%' : '250px' }}>
          <div className="apple-search-field">
            <Search size={14} strokeWidth={2} style={{ color: 'var(--label-tertiary)', flexShrink: 0 }} />
            <input
              type="search"
              enterKeyHint="search"
              aria-label="Tìm trong kênh"
              placeholder="Tìm trong kênh..."
              value={searchInput}
              onChange={(e) => {
                const val = e.target.value;
                setSearchInput(val);
                if (!val && activeTab === 'search') {
                  setSubmittedSearch('');
                  setActiveTab('videos');
                }
              }}
            />
            {searchInput && (
              <button
                type="button"
                className="apple-search-clear"
                aria-label="Xóa tìm kiếm trong kênh"
                onClick={() => {
                  setSearchInput('');
                  setSubmittedSearch('');
                  if (activeTab === 'search') setActiveTab('videos');
                }}
              >
                <X size={13} strokeWidth={2} />
              </button>
            )}
          </div>
        </form>
      </div>

      {/* Tab Content Area */}
      <div style={{ paddingTop: '18px' }}>
        {(activeTab === 'videos' || activeTab === 'full' || activeTab === 'search') && (
          <>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px', marginBottom: '16px' }}>
              <AppleSegmentedControl
                size="sm"
                label="Sắp xếp phim trong kênh"
                value={sortBy}
                onChange={(val) => setSortBy(val)}
                options={[
                  { value: 'newest', label: 'Mới nhất' },
                  { value: 'popular', label: 'Phổ biến nhất' },
                  { value: 'oldest', label: 'Cũ nhất' },
                ]}
              />

              {activeTab === 'search' && submittedSearch && (
                <div className="phimai-tabular" style={{ fontSize: '13px', color: 'var(--label-secondary)' }}>
                  Kết quả cho &ldquo;<strong style={{ color: 'var(--label-primary)' }}>{submittedSearch}</strong>&rdquo;: {displayFilms.length} phim
                </div>
              )}
            </div>

            {displayFilms.length === 0 ? (
              <div style={{ padding: '36px 8px' }}>
                <AppleEmptyState
                  icon={<FilmIcon size={28} strokeWidth={1.8} />}
                  title="Không có phim khớp bộ lọc"
                  description="Thử xóa từ khóa hoặc chuyển sang tab khác trong kênh."
                />
              </div>
            ) : (
              <div className="phimai-video-grid">
                {displayFilms.map((film) => (
                  <VideoCard
                    key={film.id}
                    film={film}
                    saved={savedIds.has(film.id)}
                    onToggleSave={onToggleSave}
                    onOpenFilm={onOpenFilm}
                    onFilterChannel={onOpenChannel}
                  />
                ))}
              </div>
            )}
          </>
        )}

        {activeTab === 'playlists' && (
          <>
            {playlists.length === 0 ? (
              <div style={{ padding: '36px 8px' }}>
                <AppleEmptyState
                  icon={<ListVideo size={28} strokeWidth={1.8} />}
                  title="Chưa có bộ sưu tập"
                  description="Kênh này hiện chưa có bộ sưu tập nhiều tập."
                />
              </div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
                <div className="phimai-channel-grid">
                  {playlists.map((pl) => {
                    const isExpanded = expandedPlaylistId === pl.id;
                    return (
                      <div
                        key={pl.id}
                        onClick={() => setExpandedPlaylistId(isExpanded ? null : pl.id)}
                        className={`phimai-playlist-card${isExpanded ? ' is-active' : ''}`}
                      >
                        <div style={{ position: 'relative', aspectRatio: '16/9', backgroundColor: '#08090d' }}>
                          <img
                            src={pl.thumbnail}
                            alt={pl.title}
                            style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
                          />
                          <div
                            className="phimai-tabular"
                            style={{
                              position: 'absolute',
                              right: 0,
                              top: 0,
                              bottom: 0,
                              width: '36%',
                              backgroundColor: 'rgba(10, 10, 14, 0.86)',
                              borderLeft: '1px solid rgba(255, 255, 255, 0.16)',
                              display: 'flex',
                              flexDirection: 'column',
                              alignItems: 'center',
                              justifyContent: 'center',
                              gap: '4px',
                              color: '#ffd875',
                            }}
                          >
                            <span style={{ fontSize: '20px', fontWeight: 800, fontFamily: 'var(--font-mono)' }}>
                              {pl.count}
                            </span>
                            <span style={{ fontSize: '11.5px', color: 'rgba(245, 245, 247, 0.8)' }}>tập phim</span>
                            <ListVideo size={17} strokeWidth={1.85} />
                          </div>
                        </div>

                        <div style={{ padding: '12px 14px', display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '10px' }}>
                          <div style={{ minWidth: 0 }}>
                            <div style={{ fontWeight: 700, fontSize: '14px', color: 'var(--label-primary)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                              {pl.title}
                            </div>
                            <div className="phimai-tabular" style={{ fontSize: '12px', color: 'var(--label-tertiary)', marginTop: '3px' }}>
                              Nhấn để xem ({pl.count} tập)
                            </div>
                          </div>
                          <AppleButton
                            variant="primary"
                            size="sm"
                            pill
                            label="Phát"
                            icon={<Play size={13} fill="currentColor" strokeWidth={1.8} />}
                            onClick={(e) => {
                              e.stopPropagation();
                              if (pl.films[0]) onOpenFilm(pl.films[0]);
                            }}
                          />
                        </div>
                      </div>
                    );
                  })}
                </div>

                {expandedPlaylistId && (() => {
                  const chosen = playlists.find((p) => p.id === expandedPlaylistId);
                  if (!chosen) return null;
                  return (
                    <div style={{ borderTop: '1px solid var(--separator)', paddingTop: '18px' }}>
                      <h2 style={{ margin: '0 0 14px', fontSize: '17px', fontWeight: 700, color: 'var(--label-primary)' }}>
                        Danh sách tập: {chosen.title}
                      </h2>
                      <div className="phimai-video-grid">
                        {chosen.films.map((film) => (
                          <VideoCard
                            key={film.id}
                            film={film}
                            saved={savedIds.has(film.id)}
                            onToggleSave={onToggleSave}
                            onOpenFilm={onOpenFilm}
                            onFilterChannel={onOpenChannel}
                          />
                        ))}
                      </div>
                    </div>
                  );
                })()}
              </div>
            )}
          </>
        )}

        {activeTab === 'about' && (
          <div className="phimai-surface-card" style={{ maxWidth: '820px', display: 'flex', flexDirection: 'column', gap: '14px' }}>
            <h2 style={{ fontSize: '18px', fontWeight: 700, color: 'var(--label-primary)' }}>
              Thông tin kênh {displayName}
            </h2>
            <p style={{ fontSize: '14px', lineHeight: 1.6, color: 'var(--label-secondary)', whiteSpace: 'pre-line', maxWidth: '68ch' }}>
              {channel?.description ||
                `Kênh sáng tạo Phim AI "${displayName}" trên hệ thống PhimAI với ${channel?.count || displayFilms.length} tác phẩm chọn lọc (${formatTotalViewsCount(channel?.totalViews)}).`}
            </p>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: '12px' }}>
              <div style={{ padding: '12px', borderRadius: '12px', backgroundColor: 'var(--bg-surface-elevated)', border: '1px solid var(--separator)' }}>
                <div style={{ fontSize: '12px', color: 'var(--label-tertiary)' }}>Tổng số phim</div>
                <div className="phimai-tabular" style={{ fontSize: '20px', fontWeight: 800, marginTop: '2px', color: 'var(--accent)' }}>
                  {channel?.count || displayFilms.length}
                </div>
              </div>
              <div style={{ padding: '12px', borderRadius: '12px', backgroundColor: 'var(--bg-surface-elevated)', border: '1px solid var(--separator)' }}>
                <div style={{ fontSize: '12px', color: 'var(--label-tertiary)' }}>Tổng lượt xem</div>
                <div className="phimai-tabular" style={{ fontSize: '18px', fontWeight: 800, marginTop: '2px', color: 'var(--label-primary)' }}>
                  {formatTotalViewsCount(channel?.totalViews)}
                </div>
              </div>
              <div style={{ padding: '12px', borderRadius: '12px', backgroundColor: 'var(--bg-surface-elevated)', border: '1px solid var(--separator)' }}>
                <div style={{ fontSize: '12px', color: 'var(--label-tertiary)' }}>Phim trọn bộ FULL</div>
                <div className="phimai-tabular" style={{ fontSize: '20px', fontWeight: 800, marginTop: '2px', color: 'var(--label-primary)' }}>
                  {channel?.fullCount || 0}
                </div>
              </div>
              {channel?.authorId && (
                <div style={{ padding: '12px', borderRadius: '12px', backgroundColor: 'var(--bg-surface-elevated)', border: '1px solid var(--separator)' }}>
                  <div style={{ fontSize: '12px', color: 'var(--label-tertiary)' }}>Mã kênh gốc</div>
                  <div style={{ fontSize: '12px', fontWeight: 600, marginTop: '4px', wordBreak: 'break-all', fontFamily: 'var(--font-mono)', color: 'var(--label-secondary)' }}>
                    {channel.authorId}
                  </div>
                </div>
              )}
            </div>
            {displayFilms[0] && (
              <div style={{ fontSize: '13px', color: 'var(--label-secondary)' }}>
                Phim nổi bật nhất: <strong style={{ color: 'var(--label-primary)' }}>{displayFilms[0].title}</strong> ({formatViewsVN(displayFilms[0].views)})
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
