#!/usr/bin/env bash
set -euo pipefail

# Build clean static production bundle into ./dist with localhost URLs removed.
# Usage (Vercel / Netlify): SFMS_API_BASE_URL="https://your-backend.onrender.com/api" bash build-prod.sh

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIST_DIR="${SCRIPT_DIR}/dist"
API_BASE="${SFMS_API_BASE_URL:-/api}"

rm -rf "${DIST_DIR}"
mkdir -p "${DIST_DIR}"

cp "${SCRIPT_DIR}/index.html" "${DIST_DIR}/index.html"
cp -R "${SCRIPT_DIR}/css" "${DIST_DIR}/css"
cp -R "${SCRIPT_DIR}/js" "${DIST_DIR}/js"
cp -R "${SCRIPT_DIR}/pages" "${DIST_DIR}/pages"
cp -R "${SCRIPT_DIR}/assets" "${DIST_DIR}/assets"

# Write production runtime API base URL
cat > "${DIST_DIR}/js/env-config.js" <<EOF
window.SFMS_ENV = {
  API_BASE_URL: "${API_BASE}"
};
EOF

# Remove localhost development fallback block from config.js
awk '/\/\/ DEV_ONLY_START/{skip=1; next} /\/\/ DEV_ONLY_END/{skip=0; next} !skip' \
  "${SCRIPT_DIR}/js/config.js" > "${DIST_DIR}/js/config.js"

if grep -qi "localhost" "${DIST_DIR}/js/config.js"; then
  echo "ERROR: localhost URL still detected in production config.js" >&2
  exit 1
fi

echo "Production frontend built in ${DIST_DIR} (API_BASE_URL=${API_BASE})"
