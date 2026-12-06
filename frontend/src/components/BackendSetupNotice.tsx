import { AlertTriangle, ExternalLink } from 'lucide-react';
import { AppleButton } from './AppleUI';

const SETUP_GUIDE_URL = 'https://github.com/vndangkhoa/kv-phimai#self-hosting';

/**
 * Shown when the server has no video backend (KV-Tube, or Invidious + Companion).
 * Films can still be browsed, but nothing can play until the operator sets one.
 */
export function BackendSetupNotice() {
  return (
    <div className="backend-setup-notice-wrap" role="alert">
      <div className="apple-warning-banner">
        <div style={{ display: 'flex', gap: '12px', alignItems: 'flex-start', flex: '1 1 340px', minWidth: 0 }}>
          <div
            aria-hidden="true"
            style={{
              width: '36px',
              height: '36px',
              borderRadius: '10px',
              backgroundColor: 'var(--accent-muted)',
              color: 'var(--accent)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <AlertTriangle size={18} strokeWidth={2} />
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', minWidth: 0 }}>
            <div style={{ fontSize: '15px', fontWeight: 700, color: 'var(--label-primary)' }}>
              Chưa kết nối máy chủ phát video
            </div>
            <p style={{ fontSize: '13.5px', lineHeight: 1.5, color: 'var(--label-secondary)' }}>
              Bạn vẫn xem được danh sách phim, nhưng chưa phát được video cho tới khi cấu hình{' '}
              <strong>KV-Tube</strong> hoặc <strong>Invidious + Companion</strong> (biến{' '}
              <code>KVTUBE_URL</code> trong Docker hoặc bước cài đặt SPK).
            </p>
          </div>
        </div>

        <a href={SETUP_GUIDE_URL} target="_blank" rel="noreferrer" style={{ flexShrink: 0 }}>
          <AppleButton
            variant="primary"
            size="sm"
            pill
            label="Xem hướng dẫn tự host"
            icon={<ExternalLink size={14} strokeWidth={2} />}
          />
        </a>
      </div>
    </div>
  );
}
