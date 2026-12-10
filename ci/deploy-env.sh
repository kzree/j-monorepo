#!/bin/bash
#
# Prepares a service's app config for deploy. Run from services/<name>, before the kemit deploy template.
#
# Why: the kemit template fills manifests with envsubst, which turns an unset ${X} into "". Spring treats "" as a
# value, so the defaults in application.yml would never apply. This script only passes on what CI actually sets.
#
# Writes manifests/secrets/env.yaml: Secret <name>-service-env with every application.yml placeholder CI sets.
#
# Fails when a placeholder without a default (a secret, e.g. ${DB_PASSWORD}) is not set in CI.

set -eo pipefail

APP_CONFIG="src/main/resources/application.yml"
SECRET_FILE="manifests/secrets/env.yaml"

main() {
  write_config_secret
}

write_config_secret() {
  local name value
  local set_by_ci=() using_default=() missing=() secret_entries=()

  for name in $(placeholder_names); do
    value="${!name}"

    if [[ -n "$value" ]]; then
      set_by_ci+=("$name")
      secret_entries+=("$name: \"$(base64_encode "$value")\"")
    elif has_default "$name"; then
      using_default+=("$name")
    else
      missing+=("$name")
    fi
  done

  write_secret_manifest "${secret_entries[@]}"

  echo "Set by CI:                    ${set_by_ci[*]:-none}"
  echo "Default from application.yml: ${using_default[*]:-none}"

  if [[ ${#missing[@]} -gt 0 ]]; then
    echo "❌ Not set in CI and no default in $APP_CONFIG: ${missing[*]}"
    exit 1
  fi
}

# application.yml without its comment lines.
config_lines() {
  grep -v '^[[:space:]]*#' "$APP_CONFIG"
}

# Names of all ${NAME} and ${NAME:default} placeholders, once each. Lowercase ones like ${random.uuid} are Spring's.
placeholder_names() {
  config_lines | grep -oE '\$\{[A-Z][A-Z0-9_]*' | cut -c3- | sort -u
}

# True unless the name is used somewhere as ${NAME}, without a default.
has_default() {
  ! config_lines | grep -qF "\${$1}"
}

# Secret data must be base64. It also keeps values with $ or quotes safe from envsubst and YAML. The caller quotes
# the result: base64 can be all digits (e.g. 5467), which YAML would read as a number.
base64_encode() {
  printf '%s' "$1" | base64 | tr -d '\n'
}

# ${CI_PROJECT_NAME} and ${NAMESPACE} are filled in later by the kemit template's envsubst.
write_secret_manifest() {
  mkdir -p "$(dirname "$SECRET_FILE")"
  {
    echo 'apiVersion: v1'
    echo 'kind: Secret'
    echo 'metadata:'
    echo '  name: ${CI_PROJECT_NAME}-env'
    echo '  namespace: ${NAMESPACE}'
    echo 'type: Opaque'
    if [[ $# -eq 0 ]]; then
      echo 'data: {}'
    else
      echo 'data:'
      printf '  %s\n' "$@"
    fi
  } > "$SECRET_FILE"
}

main
