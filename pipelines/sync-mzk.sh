#!/usr/bin/env bash
set -euo pipefail

# ==========================================
# Default Configuration
# ==========================================
MODE="update"
SKIP_DOWNLOAD=false
TARGET_PROFILE=""
USE_DATE_SUFFIX=true
DATE_SUFFIX=$(date +"%d-%m-%Y")
BASE_DIR=""
CONFIG_FILE="src/main/resources/config.properties"
DATE_PARAM=""

# Hardcoded list of all libraries
ALL_PROFILES=("czt01" "sbp01" "mzk01" "mzk03")

# Helper
format_date() {
  local val=$1  # e.g., "1" (for days ago) or "2026-03-26"
  if date -v-1d >/dev/null 2>&1; then
    # macOS (BSD)
    [[ "$val" =~ ^[0-9]+$ ]] && date -v-"$val"d +"%d-%m-%Y" || date -j -f "%Y-%m-%d" "$val" +"%d-%m-%Y"
  else
    # Linux (GNU)
    [[ "$val" =~ ^[0-9]+$ ]] && date -d "$val days ago" +"%d-%m-%Y" || date -d "$val" +"%d-%m-%Y"
  fi
}

# ==========================================
# Argument Parsing
# ==========================================
while [[ $# -gt 0 ]]; do
  case $1 in
    -p|--profile)    TARGET_PROFILE="$2"; shift 2 ;;
    --skip-download) SKIP_DOWNLOAD=true; shift ;;
    --full)          MODE="full"; shift ;;
    --base-dir)      BASE_DIR="$2"; shift 2 ;;
    -c|--config)     CONFIG_FILE="$2"; shift 2 ;;
    -y|--yesterday)  DATE_PARAM="-y";            DATE_SUFFIX=$(format_date 1);    shift ;;
    -d|--date)       DATE_PARAM="-d $2";         DATE_SUFFIX=$(format_date "$2"); shift 2 ;;
    --days-ago)      DATE_PARAM="--days-ago $2"; DATE_SUFFIX=$(format_date "$2"); shift 2 ;;
    -h|--help)
      echo "Usage: $0 [OPTIONS]"
      echo "  -p, --profile <name>   Run only for a specific library (e.g., mzk01)"
      echo "  --skip-download        Skip the download step"
      echo "  --full                 Run a full download/index instead of an update"
      echo "  --base-dir <dir>       Override output directory (Default: ./data/download/<mode>-<date>)"
      echo "  -c, --config <file>    Override config file (Default: $CONFIG_FILE)"
      echo "  -y, --yesterday        Use yesterday's date for export (Default for updates)"
      echo "  -d, --date <YYYY-MM-DD> Specific export date"
      echo "  --days-ago <num>       Relative export date (e.g. 1 for yesterday, 7 for last week)"
      exit 0
      ;;
    *) echo "Unknown parameter: $1"; exit 1 ;;
  esac
done

# ==========================================
# Determine Base Directory
# ==========================================
if [[ -n "$BASE_DIR" ]]; then
  BASE_DIR="$BASE_DIR"
elif [[ "$USE_DATE_SUFFIX" == true ]]; then
  BASE_DIR="./data/download/${MODE}-${DATE_SUFFIX}"
else
  BASE_DIR="./data/download/${MODE}"
fi

# ==========================================
# Profile Selection
# ==========================================
if [[ -n "$TARGET_PROFILE" ]]; then
  PROFILES=("$TARGET_PROFILE")
else
  PROFILES=("${ALL_PROFILES[@]}")
fi

echo "=========================================="
echo " Starting Importer Pipeline"
echo " Mode:      $MODE"
echo " Base Dir:  $BASE_DIR"
echo " Config:    $CONFIG_FILE"
echo " Profiles:  ${PROFILES[*]}"
echo " Today:     $(date)"
echo " Date:      $DATE_SUFFIX"
echo "=========================================="

# Ensure base directory exists
mkdir -p "$BASE_DIR"

# ==========================================
# 1. Download Phase
# ==========================================
if [[ "$SKIP_DOWNLOAD" == false ]]; then
  echo ""
  echo ">>> Phase 1: Downloading Data"

  DOWNLOAD_ARGS=("--output" "$BASE_DIR")

  if [[ "$MODE" == "full" ]]; then
    DOWNLOAD_ARGS+=("--full")
  fi

  # Apply date parameters
  if [[ -n "$DATE_PARAM" ]]; then
    DOWNLOAD_ARGS+=("$DATE_PARAM")
  elif [[ "$MODE" == "update" ]]; then
    # Default to yesterday for standard updates if no date param is provided
    DOWNLOAD_ARGS+=("--yesterday")
  fi

  # Use the first profile in our current execution list to run the download
  DOWNLOAD_PROFILE="${PROFILES[0]}"
  echo "Executing download using profile: $DOWNLOAD_PROFILE"
  ./run.sh -p "$DOWNLOAD_PROFILE" download "${DOWNLOAD_ARGS[@]}"
else
  echo ""
  echo ">>> Phase 1: Download Skipped"
fi

# ==========================================
# 2. Index & Delete Phase
# ==========================================
echo ""
echo ">>> Phase 2: Processing Libraries"

for prof in "${PROFILES[@]}"; do
  echo "------------------------------------------"
  echo " Processing Profile: $prof"

  ENV_FILE="./profiles/${prof}.env"
  if [[ ! -f "$ENV_FILE" ]]; then
    echo " [!] Error: Profile file $ENV_FILE not found! Skipping..."
    continue
  fi

  if [[ "$MODE" == "full" ]]; then
    # --------------------------------------------------
    # FULL MODE LOGIC
    # --------------------------------------------------
    FILE_FULL_NAME=$(grep -E '^FILE_FULL_NAME=' "$ENV_FILE" | cut -d '=' -f2- | tr -d '"' | tr -d "'" || true)

    if [[ -z "$FILE_FULL_NAME" ]]; then
      echo " [!] Error: FILE_FULL_NAME missing in $ENV_FILE. Skipping..."
      continue
    fi

    FULL_FILE="$BASE_DIR/$FILE_FULL_NAME"

    # Run Index Local (Full)
    if [[ -f "$FULL_FILE" ]]; then
      echo " [+] Indexing full local data for $prof..."
      ./run.sh -p "$prof" index local --input "$FULL_FILE" --config "$CONFIG_FILE"
    else
      echo " [?] Warning: Full data file not found ($FULL_FILE)"
    fi

    # Deletions are skipped in full mode
    echo " [i] Skipping deletions (not applicable in full mode)."

  else
    # --------------------------------------------------
    # UPDATE MODE LOGIC
    # --------------------------------------------------
    FILE_UPDATE_NAME=$(grep -E '^FILE_UPDATE_NAME=' "$ENV_FILE" | cut -d '=' -f2- | tr -d '"' | tr -d "'" || true)
    FILE_DELETE_NAME=$(grep -E '^FILE_DELETE_NAME=' "$ENV_FILE" | cut -d '=' -f2- | tr -d '"' | tr -d "'" || true)

    if [[ -z "$FILE_UPDATE_NAME" || -z "$FILE_DELETE_NAME" ]]; then
      echo " [!] Error: FILE_UPDATE_NAME or FILE_DELETE_NAME missing in $ENV_FILE. Skipping..."
      continue
    fi

    UPDATE_FILE="$BASE_DIR/$FILE_UPDATE_NAME"
    DELETE_FILE="$BASE_DIR/$FILE_DELETE_NAME"

    # Run Index Local (Updates)
    if [[ -f "$UPDATE_FILE" ]]; then
      echo " [+] Indexing local updates for $prof..."
      ./run.sh -p "$prof" index local --input "$UPDATE_FILE" --config "$CONFIG_FILE"
    else
      echo " [?] Warning: Update file not found ($UPDATE_FILE)"
    fi

    # Run Index Delete
    if [[ -f "$DELETE_FILE" ]]; then
      echo " [-] Indexing deletions for $prof..."
      ./run.sh -p "$prof" index delete --input "$DELETE_FILE" --config "$CONFIG_FILE"
    else
      echo " [?] Warning: Delete file not found ($DELETE_FILE)"
    fi
  fi

done

echo ""
echo "=========================================="
echo " Pipeline Finished Successfully!"
echo "=========================================="