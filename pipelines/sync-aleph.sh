#!/usr/bin/env bash
set -euo pipefail

# ==========================================
# Default Configuration
# ==========================================
MODE="update"
SKIP_DOWNLOAD=false
TARGET_PROFILE=""
USE_DATE_SUFFIX=true
DATE_PARAM=$(date +"%d-%m-%Y")
CLI_CONFIG=""

# Hardcoded list of all profiles
ALL_PROFILES=("aut" "nkc" "sck" "skc")

# Helper: Format date for different OS
format_date() {
  local val=$1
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
    -c|--config)     CLI_CONFIG="$2"; shift 2 ;;
    --yesterday)     DATE_PARAM=$(format_date 1);    shift ;;
    -d|--date)       DATE_PARAM=$(format_date "$2"); shift 2 ;;
    --days-ago)      DATE_PARAM=$(format_date "$2"); shift 2 ;;
    -h|--help)
      echo "Usage: $0 [OPTIONS]"
      echo "  -p, --profile <name>   Run only for a specific profile (e.g., a)"
      echo "  --skip-download        Skip the download step"
      echo "  --full                 Run full download, split, and index"
      echo "  -c, --config <file>    Override global config file"
      echo "  --yesterday            Use yesterday's date"
      echo "  -d, --date <YYYY-MM-DD> Specific export date"
      echo "  --days-ago <num>       Relative export date"
      exit 0
      ;;
    *) echo "Unknown parameter: $1"; exit 1 ;;
  esac
done

# Profile Selection
PROFILES=(${TARGET_PROFILE:-"${ALL_PROFILES[@]}"})

echo "=========================================="
echo " Starting Importer Pipeline"
echo " Mode:      $MODE"
echo " Profiles:  ${PROFILES[*]}"
echo " Date:      $DATE_PARAM"
echo " Today:     $(date)"
echo "=========================================="

for prof in "${PROFILES[@]}"; do
  echo ""
  echo "##########################################"
  echo " Processing Profile: $prof"
  echo "##########################################"

  ENV_FILE="./profiles/${prof}.env"
  if [[ ! -f "$ENV_FILE" ]]; then
    echo " [!] Error: Profile file $ENV_FILE not found! Skipping..."
    continue
  fi

  # Load Environment Variables
  set -a; source "$ENV_FILE"; set +a

  # Local variables from .env or defaults
  CURRENT_CONFIG="${CLI_CONFIG:-$CONFIG_FILE}"

  # Resolve Directories based on Mode and Date
  [[ "$USE_DATE_SUFFIX" == "true" ]] && SUFFIX="-${DATE_PARAM}" || SUFFIX=""
  RUN_ID="${MODE}${SUFFIX}"

  DOWNLOAD_FILE=$(echo $DOWNLOAD_BASE_FILE | sed "s|{mode}|$RUN_ID|g;"| sed "s|{prof}|$prof|g;")
  SPLIT_DIR=$(echo $SPLIT_BASE_DIR | sed "s|{mode}|$RUN_ID|g;" | sed "s|{prof}|$prof|g;")

  # --------------------------------------------------
  # 1. Download Phase
  # --------------------------------------------------
  if [[ "$SKIP_DOWNLOAD" == false && "$MODE" == "full" ]]; then
    echo ">>> Phase 1: Downloading Data to $DOWNLOAD_FILE"

    ./run.sh -p "$prof" download aleph --output "$DOWNLOAD_FILE"
  else
    echo ">>> Phase 1: Download Skipped"
  fi

  if [[ "$MODE" == "full" ]]; then
    INPUT_FILE=$DOWNLOAD_FILE

    if [[ -f "$INPUT_FILE" ]]; then
      echo ">>> Phase 2a: Splitting Full File into $SPLIT_DIR"
      mkdir -p "$SPLIT_DIR"

      ./run.sh -p "$prof" split --input "$INPUT_FILE" --output "$SPLIT_DIR"

      echo ">>> Phase 2b: Indexing Split Directory"
      ./run.sh -p "$prof" index local --input "$SPLIT_DIR" --config "$CURRENT_CONFIG"
    else
      echo " [!] Error: Full data file not found at $INPUT_FILE"
    fi
  else
    ./run.sh -p "$prof" index aleph --from "$DATE_PARAM" --config "$CURRENT_CONFIG"
  fi
done

echo ""
echo "=========================================="
echo " Pipeline Finished Successfully!"
echo "=========================================="