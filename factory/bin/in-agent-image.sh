#!/usr/bin/env bash
# Runs a command in the agents' image, on the local repository mounted at /workspace/repo.
# Same tools, same versions as the factory: a green result here is green there.
#   factory/bin/in-agent-image.sh bash factory/gates.sh --local
set -euo pipefail

IMAGE="${FACTORY_IMAGE:-foulee-android-agent:dev}"
ROOT="$(git rev-parse --show-toplevel)"
cd "$ROOT"

if ! docker image inspect "$IMAGE" >/dev/null 2>&1; then
  echo "image $IMAGE missing: building it (docker compose build)"
  docker compose build
fi

# Host path in the format Docker Desktop expects (Windows), or as is (Linux, macOS).
host_root="$(pwd -W 2>/dev/null || pwd)"
tty_flag=()
[ -t 0 ] && [ -t 1 ] && tty_flag=(-it)

MSYS_NO_PATHCONV=1 exec docker run --rm --platform linux/amd64 ${tty_flag[@]+"${tty_flag[@]}"} \
  --entrypoint bash \
  -v "$host_root:/workspace/repo" \
  -v foulee-android_gradle-home:/home/factory/.gradle \
  -w /workspace/repo \
  "$IMAGE" \
  -c 'git config --global --add safe.directory /workspace/repo && exec "$@"' -- "$@"
