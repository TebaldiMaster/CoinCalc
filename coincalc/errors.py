"""Error codes and mailto: feedback/error report helpers."""

from dataclasses import dataclass
import platform
import urllib.parse

import gi

gi.require_version("Gtk", "4.0")
from gi.repository import Gio

from . import APP_NAME, __version__
from .logger import get_recent_log

FEEDBACK_EMAIL = "36236888+TebaldiMaster@users.noreply.github.com"

ERROR_CODES = {
    "CC-NET-001": "Falha ao buscar cotações online",
    "CC-HIST-002": "Falha ao carregar histórico do gráfico",
    "CC-SRC-003": "Par de moedas não suportado pela fonte",
    "CC-UI-004": "Erro inesperado na aplicação",
}


@dataclass
class AppErrorReport:
    code: str
    summary: str
    details: str
    source: str = ""
    currencies: str = ""


def build_mailto_uri(subject: str, body: str, recipient: str = FEEDBACK_EMAIL) -> str:
    params = urllib.parse.urlencode({"subject": subject, "body": body}, quote_via=urllib.parse.quote)
    return f"mailto:{recipient}?{params}"


def open_mailto(subject: str, body: str) -> bool:
    uri = build_mailto_uri(subject, body)
    try:
        return bool(Gio.AppInfo.launch_default_for_uri(uri, None))
    except Exception:
        return False


def format_error_email_body(err: AppErrorReport, reply_email: str = "") -> str:
    session_log = get_recent_log()
    safe_reply = reply_email.replace("\r", "").replace("\n", "").strip()[:120]
    reply_line = f"E-mail para resposta: {safe_reply}\n" if safe_reply else ""
    return (
        f"App: {APP_NAME} v{__version__}\n"
        f"OS: {platform.system()} {platform.release()}\n"
        f"{reply_line}"
        f"Código do erro: {err.code}\n"
        f"Fonte: {err.source or '-'}\n"
        f"Moedas: {err.currencies or '-'}\n"
        f"Resumo: {err.summary}\n\n"
        f"Detalhes técnicos:\n{err.details}\n\n"
        f"Log da sessão:\n{session_log or '(vazio)'}\n\n"
        f"Descrição adicional do usuário:\n"
    )


def format_feedback_email_body(message: str) -> str:
    return (
        f"{message.strip()}\n\n"
        f"---\n"
        f"App: {APP_NAME} v{__version__}\n"
        f"OS: {platform.system()} {platform.release()}\n"
    )
