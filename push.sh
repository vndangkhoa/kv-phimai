#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT_DIR"

HANDLERS_FILE="backend/internal/api/handlers.go"

FORGEJO_REMOTE="${FORGEJO_REMOTE:-origin}"
GITLAB_REMOTE="${GITLAB_REMOTE:-https://gitlab.khoavo.myds.me/vndangkhoa/kv-phimai.git}"
GITHUB_REMOTE="${GITHUB_REMOTE:-git@github.com:vndangkhoa/kv-phimai.git}"

DOCKER_HUB_IMAGE="${DOCKER_HUB_IMAGE:-vndangkhoa/kv-phimai}"
FORGEJO_REGISTRY_IMAGE="${FORGEJO_REGISTRY_IMAGE:-git.khoavo.myds.me/vndangkhoa/kv-phimai}"
GHCR_IMAGE="${GHCR_IMAGE:-ghcr.io/vndangkhoa/kv-phimai}"

COMMIT_MSG=""
BUMP_MODE=""
TAG_NAME=""
BUILD_DOCKER=false
RUN_TESTS=true
DRY_RUN=false

usage() {
  cat <<'EOF'
Usage: ./push.sh [OPTIONS] [COMMIT_MESSAGE]

Automate testing, optional version bump, commit, multi-forge git push
(Forgejo, GitLab, GitHub), and optional multi-registry Docker image push.

Options:
  -m, --message <msg>          Commit message (default: auto timestamped chore message)
      --bump [mode|X.Y.Z]      Bump backend version in handlers.go (patch|minor|major|X.Y.Z; default: patch)
  -t, --tag <tag>              Create and push git tag to all forges
  -d, --docker                 Build linux/amd64 Docker image and push to Docker Hub, Forgejo & GHCR
      --no-test                Skip Go unit tests
      --dry-run                Show planned actions without modifying git state or pushing
  -h, --help                   Show this help message

Examples:
  ./push.sh "feat(catalog): add more channels"
  ./push.sh --bump patch --docker "feat: release new channels"
  ./push.sh --tag v1.0.16 --bump 1.0.16 -m "release v1.0.16"
EOF
}

while [ "$#" -gt 0 ]; do
  case "$1" in
    -m|--message)
      [ "$#" -ge 2 ] || { echo "Error: --message requires a value" >&2; exit 2; }
      COMMIT_MSG="$2"
      shift 2
      ;;
    --bump)
      if [ "$#" -ge 2 ] && [[ "${2:-}" != -* ]] && [[ "$2" =~ ^(patch|minor|major|[0-9]+\.[0-9]+\.[0-9]+)$ ]]; then
        BUMP_MODE="$2"
        shift 2
      else
        BUMP_MODE="patch"
        shift
      fi
      ;;
    -t|--tag)
      [ "$#" -ge 2 ] || { echo "Error: --tag requires a value" >&2; exit 2; }
      TAG_NAME="$2"
      shift 2
      ;;
    -d|--docker)
      BUILD_DOCKER=true
      shift
      ;;
    --no-test)
      RUN_TESTS=false
      shift
      ;;
    --dry-run)
      DRY_RUN=true
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    --)
      shift
      break
      ;;
    -*)
      echo "Error: Unknown option: $1" >&2
      usage >&2
      exit 2
      ;;
    *)
      if [ -z "$COMMIT_MSG" ]; then
        COMMIT_MSG="$1"
      else
        COMMIT_MSG="$COMMIT_MSG $1"
      fi
      shift
      ;;
  esac
done

if [ "$#" -gt 0 ] && [ -z "$COMMIT_MSG" ]; then
  COMMIT_MSG="$*"
fi

read_backend_version() {
  python3 - "$HANDLERS_FILE" <<'PY'
import re, sys
text = open(sys.argv[1], encoding="utf-8").read()
m = re.search(r'"version"\s*:\s*"([0-9]+\.[0-9]+\.[0-9]+)"', text)
if not m:
    sys.exit("Could not find version in handlers.go")
print(m.group(1))
PY
}

compute_next_version() {
  local current="$1"
  local mode="$2"
  python3 - "$current" "$mode" <<'PY'
import re, sys
cur, mode = sys.argv[1], sys.argv[2]
maj, min_, pat = map(int, cur.split("."))
if mode == "patch":
    print(f"{maj}.{min_}.{pat + 1}")
elif mode == "minor":
    print(f"{maj}.{min_ + 1}.0")
elif mode == "major":
    print(f"{maj + 1}.0.0")
elif re.match(r"^[0-9]+\.[0-9]+\.[0-9]+$", mode):
    print(mode)
else:
    sys.exit(f"Invalid bump mode: {mode}")
PY
}

apply_backend_version() {
  local next_ver="$1"
  python3 - "$HANDLERS_FILE" "$next_ver" <<'PY'
import pathlib, re, sys
p = pathlib.Path(sys.argv[1])
new_ver = sys.argv[2]
text = p.read_text(encoding="utf-8")
updated, count = re.subn(
    r'("version"\s*:\s*")([0-9]+\.[0-9]+\.[0-9]+)(")',
    rf'\g<1>{new_ver}\g<3>',
    text,
    count=1,
)
if count != 1:
    sys.exit("Failed to update version in handlers.go")
p.write_text(updated, encoding="utf-8")
PY
}

check_sensitive_files() {
  local files="$1"
  local bad=()
  while IFS= read -r f; do
    [ -n "$f" ] || continue
    local base
    base="$(basename "$f")"
    case "$base" in
      *.env.example|*.env.sample) continue ;;
      *.env|*.jks|*.keystore|*credentials*|*.pem|*.key|local.properties)
        bad+=("$f")
        ;;
    esac
  done <<< "$files"

  if [ "${#bad[@]}" -gt 0 ]; then
    echo "Refusing to commit potential secret/local files:" >&2
    printf '  - %s\n' "${bad[@]}" >&2
    exit 1
  fi
}

run_backend_tests() {
  echo "[push.sh] Running Go backend unit tests..."
  if command -v go >/dev/null 2>&1; then
    (cd "$ROOT_DIR/backend" && go test -mod=vendor ./...)
  else
    docker run --rm -v "$ROOT_DIR":/work -w /work/backend golang:1.25.3-alpine3.22 \
      go test -mod=vendor ./...
  fi
}

BRANCH="$(git rev-parse --abbrev-ref HEAD)"
if [ "$BRANCH" = "HEAD" ]; then
  echo "Error: Detached HEAD is not supported. Checkout a branch first." >&2
  exit 1
fi

CURRENT_VERSION="$(read_backend_version)"
TARGET_VERSION="$CURRENT_VERSION"
if [ -n "$BUMP_MODE" ]; then
  TARGET_VERSION="$(compute_next_version "$CURRENT_VERSION" "$BUMP_MODE")"
fi

if [ -z "$COMMIT_MSG" ]; then
  COMMIT_MSG="chore: update kv-phimai ($(date '+%Y-%m-%d %H:%M'))"
fi

PENDING_FILES="$(git status --porcelain | sed -E 's/^...//; s/^.* -> //')"

if [ "$DRY_RUN" = true ]; then
  echo "=== DRY RUN ==="
  echo "Branch         : $BRANCH"
  echo "Version        : $CURRENT_VERSION -> $TARGET_VERSION"
  echo "Commit message : $COMMIT_MSG"
  echo "Run tests      : $RUN_TESTS"
  echo "Docker push    : $BUILD_DOCKER"
  echo "Tag            : ${TAG_NAME:-<none>}"
  echo "Git forges     : $FORGEJO_REMOTE | $GITLAB_REMOTE | $GITHUB_REMOTE"
  echo "Pending files  :"
  if [ -n "$PENDING_FILES" ]; then
    while IFS= read -r pf; do
      echo "  $pf"
    done <<< "$PENDING_FILES"
    check_sensitive_files "$PENDING_FILES"
  else
    echo "  (working tree clean — would sync existing HEAD)"
  fi
  exit 0
fi

if [ -n "$BUMP_MODE" ] && [ "$TARGET_VERSION" != "$CURRENT_VERSION" ]; then
  echo "[push.sh] Bumping backend version: $CURRENT_VERSION -> $TARGET_VERSION"
  apply_backend_version "$TARGET_VERSION"
fi

if [ -n "$(git status --porcelain)" ]; then
  git add -A
  STAGED_FILES="$(git diff --cached --name-only)"
  check_sensitive_files "$STAGED_FILES"

  if [ "$RUN_TESTS" = true ] && echo "$STAGED_FILES" | grep -q '^backend/'; then
    run_backend_tests
  fi

  echo "[push.sh] Committing staged changes..."
  git commit -m "$COMMIT_MSG"
else
  echo "[push.sh] Working tree is clean; pushing current $BRANCH to all forges..."
fi

if [ -n "$TAG_NAME" ]; then
  if git rev-parse -q --verify "refs/tags/$TAG_NAME" >/dev/null; then
    echo "[push.sh] Tag $TAG_NAME already exists locally."
  else
    echo "[push.sh] Creating annotated tag $TAG_NAME..."
    git tag -a "$TAG_NAME" -m "Release $TAG_NAME"
  fi
fi

PUSH_ERRORS=0
push_forge() {
  local label="$1"
  local remote="$2"
  echo "[push.sh] Pushing $BRANCH to $label ($remote)..."
  if git push "$remote" "$BRANCH"; then
    if [ -n "$TAG_NAME" ]; then
      git push "$remote" "$TAG_NAME" || {
        echo "[push.sh] FAILED tag push to $label" >&2
        PUSH_ERRORS=$((PUSH_ERRORS + 1))
      }
    fi
    echo "[push.sh] OK: $label"
  else
    echo "[push.sh] FAILED: $label" >&2
    PUSH_ERRORS=$((PUSH_ERRORS + 1))
  fi
}

push_forge "Forgejo" "$FORGEJO_REMOTE"
push_forge "GitLab" "$GITLAB_REMOTE"
push_forge "GitHub" "$GITHUB_REMOTE"

if [ "$PUSH_ERRORS" -gt 0 ]; then
  echo "[push.sh] Completed with $PUSH_ERRORS git push failure(s)." >&2
  exit 1
fi

if [ "$BUILD_DOCKER" = true ]; then
  echo "[push.sh] Building linux/amd64 Docker image (version $TARGET_VERSION)..."
  docker build --platform linux/amd64 \
    -t "${DOCKER_HUB_IMAGE}:latest" \
    -t "${DOCKER_HUB_IMAGE}:${TARGET_VERSION}" \
    -t "${FORGEJO_REGISTRY_IMAGE}:latest" \
    -t "${FORGEJO_REGISTRY_IMAGE}:${TARGET_VERSION}" \
    -t "${GHCR_IMAGE}:latest" \
    -t "${GHCR_IMAGE}:${TARGET_VERSION}" \
    "$ROOT_DIR"

  for img in \
    "${DOCKER_HUB_IMAGE}:latest" "${DOCKER_HUB_IMAGE}:${TARGET_VERSION}" \
    "${FORGEJO_REGISTRY_IMAGE}:latest" "${FORGEJO_REGISTRY_IMAGE}:${TARGET_VERSION}" \
    "${GHCR_IMAGE}:latest" "${GHCR_IMAGE}:${TARGET_VERSION}"; do
    echo "[push.sh] Pushing $img..."
    docker push "$img"
  done
fi

echo "[push.sh] All done! HEAD=$(git rev-parse --short HEAD) ($BRANCH)"
