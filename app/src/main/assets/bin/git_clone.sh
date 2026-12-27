#!/system/bin/sh
# Monarch AI (MAT) — Safe Public HTTPS Git Cloner
# Usage: git_clone.sh <public https:// url> [folder_name]
set -eu

HOME_DIR="${HOME:-$(pwd)}"
REPO_URL="${1:-}"
FOLDER_NAME="${2:-}"

if [ -z "$REPO_URL" ]; then
    echo "Error: no repository URL given."
    exit 1
fi

case "$REPO_URL" in
    https://*) ;;
    *)
        echo "Error: only https:// URLs are allowed (got: $REPO_URL)"
        exit 1
        ;;
esac

if [ -z "$FOLDER_NAME" ]; then
    FOLDER_NAME="$(basename "${REPO_URL%/}")"
    FOLDER_NAME="${FOLDER_NAME%.git}"
fi

case "$FOLDER_NAME" in
    ""|"."|".."|*/*|*" "*|*";"*|*"&"*|*"|"*)
        echo "Error: invalid folder name '$FOLDER_NAME'"
        exit 1
        ;;
esac

if ! command -v git >/dev/null 2>&1; then
    echo "Error: git is not installed. Run '1. Debian Proot' first."
    exit 1
fi

TARGET="${HOME_DIR}/${FOLDER_NAME}"
if [ -e "$TARGET" ]; then
    echo "Error: target '$TARGET' already exists."
    exit 1
fi

export GIT_TERMINAL_PROMPT=0
echo "[MAT] Cloning $REPO_URL -> $TARGET"
git clone --depth 1 --progress "$REPO_URL" "$TARGET"
echo "MAT_CLONED_PATH=$TARGET"
