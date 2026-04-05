#!/usr/bin/env bash
set -euo pipefail

PROFILE=""
ARGS=()
JAVA="java"

# -----------------------------
# Parse wrapper arguments
# -----------------------------
while [[ $# -gt 0 ]]; do
  case "$1" in
    -p|--profile)
      PROFILE="$2"
      shift 2
      ;;
    *)
      ARGS+=("$1")
      shift
      ;;
  esac
done

if [[ ${#ARGS[@]} -eq 0 ]]; then
  [ -f "./gradlew" ] && ./gradlew -q clean build
  $JAVA -jar build/libs/anakon-data-pipeline-1.0.jar --help
  exit 0
fi

# -----------------------------
# Load profile
# -----------------------------
if [[ -n "$PROFILE" ]]; then
  PROFILE_FILE="profiles/${PROFILE}.env"

  if [[ ! -f "$PROFILE_FILE" ]]; then
    echo "Profile not found: $PROFILE_FILE"
    exit 1
  fi

  source "$PROFILE_FILE"
fi

# -----------------------------
# Detect command path
# -----------------------------
CMD1="${ARGS[0]:-}"
CMD2="${ARGS[1]:-}"

COMMAND="$CMD1"
if [[ "$CMD1" == "index" && -n "$CMD2" ]]; then
  COMMAND="$CMD1 $CMD2"
fi
if [[ "$CMD1" == "download" && -n "$CMD2" ]]; then
  COMMAND="$CMD1 $CMD2"
fi

# -----------------------------
# Default arguments
# -----------------------------
# Initialize as empty array
DEFAULT_ARGS=()

case "$COMMAND" in

  split)
    [[ -n "${SPLIT_INPUT:-}" ]]   && DEFAULT_ARGS+=("--input=$SPLIT_INPUT")
    [[ -n "${SPLIT_OUTPUT:-}" ]]  && DEFAULT_ARGS+=("--output=$SPLIT_OUTPUT")
    [[ -n "${RECORDS_PER_SPLIT:-}" ]] && DEFAULT_ARGS+=("--records=$RECORDS_PER_SPLIT")
    ;;

  "index aleph")
    [[ -n "${CONFIG_FILE:-}" ]] && DEFAULT_ARGS+=("--config=$CONFIG_FILE")
    [[ -n "${LIBRARY_ID:-}" ]]  && DEFAULT_ARGS+=("--library=$LIBRARY_ID")
    [[ -n "${BASE_ID:-}" ]]     && DEFAULT_ARGS+=("--base=$BASE_ID")
    [[ -n "${ADDITIONAL_CONTROL_FIELDS:-}" ]] && DEFAULT_ARGS+=("--control-fields=$ADDITIONAL_CONTROL_FIELDS")
    [[ -n "${ALEPH_SET:-}" ]]   && DEFAULT_ARGS+=("--set=$ALEPH_SET")
    ;;

  "index local")
    [[ -n "${CONFIG_FILE:-}" ]] && DEFAULT_ARGS+=("--config=$CONFIG_FILE")
    [[ -n "${LIBRARY_ID:-}" ]]  && DEFAULT_ARGS+=("--library=$LIBRARY_ID")
    [[ -n "${BASE_ID:-}" ]]     && DEFAULT_ARGS+=("--base=$BASE_ID")
    [[ -n "${ADDITIONAL_CONTROL_FIELDS:-}" ]] && DEFAULT_ARGS+=("--control-fields=$ADDITIONAL_CONTROL_FIELDS")
    [[ -n "${INDEX_INPUT:-}" ]] && DEFAULT_ARGS+=("--input=$INDEX_INPUT")
    ;;

  "index delete")
    [[ -n "${CONFIG_FILE:-}" ]] && DEFAULT_ARGS+=("--config=$CONFIG_FILE")
    [[ -n "${LIBRARY_ID:-}" ]]  && DEFAULT_ARGS+=("--library=$LIBRARY_ID")
    [[ -n "${BASE_ID:-}" ]]     && DEFAULT_ARGS+=("--base=$BASE_ID")
    [[ -n "${DELETE_INPUT:-}" ]] && DEFAULT_ARGS+=("--input=$DELETE_INPUT")
    ;;

  "download mzk")
    [[ -n "${DOWNLOAD_OUTPUT:-}" ]] && DEFAULT_ARGS+=("--output=$DOWNLOAD_OUTPUT")
    [[ -n "${DOWNLOAD_FULL:-}" ]] && DEFAULT_ARGS+=("--full")
    ;;

  "download aleph")
    [[ -n "${DOWNLOAD_OUTPUT:-}" ]] && DEFAULT_ARGS+=("--output=$DOWNLOAD_OUTPUT")
    [[ -n "${ALEPH_SET:-}" ]]   && DEFAULT_ARGS+=("--set=$ALEPH_SET")
    ;;

esac

# -----------------------------
# Check if option already set
# -----------------------------
normalize_flag() {
  local cmd_context="$1"
  local flag="$2"

  # Remove leading dashes and everything after =
  local clean="${flag%%=*}"
  clean="${clean#-}"
  clean="${clean#-}"

  # Define mappings here.
  # If a flag isn't here, it just uses the name as-is.
  case "$clean" in
    i) echo "input" ;;
    o) echo "output" ;;
    l) echo "library" ;;
    b) echo "base" ;;
    c) echo "config" ;;
    r) echo "records" ;;
    y) echo "yesterday" ;;
    f)
      if [[ "$cmd_context" == "download" ]]; then
        echo "from-date"
      else
        echo "file"
      fi
      ;;

    # If it's already a long flag, it just returns the clean name
    *) echo "$clean" ;;
  esac
}

has_flag() {
  local search_flag
  search_flag=$(normalize_flag "$COMMAND" "$1")
  shift

  for arg in ${@+"$@"}; do
    # Only check strings starting with -
    if [[ "$arg" == -* ]]; then
      local current_flag
      current_flag=$(normalize_flag "$COMMAND" "$arg")
      if [[ "$current_flag" == "$search_flag" ]]; then
        return 0
      fi
    fi
  done
  return 1
}

FINAL_ARGS=("${ARGS[@]}")

# Fix: Use ${DEFAULT_ARGS[@]+"${DEFAULT_ARGS[@]}"} to avoid "unbound variable"
# error on older Bash versions when the array is empty.
for opt in ${DEFAULT_ARGS[@]+"${DEFAULT_ARGS[@]}"}; do
  key="${opt%%=*}"

  if ! has_flag "$key" "${ARGS[@]}"; then
    FINAL_ARGS+=("$opt")
  fi
done

# -----------------------------
# Execute
# -----------------------------
#echo "--> Executing: ${FINAL_ARGS[*]}"
[ -f "./gradlew" ] && ./gradlew -q clean build
$JAVA -jar build/libs/anakon-data-pipeline-1.0.jar ${FINAL_ARGS[*]}