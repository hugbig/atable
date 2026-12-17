# The `menu.json` format (version 1)

The file describes one period of menus. A complete example is in `menu-example.json`.

Field names and family values are in English and fixed. The text inside (`title`, ingredients,
steps, categories) is written in the user's language and shown as is.

## Structure

| Field | Required | Content |
|---|---|---|
| `schemaVersion` | yes | Always `1` |
| `title` | no | Name of the week, for example "Vacances de Noël" |
| `periodStart`, `periodEnd` | yes | Dates as `YYYY-MM-DD`, both included |
| `days` | yes | One object per day of the period |
| `recipes` | no | The detailed recipes |
| `shoppingList` | no | The shopping list, by category |

### A day

```json
{
  "date": "2026-12-19",
  "breakfast": { "title": "Tartines et fruits", "family": "breakfast" },
  "lunch": { "title": "Steak haché + frites", "family": "meat" },
  "dinner": { "title": "Fondue savoyarde", "family": "fondue", "recipeId": "fondue" }
}
```

- `breakfast`, `lunch`, `dinner`: one meal each. **If nothing is planned, leave the field out.**
- `title`: the dish name as it should be displayed, short, without emoji.
- `family`: a value from the list below. It picks the illustration.
- `recipeId`: the `id` of a recipe in `recipes`, only if this meal has a detailed recipe.

### A recipe

```json
{
  "id": "fondue",
  "title": "Fondue savoyarde",
  "servings": 3,
  "prepMinutes": 20,
  "ingredients": [ { "title": "Base", "items": ["20 cl de vin blanc sec"] } ],
  "steps": [ { "title": "Étape 1 — Préparer (10 min)", "items": ["Frotter le caquelon avec l'ail"] } ],
  "notes": [ { "title": "Si la fondue est trop épaisse", "items": ["Ajouter un trait de vin blanc"] } ]
}
```

- `id`: short, lowercase, no spaces, unique in the file.
- `servings` and `prepMinutes`: whole numbers, left out when unknown. `prepMinutes` is the total
  time in minutes (90 for 1 h 30).
- `ingredients`, `steps`, `notes`: lists of groups. Each group has an optional `title` and an
  `items` list of texts.

### The shopping list

```json
{ "category": "Crèmerie", "items": ["200 g de comté", "12 œufs"] }
```

## Dish families

| Value | For |
|---|---|
| `breakfast` | Any breakfast |
| `pasta` | Pasta, lasagne, gnocchi |
| `rice` | Risotto, fried rice, poke |
| `soup` | Soup, velouté, broth |
| `salad` | Mixed salad, raw vegetables |
| `eggs` | Omelette, fried or scrambled eggs |
| `gratin` | Gratin, tartiflette, shepherd's pie |
| `fondue` | Cheese fondue or any other fondue |
| `raclette` | Raclette |
| `poultry` | Chicken, turkey, duck |
| `meat` | Beef, pork, lamb, minced steak |
| `barbecue` | Barbecue, grilled meat, skewers, sausages |
| `fish` | Fish |
| `seafood` | Mussels, prawns, shellfish |
| `burger` | Burger |
| `pizza` | Pizza, flammekueche |
| `savory_tart` | Quiche, savoury tart, pie |
| `crepes` | Buckwheat galettes, crêpes, pancakes |
| `sandwich` | Croque-monsieur, sandwich, hot dog |
| `tacos_wraps` | Tacos, fajitas, wraps, kebab |
| `vegetables` | Vegetable dish, stir-fried or roasted vegetables |
| `legumes` | Lentils, chickpeas, beans, chili |
| `potatoes` | Fries on their own, mash, baked potatoes |
| `stew` | Pot-au-feu, bourguignon, curry, tagine |
| `asian` | Wok, noodles, sushi, spring rolls |
| `world` | Couscous, paella, other dishes from elsewhere |
| `cold_cuts_cheese` | Charcuterie board, cheese platter |
| `leftovers` | Leftovers from an earlier meal |
| `eating_out` | Restaurant, takeaway, meal at someone else's |
| `dessert` | A meal centred on a dessert or a snack |
| `other` | Anything that fits no family |

For a meal with several parts, take the family of the main one: "Steak haché + frites" is `meat`.

## What the app refuses

Unreadable JSON, a missing or reversed period, a date that does not exist, a day that appears
twice, a day outside the period, an empty `days` list, a file over 1 MB.

## What the app accepts with a warning

A day of the period missing from `days`, a meal without a `title`, a `recipeId` that matches no
recipe. An unknown `family` simply gets the illustration of the meal slot.
