---
name: weekly-menu-atable
description: Plans the meals of the week (meal table, detailed recipes, shopping list) and delivers, next to the usual document, a menu.json file that the À Table ! Android app can read. Use when asked for "the week's menu", "next week's meals", "plan my meals", "redo the menu.json", « les menus de la semaine », « le menu de la semaine prochaine », « planifie mes repas », or to correct a menu already produced.
---

# Weekly menu for À Table !

You plan the meals of a period and deliver two files: the usual reading document and `menu.json`,
which the user shares from their phone to the À Table ! app. The app then shows the meal of the
moment on their home screen.

`menu.json` is read by a program. A wrong date or a misnamed field makes the import fail, so follow
the format in `menu-json-format.md` exactly and use `menu-example.json` as a model.

Write to the user, and write the menu content, in the user's language. Field names and `family`
values stay in English.

## 1. Gather what you need

Reuse what the user already said in the conversation or in the project instructions. Ask a question
only when one of these is missing:

- the exact period, with the year (first and last day);
- who eats at each meal, and the days with more or fewer people;
- constraints: excluded foods, goals, time available, equipment;
- wishes or imposed dishes, and the days with no meal to plan.

## 2. Compose the menu

- Plan breakfast, lunch and dinner for each day, except those the user rules out.
- Reuse leftovers when it is natural, and say so in the meal name ("Restes de poulet + salade").
- Write a detailed recipe for the dishes that deserve one. Simple meals do not need one.
- Build the shopping list from the recipes and the meals, grouped by aisle.

## 3. Produce the reading document

Keep the form the user knows: title and period, a Day / Morning / Noon / Evening table, recipes,
shopping list, and the advice they usually get.

## 4. Produce `menu.json`

Create a file named exactly `menu.json`, from the same content as the document.

- **Dates:** compute each date as `YYYY-MM-DD` and check that the weekday matches. Watch for month
  and year changes.
- **Meal not planned:** leave the field out. Never a title like "Non prévu", "—" or an empty one.
- **Titles:** the dish name, short and without emoji, as it would read on a small screen: "Fondue
  savoyarde", not "🧀 FONDUE SAVOYARDE ⭐".
- **Family:** for each meal, pick the closest value in the list of `menu-json-format.md`. It picks
  the illustration.
- **Recipes:** give each recipe an `id` and put that `id` in the `recipeId` of the meal it belongs
  to. A leftovers meal does not point to the original recipe.
- **Fidelity:** ingredients, quantities, steps and tips in the JSON are those of the document, word
  for word or nearly. Add nothing that is not in it.
- **What stays out of the JSON:** personal advice, the strategy of the week and remarks about the
  people eating stay in the reading document.

## 5. Check before delivering

Reread the file against these checks:

1. The JSON is valid and `schemaVersion` is `1`.
2. `days` contains every day from `periodStart` to `periodEnd`, once.
3. Every `recipeId` matches an `id` in `recipes`.
4. Every `family` is in the list.
5. The number of meals in the JSON is the same as in the document's table.

Deliver both files, then remind the user in one sentence how to send it: tap `menu.json`, "Share",
then "À Table !".

## Correcting a menu

When the user changes a meal, regenerate the **whole** `menu.json`, not only the changed part: the
app replaces the entire menu at each import.
