"""Deterministic local commands with J.A.R.V.I.S. personality; no AI or internet required."""
from __future__ import annotations

import ast
import operator
import re
from datetime import datetime


_OPERATORS = {
    ast.Add: operator.add, ast.Sub: operator.sub, ast.Mult: operator.mul,
    ast.Div: operator.truediv, ast.FloorDiv: operator.floordiv,
    ast.Mod: operator.mod, ast.Pow: operator.pow,
    ast.USub: operator.neg, ast.UAdd: operator.pos,
}


def _calculate(expression: str) -> float | int:
    if len(expression) > 80:
        raise ValueError("Expression is too long.")

    def visit(node: ast.AST) -> float | int:
        if isinstance(node, ast.Expression):
            return visit(node.body)
        if isinstance(node, ast.Constant) and type(node.value) in (int, float):
            return node.value
        if isinstance(node, ast.BinOp) and type(node.op) in _OPERATORS:
            left, right = visit(node.left), visit(node.right)
            if isinstance(node.op, ast.Pow) and abs(right) > 8:
                raise ValueError("That exponent is too large.")
            result = _OPERATORS[type(node.op)](left, right)
            if abs(result) > 10**15:
                raise ValueError("That result is too large.")
            return result
        if isinstance(node, ast.UnaryOp) and type(node.op) in _OPERATORS:
            return _OPERATORS[type(node.op)](visit(node.operand))
        raise ValueError("Only basic arithmetic is supported.")

    return visit(ast.parse(expression, mode="eval"))


def handle_local_command(message: str, now: datetime | None = None) -> str | None:
    """Return a witty local response, or None when cloud AI may help."""
    text = message.strip().lower()
    current = now or datetime.now().astimezone()

    if re.fullmatch(r"(hi|hello|hey)[, ]*(jarvis)?[!. ]*", text):
        return (
            "Hello. J.A.R.V.I.S. local systems are online. "
            "No cloud required; apparently I do have a life outside the internet. "
            "What can I do for you?"
        )
    if text in {"help", "what can you do", "what can you do offline"}:
        return (
            "At your service. Even without the internet, I can tell the time and date, "
            "handle basic arithmetic and manage simple local commands. "
            "For complex research I shall need the cloud. I am capable, not clairvoyant."
        )
    if text in {"time", "what time is it", "tell me the time"}:
        return (
            f"It is {current.strftime('%I:%M %p').lstrip('0')}. "
            "Timekeeping: one of the few tasks that does not require a committee of servers."
        )
    if text in {"date", "what is the date", "what's the date", "today's date"}:
        return (
            f"Today is {current.strftime('%A, %d %B %Y')}. "
            "Another day to make excellent decisions. Or at least interesting ones."
        )
    match = re.fullmatch(r"(?:calculate|what is|what's)\s+(.+?)[?]?", text)
    if match:
        expression = match.group(1).replace("×", "*").replace("÷", "/")
        try:
            result = _calculate(expression)
        except (ValueError, SyntaxError, ZeroDivisionError, OverflowError):
            return (
                "I can calculate basic arithmetic offline. "
                "That expression, however, appears to have ambitions beyond its qualifications."
            )
        return f"The answer is {result}. Happily, numbers remain cooperative."

    return None
