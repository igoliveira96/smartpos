#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"

if [[ ! -f ./gradlew ]]; then
    printf '%s\n' 'ERRO: gradlew ausente na raiz do projeto. Instale o harness em um projeto Gradle com wrapper.' >&2
    exit 2
fi

if command -v git >/dev/null 2>&1 && git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    printf '%s\n' 'Verificando diffs Git...'
    git diff --check
    git diff --cached --check
    printf '%s\n' 'Verificando arquivos sensíveis versionados...'
    sensitive_files="$(git ls-files -- '.env' '.env.*' ':(glob)**/.env' ':(glob)**/.env.*' \
        '*.p12' '*.pfx' '*.jks' '*.key' '*.pem' ':(exclude).env.example')"
    if [[ -n "$sensitive_files" ]]; then
        printf '%s\n' 'ERRO: arquivos de credenciais ou chaves versionados:' "$sensitive_files" >&2
        exit 1
    fi
else
    printf '%s\n' 'AVISO: Git indisponível ou workspace sem repositório; diffs não verificados.'
fi

printf '%s\n' 'Executando verificações do Gradle...'
bash ./gradlew check --console=plain

printf '%s\n' 'OK: verificações disponíveis concluídas.'
