"""Run the two versions of the same 62 + 5 cases without modifying the checkout."""
import csv
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET

here = Path(__file__).resolve().parent
maven = os.environ.get("MVN") or shutil.which("mvn.cmd") or shutil.which("mvn")
if not maven:
    raise SystemExit("Set MVN to the Maven executable")
out = Path(tempfile.mkdtemp(prefix="banking-whitebox-"))
print(out, flush=True)
for version, base in [("original", here/"baseline"), ("revised", here.parents[1])]:
    run = out/version
    shutil.copytree(base/"src", run/"src")
    shutil.copy(base/"pom.xml",run)
    for suite, selection, count in [
        ("coverage", "AccountTest,AccountWhiteBoxTest,TransactionProcessorTest", 62),
        ("spec", "AccountSpecDefectTest,TransactionProcessorSpecCheck", 5)
    ]:
        with (run/(suite+".log")).open("w") as log:
            rc = subprocess.call([maven,"-B","-ntp","clean","test","-Dtest="+selection],
                                 cwd=run, stdout=log, stderr=subprocess.STDOUT)
        results = []
        for xml in sorted((run/"target/surefire-reports").glob("TEST-*.xml")):
            report = ET.parse(xml).getroot()
            assert report.get("errors")==report.get("skipped")=="0"
            for c in report.findall("testcase"):
                results.append([c.get("classname"), c.get("name"),
                                "Fail" if c.find("failure") is not None else "Pass"])
        failures = sum(row[-1]=="Fail" for row in results)
        assert len(results)==count and (rc!=0)==bool(failures), run
        assert failures==(5 if (version,suite)==("original","spec") else 0), run
        with (run/(suite+".csv")).open("w",newline="",encoding="utf8") as f:
            writer = csv.writer(f)
            writer.writerow(["suite","method","result"])
            writer.writerows(results)
        print(version, suite, count, "failures", failures, flush=True)
        if suite=="coverage":
            shutil.copy(run/"target/site/jacoco/jacoco.csv",run)
