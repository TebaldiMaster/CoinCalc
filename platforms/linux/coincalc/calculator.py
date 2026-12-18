"""Calculation entry points and amount formatting for GTK."""

from .native_core import run


def evaluate_expression(expr: str) -> float | None:
    result = run(9, expr)
    return float(result) if result is not None else None


def is_math_expression(expr: str) -> bool:
    """Return True if the text contains arithmetic operators beyond a plain number."""
    s = expr.strip()
    if not s:
        return False
    # Ignore leading minus
    body = s[1:] if s.startswith(("-", "+")) else s
    return any(op in body for op in ("+", "-", "*", "/", "×", "÷", "(", ")", "%"))


def format_amount(value: float, decimals: int = 2, use_comma: bool = False) -> str:
    """Format a float with exact decimal places, trimming trailing zeros only if > 2? No, fixed or clean."""
    fmt = f"{value:,.{decimals}f}"
    if use_comma:
        fmt = fmt.replace(",", "_").replace(".", ",").replace("_", ".")
    return fmt
