"""Safe mathematical expression evaluator for currency input."""

import ast
import operator
import re

_BIN_OPS = {
    ast.Add: operator.add,
    ast.Sub: operator.sub,
    ast.Mult: operator.mul,
    ast.Div: operator.truediv,
    ast.Mod: operator.mod,
    ast.Pow: operator.pow,
}

_UNARY_OPS = {
    ast.UAdd: operator.pos,
    ast.USub: operator.neg,
}


def _normalize_number_str(expr: str) -> str:
    """Normalize decimal commas and thousands separators for math evaluation."""
    s = expr.strip()
    if not s:
        return ""
    s = s.replace("×", "*").replace("÷", "/").replace("−", "-")
    # Replace standalone numbers like 1.234,56 or 12,50
    def _fix_token(match: re.Match) -> str:
        tok = match.group(0)
        if "," in tok and "." in tok:
            # Decide which is decimal by last occurrence
            if tok.rfind(",") > tok.rfind("."):
                return tok.replace(".", "").replace(",", ".")
            return tok.replace(",", "")
        if "," in tok:
            # Single comma: treat as decimal separator unless 3 digits after multiple commas
            parts = tok.split(",")
            if len(parts) == 2:
                return tok.replace(",", ".")
            return tok.replace(",", "")
        return tok

    return re.sub(r"\d[\d.,]*", _fix_token, s)


MAX_EXPR_LENGTH = 256
MAX_AST_NODES = 64
MAX_AST_DEPTH = 16


def _count_ast_stats(node: ast.AST, depth: int = 0) -> tuple[int, int]:
    """Return (node_count, max_depth) for a parsed AST."""
    total = 1
    max_d = depth
    for child in ast.iter_child_nodes(node):
        c_cnt, c_depth = _count_ast_stats(child, depth + 1)
        total += c_cnt
        if c_depth > max_d:
            max_d = c_depth
    return total, max_d


def _eval_node(node: ast.AST) -> float:
    if isinstance(node, ast.Expression):
        return _eval_node(node.body)
    if isinstance(node, ast.Constant) and isinstance(node.value, (int, float)):
        return float(node.value)
    if isinstance(node, ast.UnaryOp) and type(node.op) in _UNARY_OPS:
        return _UNARY_OPS[type(node.op)](_eval_node(node.operand))
    if isinstance(node, ast.BinOp) and type(node.op) in _BIN_OPS:
        left = _eval_node(node.left)
        right = _eval_node(node.right)
        if isinstance(node.op, ast.Div) and right == 0:
            raise ZeroDivisionError("Division by zero")
        if isinstance(node.op, ast.Pow) and (abs(right) > 100 or abs(left) > 1e6):
            raise ValueError("Exponent or base too large")
        return float(_BIN_OPS[type(node.op)](left, right))
    raise ValueError(f"Unsupported expression node: {type(node).__name__}")


def evaluate_expression(expr: str) -> float | None:
    """Safely evaluate a numeric or arithmetic expression. Returns None if invalid/empty."""
    if len(expr) > MAX_EXPR_LENGTH:
        return None
    normalized = _normalize_number_str(expr)
    if not normalized:
        return None
    # Allow trailing operators gracefully while user is typing (e.g. "100 + ")
    cleaned = normalized.strip()
    # Support simple percentage like "200 + 10%" -> "200 + (200 * 0.10)" or "10%" -> "0.10"
    cleaned = re.sub(r"(\d+(?:\.\d+)?)\s*%", lambda m: f"({m.group(1)}/100)", cleaned)
    try:
        tree = ast.parse(cleaned, mode="eval")
        count, depth = _count_ast_stats(tree)
        if count > MAX_AST_NODES or depth > MAX_AST_DEPTH:
            return None
        val = _eval_node(tree)
        if val != val or val in (float("inf"), float("-inf")):
            return None
        return val
    except Exception:
        return None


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
