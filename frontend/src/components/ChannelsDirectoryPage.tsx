import React, { useState, useEffect, useMemo } from 'react';
import { BadgeCheck, UserPlus, Check, ArrowLeft, Tv, Search, X } from 'lucide-react';
import type { ChannelInfo } from '../types/phimai';
import {
  fetchChannelsList,
  getSubscribedChannels,
  toggleChannelSubscription,
  SUBSCRIPTIONS_EVENT,
} from '../services/streamService';
import { CAT_LABEL, getThumbUrl } from '../utils/phimaiUtils';
import {
  AppleAvatar,
  AppleBadge,
  AppleButton,
  AppleEmptyState,
  AppleSegmentedControl,
  AppleSkeleton,
} from './AppleUI';

interface ChannelsDirectoryPageProps {
  onOpenChannel: (channelName: string) => void;
  onBackHome: () => void;
}

function formatTotalViewsShort(n: number): string {
  if (!n || n <= 0) return '0 lượt xem';
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)} Tr lượt xem`;
  if (n >= 1_000) return `${Math.round(n / 1_000).toLocaleString('vi-VN')} N lượt xem`;
  return `${n.toLocaleString('vi-VN')} lượt xem`;
}

function hashGrad(name: string): string {
  const grads = [
    'linear-gradient(135deg, #9e0610, #1c1c1e)',
    'linear-gradient(135deg, #243b6b, #121216)',
    'linear-gradient(135deg, #43286b, #1c1c1e)',
    'linear-gradient(135deg, #0d5c46, #121216)',
    'linear-gradient(135deg, #6b4c14, #1c1c1e)',
    'linear-gradient(135deg, #164863, #121216)',
  ];
  let sum = 0;
  for (let i = 0; i < name.length; i++) sum += name.charCodeAt(i);
  return grads[sum % grads.length];
}

export function ChannelsDirectoryPage({ onOpenChannel, onBackHome }: ChannelsDirectoryPageProps) {
  const [channels, setChannels] = useState<ChannelInfo[]>([]);
  const [loading, setLoading] = useState(true);
  const [query, setQuery] = useState('');
  const [sortBy, setSortBy] = useState<'popular' | 'count' | 'name'>('popular');
  const [onlySubscribed, setOnlySubscribed] = useState(false);
  const [shownCount, setShownCount] = useState(36);
  const [subscribedNames, setSubscribedNames] = useState<Set<string>>(() => {
    return new Set(getSubscribedChannels().map((s) => s.name.toLowerCase()));
  });

  useEffect(() => {
    const sync = () => {
      setSubscribedNames(new Set(getSubscribedChannels().map((s) => s.name.toLowerCase())));
    };
    window.addEventListener(SUBSCRIPTIONS_EVENT, sync);
    return () => window.removeEventListener(SUBSCRIPTIONS_EVENT, sync);
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    fetchChannelsList('', sortBy)
      .then((list) => {
        if (active) setChannels(list);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [sortBy]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return channels.filter((ch) => {
      if (onlySubscribed && !subscribedNames.has(ch.name.toLowerCase())) return false;
      if (q && !ch.name.toLowerCase().includes(q)) return false;
      return true;
    });
  }, [channels, query, onlySubscribed, subscribedNames]);

  useEffect(() => {
    setShownCount(36);
  }, [query, sortBy, onlySubscribed]);

  const visibleChannels = useMemo(() => filtered.slice(0, shownCount), [filtered, shownCount]);
  const hasMore = shownCount < filtered.length;

  const handleToggleSub = (e: React.MouseEvent, ch: ChannelInfo) => {
    e.stopPropagation();
    toggleChannelSubscription({
      name: ch.name,
      authorId: ch.authorId,
      thumbnail: ch.thumbnail,
    });
  };

  return (
    <div className="apple-page-container">
      {/* Top Header */}
      <div className="phimai-screening-bar" style={{ marginBottom: '16px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
          <AppleButton
            variant="ghost"
            size="sm"
            label="Khám phá"
            icon={<ArrowLeft size={15} strokeWidth={2} />}
            onClick={onBackHome}
          />
          <div style={{ display: 'flex', alignItems: 'baseline', gap: '10px', flexWrap: 'wrap' }}>
            <h1 className="phimai-home-heading">Kênh Phim AI</h1>
            <span className="phimai-home-count phimai-tabular">
              {channels.length.toLocaleString('vi-VN')} kênh
            </span>
          </div>
        </div>

        <div style={{ width: '100%', maxWidth: '300px' }}>
          <div className="apple-search-field">
            <Search size={15} strokeWidth={2} style={{ color: 'var(--label-tertiary)', flexShrink: 0 }} />
            <input
              type="search"
              enterKeyHint="search"
              aria-label="Tìm tên kênh Phim AI"
              placeholder="Tìm tên kênh Phim AI..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
            {query && (
              <button
                type="button"
                className="apple-search-clear"
                aria-label="Xóa tìm kiếm kênh"
                onClick={() => setQuery('')}
              >
                <X size={13} strokeWidth={2} />
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Scope + Sort Controls */}
      <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap', alignItems: 'center', marginBottom: '20px' }}>
        <AppleSegmentedControl
          size="sm"
          label="Lọc kênh theo đăng ký"
          value={onlySubscribed ? 'subscribed' : 'all'}
          onChange={(val) => setOnlySubscribed(val === 'subscribed')}
          options={[
            { value: 'all', label: 'Tất cả kênh' },
            { value: 'subscribed', label: `Đã đăng ký (${subscribedNames.size})` },
          ]}
        />

        <AppleSegmentedControl
          size="sm"
          label="Sắp xếp kênh"
          value={sortBy}
          onChange={(val) => setSortBy(val)}
          options={[
            { value: 'popular', label: 'Nhiều lượt xem' },
            { value: 'count', label: 'Nhiều phim' },
            { value: 'name', label: 'Tên A–Z' },
          ]}
        />
      </div>

      {loading && channels.length === 0 ? (
        <div className="phimai-channel-grid">
          {Array.from({ length: 8 }).map((_, i) => (
            <AppleSkeleton key={i} width="100%" height={212} radius={16} />
          ))}
        </div>
      ) : filtered.length === 0 ? (
        <div style={{ padding: '40px 8px' }}>
          <AppleEmptyState
            icon={<Tv size={28} strokeWidth={1.8} />}
            title={onlySubscribed ? 'Chưa có kênh đăng ký' : 'Không tìm thấy kênh phù hợp'}
            description={
              onlySubscribed
                ? 'Nhấn "Đăng ký" ở bất kỳ kênh hoặc video nào để theo dõi tại đây.'
                : 'Thử từ khóa tìm kiếm khác hoặc xóa bộ lọc.'
            }
            actions={
              onlySubscribed ? (
                <AppleButton
                  variant="primary"
                  size="md"
                  pill
                  label="Xem tất cả kênh"
                  onClick={() => setOnlySubscribed(false)}
                />
              ) : undefined
            }
          />
        </div>
      ) : (
        <>
          <div className="phimai-channel-grid">
            {visibleChannels.map((ch) => {
              const isSub = subscribedNames.has(ch.name.toLowerCase());
              const previews = (ch.previewFilms || []).slice(0, 3);
              return (
                <article
                  key={ch.name}
                  className="phimai-channel-card"
                  onClick={() => onOpenChannel(ch.name)}
                >
                  <div
                    style={{
                      display: 'grid',
                      gridTemplateColumns:
                        previews.length > 1 ? `repeat(${previews.length}, minmax(0, 1fr))` : 'minmax(0, 1fr)',
                      height: '96px',
                      overflow: 'hidden',
                      gap: '2px',
                      backgroundColor: '#08090d',
                    }}
                  >
                    {previews.length > 0 ? (
                      previews.map((pf) => (
                        <div key={pf.id} style={{ width: '100%', height: '96px', overflow: 'hidden', position: 'relative' }}>
                          <img
                            src={getThumbUrl(pf.id)}
                            alt={pf.title}
                            loading="lazy"
                            style={{
                              position: 'absolute',
                              inset: 0,
                              width: '100%',
                              height: '100%',
                              objectFit: 'cover',
                              display: 'block',
                            }}
                          />
                        </div>
                      ))
                    ) : (
                      <div style={{ width: '100%', height: '96px', background: hashGrad(ch.name) }} />
                    )}
                  </div>

                  <div
                    style={{
                      padding: '14px',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: '12px',
                      flex: 1,
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                      <AppleAvatar size={46} name={ch.name} alt={ch.name} />
                      <div style={{ flex: 1, minWidth: 0 }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '5px' }}>
                          <a
                            href={`/channel/${encodeURIComponent(ch.name)}`}
                            onClick={(e) => {
                              e.preventDefault();
                              e.stopPropagation();
                              onOpenChannel(ch.name);
                            }}
                            style={{
                              fontWeight: 700,
                              fontSize: '15px',
                              color: 'var(--label-primary)',
                              overflow: 'hidden',
                              textOverflow: 'ellipsis',
                              whiteSpace: 'nowrap',
                            }}
                          >
                            {ch.name}
                          </a>
                          <BadgeCheck size={14} strokeWidth={2} style={{ color: 'var(--accent)', flexShrink: 0 }} />
                        </div>
                        <div className="phimai-tabular" style={{ fontSize: '12px', color: 'var(--label-tertiary)', marginTop: '2px' }}>
                          {ch.count} phim • {formatTotalViewsShort(ch.totalViews)}
                        </div>
                      </div>
                    </div>

                    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px', marginTop: 'auto' }}>
                      <div style={{ display: 'flex', gap: '5px', flexWrap: 'wrap', flex: '1 1 auto', minWidth: 0 }}>
                        {(ch.categories || []).slice(0, 2).map((c) => (
                          <AppleBadge key={c} variant="neutral" label={CAT_LABEL[c] || c} />
                        ))}
                      </div>

                      <AppleButton
                        variant={isSub ? 'secondary' : 'primary'}
                        size="sm"
                        pill
                        label={isSub ? 'Đã đăng ký' : 'Đăng ký'}
                        icon={isSub ? <Check size={14} strokeWidth={2} /> : <UserPlus size={13} strokeWidth={2} />}
                        onClick={(e) => handleToggleSub(e, ch)}
                      />
                    </div>
                  </div>
                </article>
              );
            })}
          </div>

          {hasMore && (
            <div style={{ padding: '24px 0', textAlign: 'center' }}>
              <AppleButton
                variant="secondary"
                size="md"
                pill
                label={`Xem thêm kênh (${filtered.length - visibleChannels.length} kênh còn lại)`}
                onClick={() => setShownCount((c) => c + 36)}
              />
            </div>
          )}
        </>
      )}
    </div>
  );
}
