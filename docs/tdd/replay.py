"""Repeat the documented stub and final decision tests outside the main build."""
from pathlib import Path
import tempfile, subprocess, os, shutil, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[2]
mvn=os.environ.get("MVN") or shutil.which("mvn.cmd") or shutil.which("mvn")
for phase,folder in [("reconstructed stub","docs/tdd/Stub"),("final","src/main/java/banking")]:
    with tempfile.TemporaryDirectory() as d:
        p=Path(d)
        shutil.copy(root/"pom.xml",p)
        for src,kind in [(root/folder/"CreditScoreService.java","main"),
                         (root/"src/test/java/banking/CreditScoreServiceTest.java","test")]:
            dst=p/"src"/kind/"java/banking"
            dst.mkdir(parents=True)
            shutil.copy(src,dst)
        rc=subprocess.call([mvn,"-B","-ntp","test"],cwd=p,stdout=subprocess.DEVNULL)
        xml=ET.parse(p/"target/surefire-reports/TEST-banking.CreditScoreServiceTest.xml").getroot()
        assert xml.get("tests")=="11" and xml.get("errors")==xml.get("skipped")=="0"
        print(phase,xml.get("tests"),"failures",xml.get("failures"))
        for case in xml.findall("testcase"):
            print(case.get("name"), "FAIL" if case.find("failure") is not None else "PASS")
        assert (rc==0)==(phase=="final")
