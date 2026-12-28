import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from icons import ICONS, GROUPS, pol

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "designsystem/src/main/java/com/zerox00/browser/designsystem/icons"
PKG = "package com.zerox00.browser.designsystem.icons\n\n"


def f(v):
    return f"{v:.3f}f"


def fa(v):
    return f"{v:.1f}f"


def camel(name):
    return "".join(p.capitalize() for p in name.split("_"))


def kt_op(op):
    k = op[0]
    if k in ("L", "P"):
        return f"poly(color, stroke, {'true' if k == 'P' else 'false'}, " + ", ".join(f(v) for v in op[1]) + ")"
    if k == "R":
        return "box(color, stroke, " + ", ".join(f(v) for v in op[1:]) + ")"
    if k == "C":
        return "ring(color, stroke, " + ", ".join(f(v) for v in op[1:]) + ")"
    if k == "D":
        return "dot(color, " + ", ".join(f(v) for v in op[1:]) + ")"
    if k == "A":
        return "arc(color, stroke, " + ", ".join(f(v) for v in op[1:5]) + ", " + fa(op[5]) + ", " + fa(op[6]) + ")"
    if k == "PATH":
        body = []
        for o in op[1]:
            if o[0] == "M":
                body.append(f"m({f(o[1])}, {f(o[2])})")
            elif o[0] == "N":
                body.append(f"l({f(o[1])}, {f(o[2])})")
            elif o[0] == "AR":
                body.append(f"a({f(o[1])}, {f(o[2])}, {f(o[3])}, {fa(o[4])}, {fa(o[5])})")
            else:
                body.append("z()")
        return f"shape(color, stroke, {'true' if op[2] else 'false'}) {{ " + "; ".join(body) + " }"
    raise ValueError(op)


def kt_func(name, ops):
    lines = [f"internal fun DrawScope.draw{camel(name)}(color: Color, stroke: Stroke) {{"]
    lines += ["    " + kt_op(o) for o in ops]
    lines.append("}")
    return "\n".join(lines)


PRIMS = PKG + """import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke

internal class IconPath(private val s: Float) {
    val path = Path()

    fun m(x: Float, y: Float) = path.moveTo(x * s, y * s)

    fun l(x: Float, y: Float) = path.lineTo(x * s, y * s)

    fun a(cx: Float, cy: Float, r: Float, start: Float, sweep: Float) =
        path.arcTo(Rect((cx - r) * s, (cy - r) * s, (cx + r) * s, (cy + r) * s), start, sweep, false)

    fun z() = path.close()
}

internal fun DrawScope.poly(color: Color, stroke: Stroke, close: Boolean, vararg v: Float) {
    val s = size.minDimension
    val path = Path()
    for (i in 0 until v.size / 2) {
        if (i == 0) path.moveTo(v[0] * s, v[1] * s) else path.lineTo(v[2 * i] * s, v[2 * i + 1] * s)
    }
    if (close) path.close()
    drawPath(path, color, style = stroke)
}

internal fun DrawScope.box(color: Color, stroke: Stroke, x: Float, y: Float, w: Float, h: Float, r: Float) {
    val s = size.minDimension
    drawRoundRect(color, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(r * s), stroke)
}

internal fun DrawScope.ring(color: Color, stroke: Stroke, cx: Float, cy: Float, r: Float) {
    val s = size.minDimension
    drawCircle(color, radius = r * s, center = Offset(cx * s, cy * s), style = stroke)
}

internal fun DrawScope.dot(color: Color, cx: Float, cy: Float, r: Float) {
    val s = size.minDimension
    drawCircle(color, radius = r * s, center = Offset(cx * s, cy * s), style = Fill)
}

internal fun DrawScope.arc(color: Color, stroke: Stroke, cx: Float, cy: Float, rx: Float, ry: Float, start: Float, sweep: Float) {
    val s = size.minDimension
    drawArc(color, start, sweep, false, Offset((cx - rx) * s, (cy - ry) * s), Size(rx * 2 * s, ry * 2 * s), style = stroke)
}

internal fun DrawScope.shape(color: Color, stroke: Stroke, fill: Boolean, build: IconPath.() -> Unit) {
    val built = IconPath(size.minDimension).apply(build)
    drawPath(built.path, color, style = if (fill) Fill else stroke)
}
"""


def write_kotlin():
    names = list(ICONS)
    (OUT / "AppIcon.kt").write_text("package com.zerox00.browser.designsystem.icons\n\nenum class AppIcon {\n" + "".join(f"    {n},\n" for n in names) + "}\n")
    (OUT / "IconPrims.kt").write_text(PRIMS)
    chunks = [names[i:i + 15] for i in range(0, len(names), 15)]
    disp = [PKG + "import androidx.compose.ui.graphics.Color\nimport androidx.compose.ui.graphics.StrokeCap\nimport androidx.compose.ui.graphics.StrokeJoin\nimport androidx.compose.ui.graphics.drawscope.DrawScope\nimport androidx.compose.ui.graphics.drawscope.Stroke\n"]
    disp.append("internal fun DrawScope.drawAppIcon(icon: AppIcon, color: Color) {\n    val stroke = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)\n    drawIcon0(icon, color, stroke)\n}\n")
    for i, ch in enumerate(chunks):
        nxt = f"        else -> drawIcon{i + 1}(icon, color, stroke)\n" if i + 1 < len(chunks) else "        else -> Unit\n"
        body = "".join(f"        AppIcon.{n} -> draw{camel(n)}(color, stroke)\n" for n in ch)
        disp.append(f"private fun DrawScope.drawIcon{i}(icon: AppIcon, color: Color, stroke: Stroke) {{\n    when (icon) {{\n{body}{nxt}    }}\n}}\n")
    (OUT / "IconPainter.kt").write_text("\n".join(disp))
    shape_files = [names[:23], names[23:]]
    for idx, group in enumerate(shape_files, 1):
        head = PKG + "import androidx.compose.ui.graphics.Color\nimport androidx.compose.ui.graphics.drawscope.DrawScope\nimport androidx.compose.ui.graphics.drawscope.Stroke\n\n"
        (OUT / f"IconShapes{idx}.kt").write_text(head + "\n\n".join(kt_func(n, ICONS[n]) for n in group) + "\n")


def pts(v):
    return " ".join(f"{v[i] * 100:.2f},{v[i + 1] * 100:.2f}" for i in range(0, len(v), 2))


def svg_op(op, col):
    k = op[0]
    st = f'stroke="{col}" stroke-width="8.5" stroke-linecap="round" stroke-linejoin="round" fill="none"'
    if k == "L":
        return f'<polyline points="{pts(op[1])}" {st}/>'
    if k == "P":
        return f'<polygon points="{pts(op[1])}" {st}/>'
    if k == "R":
        x, y, w, h, r = (v * 100 for v in op[1:])
        return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" {st}/>'
    if k == "C":
        return f'<circle cx="{op[1] * 100}" cy="{op[2] * 100}" r="{op[3] * 100}" {st}/>'
    if k == "D":
        return f'<circle cx="{op[1] * 100}" cy="{op[2] * 100}" r="{op[3] * 100}" fill="{col}"/>'
    if k == "A":
        cx, cy, rx, ry, a0, sw = op[1:]
        if abs(sw) >= 360:
            return f'<ellipse cx="{cx * 100}" cy="{cy * 100}" rx="{rx * 100}" ry="{ry * 100}" {st}/>'
        a, b = math.radians(a0), math.radians(a0 + sw)
        sx, sy = cx + rx * math.cos(a), cy + ry * math.sin(a)
        ex, ey = cx + rx * math.cos(b), cy + ry * math.sin(b)
        return f'<path d="M{sx * 100:.2f} {sy * 100:.2f}A{rx * 100} {ry * 100} 0 {1 if abs(sw) > 180 else 0} {1 if sw > 0 else 0} {ex * 100:.2f} {ey * 100:.2f}" {st}/>'
    d = []
    for o in op[1]:
        if o[0] == "M":
            d.append(f"M{o[1] * 100:.2f} {o[2] * 100:.2f}")
        elif o[0] == "N":
            d.append(f"L{o[1] * 100:.2f} {o[2] * 100:.2f}")
        elif o[0] == "AR":
            cx, cy, r, a0, sw = o[1:]
            sx, sy = pol(cx, cy, r, a0)
            ex, ey = pol(cx, cy, r, a0 + sw)
            d.append(f"L{sx * 100:.2f} {sy * 100:.2f}A{r * 100:.2f} {r * 100:.2f} 0 {1 if abs(sw) > 180 else 0} {1 if sw > 0 else 0} {ex * 100:.2f} {ey * 100:.2f}")
        else:
            d.append("Z")
    if op[2]:
        return f'<path d="{"".join(d)}" fill="{col}"/>'
    return f'<path d="{"".join(d)}" {st}/>'


def glyph(name, x, y, size, col):
    inner = "".join(svg_op(o, col) for o in ICONS[name])
    return f'<svg x="{x}" y="{y}" width="{size}" height="{size}" viewBox="0 0 100 100" overflow="visible">{inner}</svg>'


def write_sheet(path):
    cols, cell, pad = 7, 150, 24
    body, y = [], 90
    for title, names in GROUPS:
        body.append(f'<text x="{pad}" y="{y}" fill="#C4402B" font-family="DejaVu Sans" font-size="15" font-weight="bold" letter-spacing="2">{title.upper()}</text>')
        y += 14
        for i, n in enumerate(names):
            cx, cy = pad + (i % cols) * cell, y + (i // cols) * 170
            body.append(f'<rect x="{cx}" y="{cy}" width="{cell - 14}" height="156" rx="16" fill="#1A171B" stroke="#2E2830"/>')
            body.append(glyph(n, cx + (cell - 14 - 72) / 2, cy + 18, 72, "#F1ECEA"))
            body.append(glyph(n, cx + 30, cy + 104, 18, "#F1ECEA"))
            body.append(glyph(n, cx + 62, cy + 102, 22, "#E0583F"))
            body.append(glyph(n, cx + 98, cy + 100, 26, "#8E858A"))
            body.append(f'<text x="{cx + (cell - 14) / 2}" y="{cy + 148}" text-anchor="middle" fill="#9A9195" font-family="DejaVu Sans" font-size="11">{n}</text>')
        y += ((len(names) + cols - 1) // cols) * 170 + 30
    width = pad * 2 + cols * cell - 14
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{y}" viewBox="0 0 {width} {y}"><rect width="100%" height="100%" fill="#0E0C0F"/><text x="{pad}" y="50" fill="#F1ECEA" font-family="DejaVu Sans" font-size="26" font-weight="bold">0x00 icons ({len(ICONS)})</text>' + "".join(body) + "</svg>"
    Path(path).write_text(svg)


if __name__ == "__main__":
    write_kotlin()
    if len(sys.argv) > 1:
        write_sheet(sys.argv[1])
