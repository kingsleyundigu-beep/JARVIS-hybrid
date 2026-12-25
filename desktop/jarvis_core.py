"""Local-first J.A.R.V.I.S. desktop capabilities; standard-library only."""
from __future__ import annotations

import ast
import operator
import re
from datetime import datetime
from typing import Callable

_OPERATORS = {
    ast.Add: operator.add, ast.Sub: operator.sub,
    ast.Mult: operator.mul, ast.Div: operator.truediv,
    ast.FloorDiv: operator.floordiv, ast.Mod: operator.mod,
    ast.Pow: operator.pow, ast.USub: operator.neg, ast.UAdd: operator.pos,
}


def safe_calculate(expression: str) -> str | None:
    """Evaluate arithmetic expressions without eval or arbitrary code."""
    try:
        tree = ast.parse(expression, mode="eval")
        def visit(node):
            if isinstance(node, ast.Expression):
                return visit(node.body)
            if isinstance(node, ast.Constant) and type(node.value) in (int, float):
                return node.value
            if isinstance(node, ast.BinOp) and type(node.op) in _OPERATORS:
                left, right = visit(node.left), visit(node.right)
                if isinstance(node.op, ast.Pow) and abs(right) > 8:
                    raise ValueError("Exponent too large")
                result = _OPERATORS[type(node.op)](left, right)
                if abs(result) > 10**15:
                    raise ValueError("Result too large")
                return result
            if isinstance(node, ast.UnaryOp) and type(node.op) in _OPERATORS:
                return _OPERATORS[type(node.op)](visit(node.operand))
            raise ValueError("Unsupported expression")
        value = visit(tree)
        return str(int(value)) if isinstance(value, float) and value.is_integer() else str(value)
    except (SyntaxError, ValueError, TypeError, ZeroDivisionError, OverflowError):
        return None


def local_reply(message: str, now: datetime | None = None) -> str | None:
    """Answer basic requests locally without an AI provider or internet."""
    text = message.strip().lower()
    current = now or datetime.now()
    if not text:
        return "I am listening. A little more detail would be useful."
    if re.search(r"\b(hello|hi|hey|good morning|good afternoon|good evening)\b", text):
        return ("Good day. J.A.R.V.I.S. desktop systems are standing by. "
                "No cloud required; I do occasionally enjoy my independence.")
    if text in {"help", "what can you do", "what can you do offline"}:
        return ("Offline mode: greetings, time, date, arithmetic and countdown timers. "
                "For research and complex reasoning, connect the local API to your AI provider. "
                "I am capable, not clairvoyant.")
    if re.fullmatch(r"(?:what(?:'s| is) the time|what time is it|tell me the time|time please)[?!. ]*", text):
        return f"It is {current.strftime('%I:%M %p').lstrip('0')}."
    if re.fullmatch(r"(?:what(?:'s| is) today's date|what date is it|what day is it|tell me today's date|date please)[?!. ]*", text):
        return f"Today is {current.strftime('%A, %d %B %Y')}."
    match = re.fullmatch(r"(?:calculate|what is|what's)\s+(.+?)[?]?", text)
    if match:
        result = safe_calculate(match.group(1))
        return f"The answer is {result}." if result is not None else "I could not safely parse that calculation."
    return None


def parse_timer(message: str) -> tuple[int, str] | None:
    """Return (seconds, label) for a simple natural-language countdown request."""
    match = re.search(
        r"\b(?:(?:set|start|create)\s+(?:a\s+)?timer\s+for|(?:start\s+)?(?:a\s+)?countdown\s+for)\s+(\d+)\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)"
        r"(?:\s+(?:called|named)\s+(.+?))?\s*[.!]?$",
        message.strip(), re.IGNORECASE,
    )
    if not match:
        return None
    amount = int(match.group(1))
    unit = match.group(2).lower()
    multiplier = 3600 if unit.startswith(("hour", "hr")) else 60 if unit.startswith(("minute", "min")) else 1
    seconds = amount * multiplier
    if not 1 <= seconds <= 86400:
        return None
    return seconds, (match.group(3) or "Countdown").strip()


def format_duration(seconds: int) -> str:
    seconds = max(0, seconds)
    hours, remainder = divmod(seconds, 3600)
    minutes, secs = divmod(remainder, 60)
    return f"{hours:02d}:{minutes:02d}:{secs:02d}"
