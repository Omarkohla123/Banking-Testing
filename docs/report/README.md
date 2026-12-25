# Team Report — LaTeX Skeleton

Each member edits **only their own file** under `sections/` so merges stay conflict-free.

| File | Owner | Status |
| --- | --- | --- |
| `sections/00_introduction.tex` | Team / M4 | Skeleton ready |
| `sections/01_member1_blackbox_login.tex` | Member 1 | Skeleton ready |
| `sections/02_member2_mutants_whitebox.tex` | Member 2 | Skeleton ready |
| `sections/03_member3_mutation_dashboard.tex` | Member 3 | Skeleton ready |
| `sections/04_member4_state_integration.tex` | **Member 4** | **Complete (with 5 diagrams & tables)** |
| `sections/05_member5_tdd_admin.tex` | Member 5 | Skeleton ready |
| `sections/06_combined_defects.tex` | Team | M4 defects pre-filled |
| `sections/07_conclusion.tex` | Team | Skeleton ready |

## Compiling

### Option 1 — Local (`pdflatex`)
Run from `docs/report/` (twice so TOC/LoF/LoT resolve):

```powershell
cd docs\report
pdflatex main.tex
pdflatex main.tex
```

Images resolve automatically via `\graphicspath{{../member4/diagrams/}{../member2/diagrams/}{figures/}}`.

### Option 2 — Overleaf
Upload `docs/report/` **and** copy the PNG files from `docs/member4/diagrams/*.png` into `docs/report/figures/` (Overleaf compiles inside the uploaded root folder). Then select `main.tex` as the main document and compile with `pdfLaTeX`.

> **Tip for Member 2:** `pdflatex` cannot embed `.svg` directly without Inkscape (`--shell-escape`). Export `docs/member2/diagrams/*.svg` to `.png` inside `docs/report/figures/` before including them.
