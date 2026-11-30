"""Verify a handoff descriptor against the exact GitHub Actions run and artifacts."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess


def require(condition, message):
    if not condition:
        raise ValueError(message)


def verify(c, repo, run, jobs, artifacts):
    """Read-only validation of provider records; no token or payload logging."""
    require(c["repository"] == repo and re.fullmatch(r"[\w.-]+/[\w.-]+", repo),
            "Candidate repository mismatch")
    sha, run_id = c["sourceCommit"], c["runId"]
    require(run["id"] == run_id and run["head_sha"] == sha and
            run["status"] == "completed" and run["conclusion"] == "success" and
            run["path"].split("@")[0] == ".github/workflows/engineering.yml",
            "Candidate run is not the successful exact-source engineering run")
    for platform, job_name in (("linux", "engineering"), ("windows", "windows-package")):
        record = c[platform]
        matches = [j for j in jobs if j["id"] == record["jobId"]]
        require(len(matches) == 1, "Missing or duplicate " + platform + " job")
        job = matches[0]
        require(job["name"] == job_name and job["run_id"] == run_id and
                job["status"] == "completed" and job["conclusion"] == "success",
                "Candidate job did not pass: " + platform)
        upload = f"Preserve verified {platform.capitalize()} candidate"
        required_steps = [upload]
        if platform == "linux" and c.get("crossVersion"):
            require(c["crossVersion"]["status"] == "PASS", "Cross-version status is not PASS")
            required_steps.append(c["crossVersion"]["evidenceStep"])
        for step in required_steps:
            require(any(s["name"] == step and s["conclusion"] == "success"
                        for s in job["steps"]), "Missing successful step: " + step)
        matches = [a for a in artifacts if a["id"] == record["artifactId"]]
        require(len(matches) == 1, "Missing or duplicate runtime artifact: " + platform)
        artifact = matches[0]
        require(artifact["name"] == f"TeachMate-AI-{platform}-x64-{sha}" and
                artifact["digest"] == "sha256:" + record["artifactSha256"] and
                artifact["workflow_run"]["id"] == run_id and
                artifact["workflow_run"]["head_sha"] == sha and
                artifact["expired"] is False and artifact["size_in_bytes"] > 0,
                "Candidate artifact identity, digest or availability mismatch: " + platform)


def fetch(endpoint):
    return json.loads(subprocess.check_output(["gh", "api", endpoint], text=True))


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--candidate", type=Path, required=True)
    a = p.parse_args()
    try:
        c = json.loads((a.candidate / "candidate.json").read_text(encoding="utf-8"))
        repo = os.environ["GITHUB_REPOSITORY"]
        require(c["repository"] == repo and re.fullmatch(r"[\w.-]+/[\w.-]+", repo),
                "Candidate repository mismatch")
        require(type(c["runId"]) is int and c["runId"] > 0, "Invalid run ID")
        url = f"repos/{repo}/actions/runs/{c['runId']}"
        run = fetch(url)
        jobs = fetch(url + "/jobs?per_page=100")["jobs"]
        artifacts = fetch(url + "/artifacts?per_page=100")["artifacts"]
        verify(c, repo, run, jobs, artifacts)
    except (OSError, ValueError, KeyError, TypeError, AttributeError, subprocess.CalledProcessError) as exc:
        p.exit(1, f"FAIL: {exc}\n")
    print(f"PASS exact successful runtime run {c['runId']} and both artifact digests for {c['sourceCommit']}")


if __name__ == "__main__":
    main()
