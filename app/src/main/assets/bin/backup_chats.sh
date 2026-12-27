#!/system/bin/sh
# Monarch AI (MAT) — Backup Chat Transcripts
# Usage: backup_chats.sh <chats_dir> <backup_dir>
set -eu

CHATS_DIR="${1:-}"
BACKUP_DIR="${2:-}"

if [ -z "$CHATS_DIR" ] || [ ! -d "$CHATS_DIR" ]; then
    echo "Error: chats directory missing."
    exit 1
fi

mkdir -p "$BACKUP_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="${BACKUP_DIR}/mat_chats_${STAMP}.tar.gz"
tar -czf "$OUT" -C "$CHATS_DIR" .
echo "MAT_BACKUP_PATH=$OUT"
