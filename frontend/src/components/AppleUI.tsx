import React from 'react';

export interface AppleButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'ghost' | 'glass-clear';
  size?: 'sm' | 'md' | 'lg';
  label: string;
  icon?: React.ReactNode;
  isLoading?: boolean;
  isDisabled?: boolean;
  pill?: boolean;
}

export function AppleButton({
  variant = 'secondary',
  size = 'md',
  label,
  icon,
  isLoading = false,
  isDisabled = false,
  pill = false,
  className = '',
  type = 'button',
  ...rest
}: AppleButtonProps) {
  return (
    <button
      type={type}
      disabled={isDisabled || isLoading}
      className={`apple-btn apple-btn--${variant} apple-btn--${size}${pill ? ' apple-btn--pill' : ''}${className ? ` ${className}` : ''}`}
      {...rest}
    >
      {isLoading ? (
        <span className="apple-btn-spinner" aria-hidden="true" />
      ) : icon ? (
        <span className="apple-btn-icon" aria-hidden="true">
          {icon}
        </span>
      ) : null}
      <span className="apple-btn-label">{label}</span>
    </button>
  );
}

export interface AppleIconButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'ghost' | 'secondary' | 'glass-clear';
  size?: 'sm' | 'md' | 'lg';
  label: string;
  icon: React.ReactNode;
}

export function AppleIconButton({
  variant = 'ghost',
  size = 'md',
  label,
  icon,
  className = '',
  type = 'button',
  ...rest
}: AppleIconButtonProps) {
  return (
    <button
      type={type}
      aria-label={label}
      title={rest.title || label}
      className={`apple-icon-btn apple-icon-btn--${variant} apple-icon-btn--${size}${className ? ` ${className}` : ''}`}
      {...rest}
    >
      {icon}
    </button>
  );
}

export interface SegmentedOption<T extends string> {
  value: T;
  label: string;
}

export interface AppleSegmentedControlProps<T extends string> {
  label: string;
  value: T;
  options: Array<SegmentedOption<T>>;
  onChange: (next: T) => void;
  size?: 'sm' | 'md';
}

export function AppleSegmentedControl<T extends string>({
  label,
  value,
  options,
  onChange,
  size = 'md',
}: AppleSegmentedControlProps<T>) {
  return (
    <div
      role="tablist"
      aria-label={label}
      className={`apple-segmented apple-segmented--${size}`}
    >
      {options.map((opt) => {
        const active = opt.value === value;
        return (
          <button
            key={opt.value}
            type="button"
            role="tab"
            aria-selected={active}
            tabIndex={active ? 0 : -1}
            onClick={() => onChange(opt.value)}
            className={`apple-segmented-item${active ? ' is-active' : ''}`}
          >
            {opt.label}
          </button>
        );
      })}
    </div>
  );
}

const AVATAR_TONES = [
  '#8b2635',
  '#234a78',
  '#4e3278',
  '#15624b',
  '#7c5416',
  '#1a5875',
  '#6c3158',
];

function avatarBg(name: string): string {
  let sum = 0;
  for (let i = 0; i < name.length; i++) sum = (sum * 31 + name.charCodeAt(i)) >>> 0;
  return AVATAR_TONES[sum % AVATAR_TONES.length];
}

function initials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'P';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export interface AppleAvatarProps {
  src?: string;
  name: string;
  size?: number;
  alt?: string;
  onClick?: () => void;
}

export function AppleAvatar({ src, name, size = 36, alt, onClick }: AppleAvatarProps) {
  const [imgErr, setImgErr] = React.useState(false);

  React.useEffect(() => {
    setImgErr(false);
  }, [src]);

  const commonStyle: React.CSSProperties = {
    width: `${size}px`,
    height: `${size}px`,
    fontSize: `${Math.max(11, Math.round(size * 0.36))}px`,
    backgroundColor: src && !imgErr ? 'var(--bg-surface-elevated)' : avatarBg(name || 'PhimAI'),
  };

  const inner =
    src && !imgErr ? (
      <img
        src={src}
        alt={alt || name}
        loading="lazy"
        onError={() => setImgErr(true)}
        style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
      />
    ) : (
      <span aria-hidden="true">{initials(name || 'PhimAI')}</span>
    );

  if (onClick) {
    return (
      <button
        type="button"
        onClick={(e) => {
          e.stopPropagation();
          onClick();
        }}
        aria-label={alt || name}
        title={alt || name}
        className="apple-avatar is-clickable"
        style={commonStyle}
      >
        {inner}
      </button>
    );
  }

  return (
    <span className="apple-avatar" style={commonStyle} role="img" aria-label={alt || name}>
      {inner}
    </span>
  );
}

export interface AppleBadgeProps {
  label: string | number;
  variant?: 'neutral' | 'accent' | 'crimson' | 'emerald';
  className?: string;
}

export function AppleBadge({ label, variant = 'neutral', className = '' }: AppleBadgeProps) {
  return (
    <span className={`apple-badge apple-badge--${variant}${className ? ` ${className}` : ''}`}>
      {label}
    </span>
  );
}

export interface AppleEmptyStateProps {
  icon: React.ReactNode;
  title: string;
  description: string;
  actions?: React.ReactNode;
}

export function AppleEmptyState({ icon, title, description, actions }: AppleEmptyStateProps) {
  return (
    <div className="apple-empty-state">
      <div className="apple-empty-icon" aria-hidden="true">
        {icon}
      </div>
      <h2 className="apple-empty-title">{title}</h2>
      <p className="apple-empty-desc">{description}</p>
      {actions && <div className="apple-empty-actions">{actions}</div>}
    </div>
  );
}

export function AppleSkeleton({
  width = '100%',
  height = 16,
  radius = 10,
}: {
  width?: number | string;
  height?: number | string;
  radius?: number | string;
}) {
  return (
    <div
      className="apple-skeleton"
      aria-hidden="true"
      style={{
        width: typeof width === 'number' ? `${width}px` : width,
        height: typeof height === 'number' ? `${height}px` : height,
        borderRadius: typeof radius === 'number' ? `${radius}px` : radius,
      }}
    />
  );
}
