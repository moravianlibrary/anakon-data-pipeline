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
    --full)          MODE="full"; shift ;;
    -c|--config)     CLI_CONFIG="$2"; shift 2 ;;
    --yesterday)     DATE_PARAM=$(format_date 1);    shift ;;
    -d|--date)       DATE_PARAM=$(format_date "$2"); shift 2 ;;
    --days-ago)      DATE_PARAM=$(format_date "$2"); shift 2 ;;
    -h|--help)
      echo "Usage: $0 [OPTIONS]"
      echo "  -p, --profile <name>   Run only for a specific profile (e.g., a)"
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

  if [[ "$MODE" == "full" ]]; then
    ./run.sh -p "$prof" index aleph --config "$CURRENT_CONFIG"
  else
    ./run.sh -p "$prof" index aleph --from "$DATE_PARAM" --config "$CURRENT_CONFIG"
  fi
done

echo ""
echo "=========================================="
echo " Pipeline Finished Successfully!"
echo "=========================================="