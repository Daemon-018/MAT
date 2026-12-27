#!/system/bin/sh
# Monarch AI (MAT) — Restore Chat Transcripts
# Usage: restore_chats.sh <archive_path> <chats_dir>
set -eu

ARCHIVE="${1:-}"
CHATS_DIR="${2:-}"

if [ -z "$ARCHIVE" ] || [ ! -f "$ARCHIVE" ]; then
    echo "Error: backup archive not found: $ARCHIVE"
    exit 1
fi

mkdir -p "$CHATS_DIR"
tar -xzf "$ARCHIVE" -C "$CHATS_DIR"
echo "MAT_RESTORED_FROM=$ARCHIVE"
