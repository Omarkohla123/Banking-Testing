# Team report

The compiled deliverable is main.pdf. From this directory, compile it with latexmk and pdfLaTeX:

    latexmk -pdf -interaction=nonstopmode -halt-on-error main.tex

The report uses figures from ../member4/diagrams, screenshots from ../ui and the reconstructed stub in ../tdd/Stub. Keep those folders with the report. Run `latexmk -c` to remove the temporary build files while keeping main.pdf.

For the separate Overleaf project, place main.tex at the project root and the supporting files below assets, then select pdfLaTeX as the compiler.
