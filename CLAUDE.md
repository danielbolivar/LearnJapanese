# LearnJapanese

App open source (MIT) para entender japonés hablado: audio primero, vocabulario por frecuencia, frases i+1, repaso espaciado invisible y modo podcast. Ver `README.md`.

## Cómo trabajamos

- El dueño del proyecto escribe en español. Responde en español; código, nombres e identificadores en inglés.
- La UI debe ser estúpidamente simple y predecible (Material 3 Expressive). Ante la duda, quita, no agregues.
- Usa el vocabulario de `GLOSSARY.md` y respeta las decisiones de `docs/adr/`.
- Antes de un cambio grande, alinea con `/grill-with-docs`.

## Agent skills

### Issue tracker

Los issues viven en GitHub Issues de `danielbolivar/LearnJapanese`. See `docs/agents/issue-tracker.md`.

### Triage labels

Etiquetas por defecto: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: un `GLOSSARY.md` y `docs/adr/` en la raíz. See `docs/agents/domain.md`.
