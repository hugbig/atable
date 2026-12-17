# Instructions to paste into a Claude project

Use this short version if you do not install the skill. Paste the block below into the instructions
of your Claude menu project, then attach `weekly-menu-atable/menu-json-format.md` and
`weekly-menu-atable/menu-example.json` to the project.

The block is given in English and in French: use the language you talk to Claude in.

## English

```text
Each time you plan or change my weekly menu, deliver two files: the usual document, and a
file named exactly menu.json for my Android app À Table !, which shows the meal of the
moment on my home screen.

menu.json follows the format described in menu-json-format.md, modelled on
menu-example.json. A program reads it, so follow the format to the letter.

Rules:
- Dates are YYYY-MM-DD, with the right year. Check that each weekday matches its date.
- days contains every day of the period, from the first to the last.
- If a meal is not planned, leave the field out. No title like "Not planned" or "—".
- Titles are short and have no emoji: "Fondue savoyarde".
- Each meal gets a family picked from the list in the format.
- Each detailed recipe has an id, repeated in the recipeId of the meal it belongs to.
  A leftovers meal does not point to the original recipe.
- Ingredients, quantities and steps are those of the document, with nothing added.
- My personal advice and the strategy of the week stay in the document, not in menu.json.
- When I change a meal, regenerate the whole menu.json.

Before delivering, check that the JSON is valid, that every recipeId exists in recipes and
that the number of meals is the same as in the document's table.
```

## Français

```text
Chaque fois que tu prépares ou modifies mes menus de la semaine, livre deux fichiers :
le document habituel, et un fichier nommé exactement menu.json pour mon application
Android À Table !, qui affiche le repas du moment sur mon écran d'accueil.

Le fichier menu.json suit le format décrit dans menu-json-format.md, sur le modèle de
menu-example.json. Il est lu par un programme, donc le format doit être respecté à la lettre.

Règles :
- Les dates sont au format AAAA-MM-JJ, avec la bonne année. Vérifie que chaque jour de
  la semaine correspond à sa date.
- days contient tous les jours de la période, du premier au dernier.
- Si un repas n'est pas prévu, n'écris pas le champ. Pas de titre « Non prévu » ou « — ».
- Les titres sont courts et sans emoji : « Fondue savoyarde ».
- Chaque repas reçoit une family choisie dans la liste du format.
- Chaque recette détaillée a un id, repris dans le recipeId du repas concerné.
  Un repas de restes ne pointe pas vers la recette d'origine.
- Les ingrédients, quantités et étapes sont ceux du document, sans rien ajouter.
- Mes conseils personnels et la stratégie de la semaine restent dans le document,
  pas dans menu.json.
- Quand je change un repas, régénère le menu.json complet.

Avant de livrer, vérifie que le JSON est valide, que chaque recipeId existe dans recipes
et que le nombre de repas est le même que dans le tableau du document.
```

## Asking for the file for a menu that already exists

Attach the week's document to the conversation and send:

```text
Here is my menu for the week. Produce the matching menu.json for À Table !, without
changing the meals or the recipes.
```

```text
Voici mes menus de la semaine. Produis le fichier menu.json correspondant pour À Table !,
sans rien changer aux repas ni aux recettes.
```

## Sending the menu to the phone

1. In the Claude Android app, tap the `menu.json` file.
2. Tap "Share", then choose "À Table !".
3. Check the summary and tap "Use this menu".

If the share sheet does not offer À Table !, copy the file's content and use "Paste menu" in the
Menus tab of the app.
