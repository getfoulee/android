# French wording

Board decision of 2026-12-28 (issue #56). It applies to every string in
`app/src/main/res/values-fr/strings.xml` and to all later screens. English does not change.

1. Informal address ("tu"), short sentences, as on iOS (`docs/adr/0036-un-mot-par-idee.md` in
   getfoulee/foulee). Never "vous", "votre" or "vos", and never a formal imperative
   (a verb in "-ez" such as "Réessayez"; "chez", "assez", "nez" and "rendez-vous" are fine).
2. "minutes d’activité", never "minutes bougées". "jours d’affilée". The word "série" (or "séries") is banned everywhere; "sérieux" is fine.
3. Health Connect is called "Santé Connect" in French.
4. A no-break space (`&#160;`, U+00A0) goes before `:` `;` `?` `!`, never a normal space and never nothing.

`FrenchStringsTest` enforces rules 1 to 4 on every `<string>`, `<plurals>` item and `<string-array>` item,
using the checks in `FrenchRules`: pronouns and "-ez" imperatives (rule 1), the banned words "minutes bougées",
"série" (rule 2) and "Health Connect" (rule 3), and the no-break space (rule 4).
