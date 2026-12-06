#!/usr/bin/env bash
# Syncs the exported Kobweb static site (site/.kobweb/site/) into a local
# veldekar-site Git checkout for GitHub Pages deployment.
#
# Dry-run by default: previews changes without modifying the target repo.
# Pass --apply to sync files into the target checkout (never commits or pushes).
#
# Usage:
#   ./scripts/publish-site.sh [--apply] [--export] [--target <dir>]

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
EXPORT_DIR="$ROOT_DIR/site/.kobweb/site"
TARGET_DIR="${VELDEKAR_SITE_DIR:-$ROOT_DIR/../veldekar-site}"

APPLY=false
RUN_EXPORT=false

usage() {
    cat <<EOF
Usage: $(basename "$0") [OPTIONS]

Syncs site/.kobweb/site/ into a local veldekar-site Git checkout using rsync.
Defaults to a dry-run preview; nothing is modified unless --apply is passed.
Never commits or pushes to Git.

Options:
  --apply         Actually sync files into the target checkout (default: dry-run)
  --export        Run 'kobweb export --layout static' before syncing
  --target <dir>  Path to local veldekar-site checkout
                  (default: \$VELDEKAR_SITE_DIR or ../veldekar-site)
  -h, --help      Show this help message and exit
EOF
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --apply)
            APPLY=true
            shift
            ;;
        --export)
            RUN_EXPORT=true
            shift
            ;;
        --target)
            if [[ $# -lt 2 || -z "$2" ]]; then
                echo "Error: --target requires a directory argument." >&2
                exit 1
            fi
            TARGET_DIR="$2"
            shift 2
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            echo "Error: Unknown option '$1'" >&2
            usage >&2
            exit 1
            ;;
    esac
done

if [[ "$RUN_EXPORT" == true ]]; then
    echo "==> Running Kobweb static export in $ROOT_DIR/site..."
    (cd "$ROOT_DIR/site" && kobweb export --layout static)
fi

if [[ ! -d "$EXPORT_DIR" ]]; then
    echo "Error: Export directory not found at $EXPORT_DIR" >&2
    echo "Run '(cd site && kobweb export --layout static)' or pass --export." >&2
    exit 1
fi

for required_file in CNAME .nojekyll index.html; do
    if [[ ! -e "$EXPORT_DIR/$required_file" ]]; then
        echo "Error: Required exported file missing: $EXPORT_DIR/$required_file" >&2
        exit 1
    fi
done

CNAME_CONTENT="$(tr -d ' \t\r\n' < "$EXPORT_DIR/CNAME")"
if [[ "$CNAME_CONTENT" != "veldekar.com" ]]; then
    echo "Error: Expected $EXPORT_DIR/CNAME to contain 'veldekar.com', found '$CNAME_CONTENT'" >&2
    exit 1
fi

OVERSIZED_FILES="$(find "$EXPORT_DIR" -type f -size +90M)"
if [[ -n "$OVERSIZED_FILES" ]]; then
    echo "Error: Found exported files exceeding 90 MB (GitHub 100 MB hard limit):" >&2
    echo "$OVERSIZED_FILES" >&2
    exit 1
fi

if [[ ! -d "$TARGET_DIR" ]] || ! git -C "$TARGET_DIR" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    echo "Error: Target directory is not a Git working tree: $TARGET_DIR" >&2
    echo "Create or clone the veldekar-site repository first, for example:" >&2
    echo "  git clone git@github.com:<your-user>/veldekar-site.git \"$TARGET_DIR\"" >&2
    echo "  # or pass --target <path-to-veldekar-site>" >&2
    exit 1
fi

TARGET_DIR="$(cd "$TARGET_DIR" && pwd)"

if [[ -x "/opt/homebrew/bin/rsync" ]]; then
    RSYNC_BIN="/opt/homebrew/bin/rsync"
else
    RSYNC_BIN="rsync"
fi

RSYNC_ARGS=(
    -av
    --delete
    --exclude=.git
    --exclude=.DS_Store
)

if [[ "$APPLY" == false ]]; then
    RSYNC_ARGS+=(--dry-run --itemize-changes)
    echo "==> DRY RUN: Previewing sync from $EXPORT_DIR/ -> $TARGET_DIR/ (no files will be modified)"
    RSYNC_OUTPUT="$("$RSYNC_BIN" "${RSYNC_ARGS[@]}" "$EXPORT_DIR/" "$TARGET_DIR/")"
    printf '%s\n' "$RSYNC_OUTPUT"

    WORLD_TILE_CHANGES="$(printf '%s\n' "$RSYNC_OUTPUT" | awk '$1 ~ /^(>|<|c|h|\*deleting)/ && $2 ~ /^worldTiles\// && $2 !~ /\/$/ { c++ } END { print c+0 }')"
    ZONE_TILE_CHANGES="$(printf '%s\n' "$RSYNC_OUTPUT" | awk '$1 ~ /^(>|<|c|h|\*deleting)/ && $2 ~ /^zoneTiles\// && $2 !~ /\/$/ { c++ } END { print c+0 }')"

    echo ""
    echo "==> Dry-run tile impact: worldTiles=$WORLD_TILE_CHANGES file(s), zoneTiles=$ZONE_TILE_CHANGES file(s)"
    echo "==> Re-run with --apply to write changes to $TARGET_DIR"
else
    echo "==> APPLYING: Syncing $EXPORT_DIR/ -> $TARGET_DIR/"
    "$RSYNC_BIN" "${RSYNC_ARGS[@]}" "$EXPORT_DIR/" "$TARGET_DIR/"

    echo ""
    echo "==> Git status ($TARGET_DIR):"
    git -C "$TARGET_DIR" status --short

    echo ""
    echo "==> Git diff stat ($TARGET_DIR):"
    git -C "$TARGET_DIR" diff --stat

    PORCELAIN_STATUS="$(git -C "$TARGET_DIR" status --porcelain)"
    WORLD_TILE_CHANGES="$(printf '%s\n' "$PORCELAIN_STATUS" | awk '{ p = $NF } p ~ /^worldTiles\// { c++ } END { print c+0 }')"
    ZONE_TILE_CHANGES="$(printf '%s\n' "$PORCELAIN_STATUS" | awk '{ p = $NF } p ~ /^zoneTiles\// { c++ } END { print c+0 }')"

    echo ""
    echo "==> Tile churn summary: worldTiles=$WORLD_TILE_CHANGES path(s), zoneTiles=$ZONE_TILE_CHANGES path(s)"
    echo "==> Note: Changes have NOT been committed or pushed. Inspect and deploy manually:"
    echo "    git -C \"$TARGET_DIR\" status"
    echo "    git -C \"$TARGET_DIR\" add -A && git -C \"$TARGET_DIR\" commit -m \"Deploy site\""
    echo "    git -C \"$TARGET_DIR\" push origin main"
fi
