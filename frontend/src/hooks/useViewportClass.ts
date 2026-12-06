import { useEffect, useState } from 'react';

export type ViewportMode =
  | 'phone'
  | 'foldable-rail'
  | 'foldable-inner'
  | 'tablet'
  | 'desktop';

export type AppearanceMode = 'dark' | 'light';

export interface ViewportClass {
  width: number;
  height: number;
  mode: ViewportMode;
  isCompactWidth: boolean;
  isTouchLayout: boolean;
  isTabletopFold: boolean;
  isDualHorizontalFold: boolean;
  isStandalonePwa: boolean;
  appearance: AppearanceMode;
}

function queryMatches(query: string): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false;
  }
  try {
    return window.matchMedia(query).matches;
  } catch {
    return false;
  }
}

function resolveMode(width: number, height: number, isDualHorizontalFold: boolean): ViewportMode {
  // Short landscape / iPhone Duo outer display -> vertical leading rail per Apple HIG
  if (height < 520 && width < 960) {
    return 'foldable-rail';
  }
  if (width < 680) {
    return 'phone';
  }
  if (isDualHorizontalFold || (width >= 680 && width < 900)) {
    return 'foldable-inner';
  }
  if (width >= 900 && width < 1180) {
    return 'tablet';
  }
  return 'desktop';
}

function readViewportState(): ViewportClass {
  if (typeof window === 'undefined') {
    return {
      width: 1280,
      height: 800,
      mode: 'desktop',
      isCompactWidth: false,
      isTouchLayout: false,
      isTabletopFold: false,
      isDualHorizontalFold: false,
      isStandalonePwa: false,
      appearance: 'dark',
    };
  }

  const width = window.innerWidth;
  const height = window.innerHeight;
  const isDualHorizontalFold = queryMatches('(horizontal-viewport-segments: 2)');
  const isTabletopFold = queryMatches('(vertical-viewport-segments: 2)');
  const isStandalonePwa =
    queryMatches('(display-mode: standalone)') ||
    queryMatches('(display-mode: window-controls-overlay)') ||
    Boolean((navigator as { standalone?: boolean }).standalone);
  const prefersLight = queryMatches('(prefers-color-scheme: light)');
  const appearance: AppearanceMode = prefersLight ? 'light' : 'dark';
  const mode = resolveMode(width, height, isDualHorizontalFold);

  return {
    width,
    height,
    mode,
    isCompactWidth: mode === 'phone' || mode === 'foldable-rail',
    isTouchLayout: mode !== 'desktop',
    isTabletopFold,
    isDualHorizontalFold,
    isStandalonePwa,
    appearance,
  };
}

export function useViewportClass(): ViewportClass {
  const [state, setState] = useState<ViewportClass>(() => readViewportState());

  useEffect(() => {
    const sync = () => {
      const next = readViewportState();
      document.documentElement.setAttribute('data-theme', next.appearance);
      document.documentElement.style.colorScheme = next.appearance;
      document.documentElement.setAttribute('data-viewport-mode', next.mode);
      setState((prev) => {
        if (
          prev.width === next.width &&
          prev.height === next.height &&
          prev.mode === next.mode &&
          prev.isTabletopFold === next.isTabletopFold &&
          prev.isDualHorizontalFold === next.isDualHorizontalFold &&
          prev.isStandalonePwa === next.isStandalonePwa &&
          prev.appearance === next.appearance
        ) {
          return prev;
        }
        return next;
      });
    };

    sync();

    const colorQuery = window.matchMedia?.('(prefers-color-scheme: light)');
    const hFoldQuery = window.matchMedia?.('(horizontal-viewport-segments: 2)');
    const vFoldQuery = window.matchMedia?.('(vertical-viewport-segments: 2)');

    window.addEventListener('resize', sync);
    window.addEventListener('orientationchange', sync);
    colorQuery?.addEventListener?.('change', sync);
    hFoldQuery?.addEventListener?.('change', sync);
    vFoldQuery?.addEventListener?.('change', sync);

    return () => {
      window.removeEventListener('resize', sync);
      window.removeEventListener('orientationchange', sync);
      colorQuery?.removeEventListener?.('change', sync);
      hFoldQuery?.removeEventListener?.('change', sync);
      vFoldQuery?.removeEventListener?.('change', sync);
    };
  }, []);

  return state;
}
