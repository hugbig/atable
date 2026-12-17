#!/usr/bin/env python3
"""Check that the example menu.json follows the documented format."""

import datetime
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SKILL = ROOT / "claude-menus" / "weekly-menu-atable"
SLOTS = ("breakfast", "lunch", "dinner")


def main() -> int:
    menu = json.loads((SKILL / "menu-example.json").read_text(encoding="utf-8"))
    doc = (SKILL / "menu-json-format.md").read_text(encoding="utf-8")
    families = set(re.findall(r"^\| `([a-z_]+)` \| [A-Z]", doc, re.M))
    errors = []

    if menu.get("schemaVersion") != 1:
        errors.append("schemaVersion must be 1")
    start = datetime.date.fromisoformat(menu["periodStart"])
    end = datetime.date.fromisoformat(menu["periodEnd"])
    if end < start:
        errors.append("periodEnd is before periodStart")

    expected = {start + datetime.timedelta(days=i) for i in range((end - start).days + 1)}
    dates = [datetime.date.fromisoformat(day["date"]) for day in menu["days"]]
    if len(dates) != len(set(dates)):
        errors.append("a day appears twice")
    if set(dates) != expected:
        errors.append("days do not cover the period exactly")

    recipe_ids = [recipe["id"] for recipe in menu.get("recipes", [])]
    if len(recipe_ids) != len(set(recipe_ids)):
        errors.append("a recipe id appears twice")

    for day in menu["days"]:
        for slot in SLOTS:
            meal = day.get(slot)
            if meal is None:
                continue
            where = f"{day['date']} {slot}"
            if not meal.get("title", "").strip():
                errors.append(f"{where}: empty title")
            if "family" in meal and meal["family"] not in families:
                errors.append(f"{where}: unknown family {meal['family']!r}")
            if "recipeId" in meal and meal["recipeId"] not in recipe_ids:
                errors.append(f"{where}: unknown recipeId {meal['recipeId']!r}")

    if len(families) != 25:
        errors.append(f"expected 25 documented families, found {len(families)}")

    for error in errors:
        print(f"error: {error}", file=sys.stderr)
    if not errors:
        print(f"menu-example.json is valid ({len(dates)} days, {len(families)} families documented)")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
