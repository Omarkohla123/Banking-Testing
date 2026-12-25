"""Run both 19-test cohorts in clean, isolated source roots."""
import csv, os, shutil, subprocess, tempfile, xml.etree.ElementTree as ET
from pathlib import Path

root = Path(__file__).resolve().parents[1]
maven = os.environ.get("MVN") or shutil.which("mvn.cmd") or shutil.which("mvn")
if not maven:
    raise SystemExit("Set MVN to the Maven executable")
out = Path(tempfile.mkdtemp(prefix="account-mutations-"))
print(out, flush=True)
with (out/"results.csv").open("w", newline="") as report:
    writer = csv.writer(report)
    writer.writerow(["phase","copy","tests","failures","failed assertions"])
    for phase in ("original","post"):
        main = root/"src/main/java/banking" if phase=="post" else root/"mutants/original"
        test = root/"src/test/java/banking" if phase=="post" else main
        baseline = (main/"Account.java").read_text(encoding="utf-8-sig").splitlines()
        for name in ["baseline"]+[f"M{i}" for i in range(1,8)]:
            run = out/phase/name
            src = run/"src/main/java/banking"
            tests = run/"src/test/java/banking"
            src.mkdir(parents=True)
            tests.mkdir(parents=True)
            shutil.copy(root/"pom.xml",run)
            shutil.copy(test/"AccountTest.java",tests)
            folder = root/"mutants" if phase=="original" else root/"mutants/post"
            file = (main if name=="baseline" else folder/name)/"Account.java"
            lines = file.read_text(encoding="utf-8-sig").splitlines()
            assert len(lines)==len(baseline) and sum(a!=b for a,b in zip(lines,baseline))==int(name!="baseline")
            shutil.copy(file,src)
            with (run/"run.log").open("w") as log:
                rc = subprocess.call([maven,"-B","-ntp","-Dtest=AccountTest","-Djacoco.skip=true","test"],cwd=run,stdout=log,stderr=subprocess.STDOUT)
            suite = ET.parse(run/"target/surefire-reports/TEST-banking.AccountTest.xml").getroot()
            failed = sorted(c.get("name") for c in suite.findall("testcase") if c.find("failure") is not None)
            assert suite.get("tests")=="19" and suite.get("skipped")==suite.get("errors")=="0"
            assert (rc!=0)==bool(failed) and (name!="baseline" or not failed)
            print(phase,name,failed,flush=True)
            writer.writerow([phase,name,19,len(failed)," ".join(failed)])
            report.flush()
