#!/usr/bin/env bash
set -Eeuo pipefail

VERSION="1.13.1"
ARCH="$(dpkg --print-architecture)"
case "$ARCH" in
  amd64|arm64) ;;
  *)
    echo "Неподдерживаемая архитектура: $ARCH" >&2
    exit 1
    ;;
esac

if [[ "$(id -u)" -ne 0 ]]; then
  echo "Запустите скрипт от root: sudo $0" >&2
  exit 1
fi

ASSET="node_exporter-${VERSION}.linux-${ARCH}.tar.gz"
BASE_URL="https://github.com/prometheus/node_exporter/releases/download/v${VERSION}"
TEMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TEMP_DIR"' EXIT

curl --fail --location --silent --show-error "${BASE_URL}/${ASSET}" --output "${TEMP_DIR}/${ASSET}"
curl --fail --location --silent --show-error "${BASE_URL}/sha256sums.txt" --output "${TEMP_DIR}/sha256sums.txt"
(
  cd "$TEMP_DIR"
  grep "  ${ASSET}$" sha256sums.txt | sha256sum --check --status
)

id node_exporter >/dev/null 2>&1 || useradd --system --no-create-home --shell /usr/sbin/nologin node_exporter
tar -xzf "${TEMP_DIR}/${ASSET}" -C "$TEMP_DIR"
install -o root -g root -m 0755 "${TEMP_DIR}/node_exporter-${VERSION}.linux-${ARCH}/node_exporter" /usr/local/bin/node_exporter
install -o root -g root -m 0644 "$(dirname "$0")/node-exporter.service" /etc/systemd/system/node-exporter.service

systemctl daemon-reload
systemctl enable --now node-exporter
systemctl --no-pager --full status node-exporter
