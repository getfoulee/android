# French wording

Board decision of 2026-12-28 (issue #56). It applies to every string in
`app/src/main/res/values-fr/strings.xml` and to all later screens. English does not change.

1. Informal address ("tu"), short sentences, as on iOS (`docs/adr/0036-un-mot-par-idee.md` in
   getfoulee/foulee). Never "vous", "votre" or "vos".
2. "minutes d'activité", never "minutes bougées". "jours d'affilée", never "série de jours".
3. Health Connect is called "Santé Connect" in French.
4. A no-break space (`&#160;`, U+00A0) goes before `:` `;` `?` `!`, never a normal space.

`FrenchStringsTest` enforces rules 1 to 4 on the whole file.
