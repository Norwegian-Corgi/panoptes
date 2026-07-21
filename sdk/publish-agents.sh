#!/usr/bin/env bash
# Build every example agent under sdk/examples/ and copy its JAR into ./agents/
# so the running Panoptes platform can load it. JAR is named after the module
# directory (e.g. sdk/examples/hello -> agents/hello.jar) so registrations
# stay stable across version bumps.
#
# Usage:
#   sdk/publish-agents.sh              # build + publish
#   sdk/publish-agents.sh --no-build   # skip mvn, only copy what's already in target/

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" &> /dev/null && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." &> /dev/null && pwd)"
EXAMPLES_DIR="$SCRIPT_DIR/examples"
AGENTS_DIR="$REPO_ROOT/agents"

BUILD=1
for arg in "$@"; do
    case "$arg" in
        --no-build) BUILD=0 ;;
        -h|--help)
            sed -n 's/^# //p; s/^#$//p' "$0" | head -8
            exit 0
            ;;
        *)
            echo "unknown flag: $arg" >&2
            exit 2
            ;;
    esac
done

if [[ ! -d "$EXAMPLES_DIR" ]]; then
    echo "no sdk/examples directory found at $EXAMPLES_DIR" >&2
    exit 1
fi

mkdir -p "$AGENTS_DIR"

if [[ "$BUILD" == "1" ]]; then
    echo "Building panoptes-sdk (dependency of every example)..."
    (cd "$REPO_ROOT" && mvn -q -pl sdk -am install)
    for module_dir in "$EXAMPLES_DIR"/*/; do
        module_name="$(basename "$module_dir")"
        echo "Building sdk/examples/$module_name..."
        (cd "$REPO_ROOT" && mvn -q -pl "sdk/examples/$module_name" package)
    done
    echo ""
fi

echo "Publishing to $AGENTS_DIR/"
count=0
for module_dir in "$EXAMPLES_DIR"/*/; do
    module_name="$(basename "$module_dir")"
    jar_file="$(find "$module_dir/target" -maxdepth 1 -type f -name '*.jar' \
        -not -name '*-sources.jar' -not -name '*-javadoc.jar' 2>/dev/null | head -1)"
    if [[ -z "$jar_file" ]]; then
        echo "  WARN: $module_name has no JAR in target/ (rerun without --no-build)" >&2
        continue
    fi
    dest="$AGENTS_DIR/$module_name.jar"
    cp "$jar_file" "$dest"
    echo "  $module_name.jar  <- $(basename "$jar_file")"
    count=$((count + 1))
done
echo ""
echo "Published $count agent(s)."
