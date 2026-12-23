"""Readable error-code taxonomy, Formspree delivery, and PII-safe GitHub Issue fallback."""

from dataclasses import dataclass
import json
import os
from pathlib import Path
import platform
import re
import urllib.parse
import urllib.request

from . import APP_NAME, __version__
from .logger import get_recent_log, sanitize_log_text

FORMSPREE_ENDPOINT = "https://formspree.io/f/xbgykaap"
GITHUB_ISSUES_NEW_URL = "https://github.com/TebaldiMaster/CoinCalc/issues/new"
_EMAIL_RE = re.compile(r"[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}")


@dataclass(frozen=True)
class ErrorCatalogEntry:
    code: str
    short_name: str  # 1-3 words UPPER_SNAKE_CASE (RFC 9457 / AIP-193)
    description: str
    policy: str


ERROR_CATALOG: dict[str, ErrorCatalogEntry] = {
    "CC-NET-001": ErrorCatalogEntry(
        code="CC-NET-001",
        short_name="QUOTE_TIMEOUT",
        description="Falha de rede ou timeout ao buscar cotações online na fonte selecionada.",
        policy="retryable / cache_fallback",
    ),
    "CC-HIST-002": ErrorCatalogEntry(
        code="CC-HIST-002",
        short_name="CHART_HISTORY_FAILED",
        description="Falha ao carregar série histórica do gráfico para o par e período selecionados.",
        policy="fallback_available",
    ),
    "CC-SRC-003": ErrorCatalogEntry(
        code="CC-SRC-003",
        short_name="UNSUPPORTED_PAIR",
        description="Uma ou mais moedas selecionadas não possuem cotação disponível nesta fonte.",
        policy="fallback_available",
    ),
    "CC-UI-004": ErrorCatalogEntry(
        code="CC-UI-004",
        short_name="UNEXPECTED_UI_ERROR",
        description="Erro inesperado de execução ou interface no aplicativo.",
        policy="degraded",
    ),
    "CC-VAL-005": ErrorCatalogEntry(
        code="CC-VAL-005",
        short_name="INVALID_DATE_RANGE",
        description="Intervalo de datas inválido ou invertido (data inicial deve ser anterior à final).",
        policy="user_action_required",
    ),
    "CC-UPD-006": ErrorCatalogEntry(
        code="CC-UPD-006",
        short_name="UPDATE_CHECK_FAILED",
        description="Não foi possível consultar ou aplicar a atualização automática na plataforma.",
        policy="user_action_required",
    ),
    "CC-IO-007": ErrorCatalogEntry(
        code="CC-IO-007",
        short_name="STORAGE_IO_ERROR",
        description="Erro ao ler ou gravar configurações, atalho ou arquivos locais.",
        policy="degraded",
    ),
    "CC-CLIP-008": ErrorCatalogEntry(
        code="CC-CLIP-008",
        short_name="CLIPBOARD_UNAVAILABLE",
        description="Não foi possível gravar na área de transferência do sistema.",
        policy="retryable",
    ),
    "CC-DATA-009": ErrorCatalogEntry(
        code="CC-DATA-009",
        short_name="SOURCE_READ_STALLED",
        description="A fonte oficial de um cartão não pôde ser lida há mais de 48 horas.",
        policy="cache_fallback",
    ),
    "CC-DATA-010": ErrorCatalogEntry(
        code="CC-DATA-010",
        short_name="SOURCE_RULE_REVOKED",
        description="Tarifa ou imposto de um cartão revogado pela fonte oficial.",
        policy="user_action_required",
    ),
    "CC-SRC-013": ErrorCatalogEntry(
        code="CC-SRC-013",
        short_name="INVALID_RESPONSE",
        description="A fonte respondeu com erro ou com dados inválidos.",
        policy="retryable / cache_fallback",
    ),
    "CC-CRASH-001": ErrorCatalogEntry(
        code="CC-CRASH-001",
        short_name="UNHANDLED_EXCEPTION",
        description="Exceção não tratada capturada no encerramento inesperado da sessão anterior.",
        policy="fatal_next_launch_report",
    ),
}

# Backward-compatible map used by legacy callers/tests
ERROR_CODES: dict[str, str] = {k: v.description for k, v in ERROR_CATALOG.items()}


@dataclass
class AppErrorReport:
    code: str
    summary: str
    details: str
    source: str = ""
    currencies: str = ""
    extra_logs: str = ""


def error_subject_line(code: str) -> str:
    """Return strict '<CODE> <SHORT_NAME>' (no long description) sanitized against CRLF."""
    entry = ERROR_CATALOG.get(code)
    short = entry.short_name if entry else "APP_ERROR"
    return f"{code} {short}".replace("\r", " ").replace("\n", " ").strip()[:100]


def _silent_platform_label() -> str:
    sys_name = platform.system()
    release = platform.release()
    arch = platform.machine()
    install = "Flatpak" if Path("/.flatpak-info").exists() else (
        "DEB" if str(Path(__file__).resolve()).startswith("/usr/") else "Native/Source"
    )
    return f"{sys_name} {release} ({arch}, {install}) • {APP_NAME} v{__version__}"


def format_error_report_body(
    err: AppErrorReport,
    reply_email: str = "",
    user_context: str = "",
) -> str:
    """Format Wide-Event report ordered: Error+Desc -> Contact -> Summary+Platform -> Context -> Logs."""
    entry = ERROR_CATALOG.get(err.code)
    subject_token = error_subject_line(err.code)
    desc = entry.description if entry else err.summary
    safe_reply = reply_email.replace("\r", "").replace("\n", "").strip()[:120]
    contact_str = safe_reply if safe_reply else "Anônimo"
    safe_context = sanitize_log_text(user_context).strip()
    logs_str = sanitize_log_text(err.extra_logs or get_recent_log()) or "(sem logs recentes)"

    lines = [
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        "▎ ERRO DETECTADO",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        f"Código: {subject_token}",
        f"Descrição: {desc}",
        "",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        "▎ CONTATO",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        f"E-mail para resposta: {contact_str}",
        "",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        "▎ RESUMO & PLATAFORMA",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        f"Resumo: {sanitize_log_text(err.summary)}",
        f"Fonte: {sanitize_log_text(err.source) or '-'}",
        f"Moedas: {sanitize_log_text(err.currencies) or '-'}",
        f"Plataforma: {_silent_platform_label()}",
        "",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        "▎ CONTEXTO DO USUÁRIO",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        safe_context if safe_context else "(não informado)",
        "",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        "▎ LOGS RECENTES",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        logs_str,
    ]
    details = sanitize_log_text(err.details).strip()
    if details:
        lines.extend(["", f"Detalhes técnicos:\n{details}"])
    return "\n".join(lines)


def format_feedback_report_body(message: str, reply_email: str = "") -> str:
    safe_reply = reply_email.replace("\r", "").replace("\n", "").strip()[:120]
    contact_str = safe_reply if safe_reply else "Anônimo"
    safe_msg = sanitize_log_text(message).strip()
    return "\n".join(
        [
            "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
            "▎ FEEDBACK DO USUÁRIO",
            "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
            safe_msg,
            "",
            "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
            "▎ CONTATO & PLATAFORMA",
            "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
            f"E-mail para resposta: {contact_str}",
            f"Plataforma: {_silent_platform_label()}",
        ]
    )


def send_formspree_report(
    report_type: str,
    subject: str,
    message_body: str,
    reply_email: str = "",
) -> tuple[bool, str]:
    """Send direct HTTPS JSON report to Formspree, omitting 'email' key when anonymous."""
    clean_subject = subject.replace("\r", " ").replace("\n", " ").strip()[:140]
    clean_email = reply_email.replace("\r", "").replace("\n", "").strip()[:120]
    payload: dict[str, str] = {
        "type": report_type,
        "subject": clean_subject,
        "_subject": clean_subject,
        "message": message_body,
    }
    if clean_email and _EMAIL_RE.match(clean_email):
        payload["email"] = clean_email

    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        FORMSPREE_ENDPOINT,
        data=data,
        method="POST",
        headers={
            "Content-Type": "application/json",
            "Accept": "application/json",
            "User-Agent": f"{APP_NAME}/{__version__}",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            status = getattr(resp, "status", 200)
            raw = resp.read(4096).decode("utf-8", errors="replace")
            if 200 <= status < 300:
                return True, ""
            return False, f"HTTP {status}: {raw}"
    except Exception as exc:
        return False, str(exc)


def _redact_for_public_issue(text: str) -> str:
    cleaned = sanitize_log_text(text)
    cleaned = _EMAIL_RE.sub("[redacted-email]", cleaned)
    cleaned = re.sub(r"(?i)(authorization\s*:\s*bearer\s+|bearer\s+|token\s*[=:]\s*|api_key\s*[=:]\s*)[^\s,;\"']+", r"\1[redacted-token]", cleaned)
    user = os.environ.get("USER") or ""
    if user and len(user) > 1:
        cleaned = cleaned.replace(f"/home/{user}/", "/home/[user]/")
    return cleaned


def build_github_issue_url(
    title: str,
    body: str,
    labels: str = "report bug",
) -> str:
    """Build sanitized external GitHub Issue URL with zero private emails or local paths."""
    safe_title = _redact_for_public_issue(title).replace("\r", " ").replace("\n", " ").strip()[:120]
    safe_body = _redact_for_public_issue(body)[:2400]
    params = urllib.parse.urlencode(
        {"title": safe_title, "body": safe_body, "labels": labels},
        quote_via=urllib.parse.quote,
    )
    return f"{GITHUB_ISSUES_NEW_URL}?{params}"
