#!/usr/bin/env bash
set -euo pipefail
FILE="app/src/main/assets/umbra/adapters.json"
case "${1:-}" in
  keygen)
    out="${2:-adapters-private.pem}"
    [ -e "$out" ] && { echo "refusing to overwrite $out"; exit 1; }
    openssl ecparam -name prime256v1 -genkey -noout -out "$out"
    echo "Private key written to $out. Keep it secret and out of git."
    echo "Public key (set as the ADAPTERS_PUBLIC_KEY repository variable):"
    openssl ec -in "$out" -pubout -outform DER 2>/dev/null | base64 | tr -d '\n'
    echo
    ;;
  sign)
    key="${2:?usage: sign-adapters.sh sign PRIVATE_KEY.pem}"
    tmp="$(mktemp)"
    trap 'rm -f "$tmp"' EXIT
    openssl dgst -sha256 -sign "$key" -out "$tmp" "$FILE"
    base64 < "$tmp" | tr -d '\n' > "$FILE.sig"
    echo "Signed $FILE -> $FILE.sig"
    ;;
  *)
    echo "usage: sign-adapters.sh keygen [OUT.pem] | sign PRIVATE_KEY.pem"
    exit 1
    ;;
esac
