#!/usr/bin/env python3
"""Turns the illustration sources into Android vector drawables.

    python3 scripts/svg_to_vector.py

Reads every design/illustrations/<name>.svg and writes
app/src/main/res/drawable/ill_<name>.xml. The sources use a small subset of SVG on purpose:
<path>, <ellipse> and <rect> (with rx and an optional rotate transform), with fill, stroke,
stroke-width, stroke-linecap and stroke-opacity. Anything else stops the script.
"""
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCES = ROOT / "design" / "illustrations"
TARGET = ROOT / "app" / "src" / "main" / "res" / "drawable"
SVG = "{http://www.w3.org/2000/svg}"
ALLOWED = {"d", "cx", "cy", "rx", "ry", "x", "y", "width", "height", "fill", "stroke", "stroke-width",
           "stroke-linecap", "stroke-opacity", "transform"}


def num(value: float) -> str:
    return f"{value:.2f}".rstrip("0").rstrip(".")


def colour(value: str) -> str:
    if not re.fullmatch(r"#[0-9A-Fa-f]{6}", value):
        raise ValueError(f"unsupported colour {value!r}")
    return "#FF" + value[1:].upper()


def ellipse(e) -> str:
    cx, cy, rx, ry = (float(e.get(k)) for k in ("cx", "cy", "rx", "ry"))
    return (f"M{num(cx - rx)},{num(cy)}a{num(rx)},{num(ry)} 0 1,0 {num(2 * rx)},0"
            f"a{num(rx)},{num(ry)} 0 1,0 {num(-2 * rx)},0z")


def rect(e) -> str:
    x, y, w, h = (float(e.get(k)) for k in ("x", "y", "width", "height"))
    r = min(float(e.get("rx", 0)), w / 2, h / 2)
    if r == 0:
        return f"M{num(x)},{num(y)}h{num(w)}v{num(h)}h{num(-w)}z"
    a = f"a{num(r)},{num(r)} 0 0,1"
    return (f"M{num(x + r)},{num(y)}h{num(w - 2 * r)}{a} {num(r)},{num(r)}v{num(h - 2 * r)}{a} {num(-r)},{num(r)}"
            f"h{num(-(w - 2 * r))}{a} {num(-r)},{num(-r)}v{num(-(h - 2 * r))}{a} {num(r)},{num(-r)}z")


def convert(source: pathlib.Path) -> str:
    root = ET.parse(source).getroot()
    if root.get("viewBox") != "0 0 240 240":
        raise ValueError("the viewBox must be 0 0 240 240")
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        f"<!-- Generated from design/illustrations/{source.name} by scripts/svg_to_vector.py. Do not edit. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="120dp"',
        '    android:height="120dp"',
        '    android:viewportWidth="240"',
        '    android:viewportHeight="240">',
    ]
    for element in root:
        tag = element.tag.replace(SVG, "")
        unknown = set(element.attrib) - ALLOWED
        if unknown:
            raise ValueError(f"unsupported attributes {sorted(unknown)} on <{tag}>")
        if tag == "path":
            data = element.get("d")
        elif tag == "ellipse":
            data = ellipse(element)
        elif tag == "rect":
            data = rect(element)
        else:
            raise ValueError(f"unsupported element <{tag}>")
        attributes = [f'android:pathData="{data}"']
        fill = element.get("fill")
        if fill and fill != "none":
            attributes.append(f'android:fillColor="{colour(fill)}"')
        if element.get("stroke"):
            attributes.append(f'android:strokeColor="{colour(element.get("stroke"))}"')
            attributes.append(f'android:strokeWidth="{element.get("stroke-width", "1")}"')
            if element.get("stroke-linecap"):
                attributes.append(f'android:strokeLineCap="{element.get("stroke-linecap")}"')
            if element.get("stroke-opacity"):
                attributes.append(f'android:strokeAlpha="{float(element.get("stroke-opacity"))}"')
        path = "<path " + " ".join(attributes) + " />"
        transform = element.get("transform")
        if transform:
            match = re.fullmatch(r"rotate\((-?[\d.]+) (-?[\d.]+) (-?[\d.]+)\)", transform)
            if not match:
                raise ValueError(f"unsupported transform {transform!r}")
            angle, pivot_x, pivot_y = match.groups()
            lines.append(f'    <group android:rotation="{angle}" android:pivotX="{pivot_x}" android:pivotY="{pivot_y}">')
            lines.append("        " + path)
            lines.append("    </group>")
        else:
            lines.append("    " + path)
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def main() -> int:
    sources = sorted(SOURCES.glob("*.svg"))
    if not sources:
        print(f"error: no illustration in {SOURCES}", file=sys.stderr)
        return 1
    for source in sources:
        try:
            (TARGET / f"ill_{source.stem}.xml").write_text(convert(source), encoding="utf-8")
        except ValueError as error:
            print(f"error: {source.name}: {error}", file=sys.stderr)
            return 1
    print(f"{len(sources)} illustrations written to {TARGET.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
