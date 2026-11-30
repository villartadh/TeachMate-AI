# Offline operator observation checklist

This source-checkout LDC utility is an observation recorder, not an automated operator test, signature, or acceptance gate. It is not included in the existing portable application. Use only synthetic records, an isolated browser profile, and a trusted candidate whose independently obtained archive checksum has been checked.

## Workflow

1. In a source checkout with Node.js 22, use the actual runtime candidate version and full commit from its published evidence. For the verified alpha.16 runtime:
   
   ```sh
   node ldc/operator-evidence.cjs template 0.1.0-alpha.16 96585322f8cf6f3b9b77ebd7e4bbb57a51ed20c8 > observations.json
   node ldc/operator-evidence.cjs report observations.json > blank-report.json
   ```

2. Read the fixed instructions in the blank report. Perform only checks appropriate to your environment. Use synthetic data throughout. Edit only the status values in observations.json: NOT_RUN, OBSERVED_OK, ISSUE_OBSERVED, or BLOCKED. Leave unperformed checks NOT_RUN. Do not add names, notes, screenshots, paths, student data, credentials, or other fields.
3. Generate a new report using `node ldc/operator-evidence.cjs report observations.json > reviewed-report.json`. Keep the files outside public source and support archives. Use new output names to avoid overwriting evidence. On Windows use Command Prompt or PowerShell 7 for UTF-8 output.
4. The digest identifies the canonical observation input; it does not authenticate the person, prove the candidate identity, or prove any checks actually occurred. The input identity is self-reported. The tool never sets manual acceptance to PASS or release readiness to true. Independent human review is still required.

No network connection, provider access, package execution, storage migration, or deployment is performed by this recorder. Do not use its output to replace the established engineering or manual acceptance gate.

Run the independent tests with `node --test ldc/operator-evidence.test.cjs`.


## Visual checklist for alpha.16

Download the trusted [standalone HTML checklist](operator/operator-alpha16.html) from this repository, then open the saved file in a browser. The exact pinned candidate is 96585322f8cf6f3b9b77ebd7e4bbb57a51ed20c8. Select observations using the dropdowns, download the JSON, and run the existing recorder's report command against it. No hand-editing of JSON is necessary. Keep the output outside the public repository. This standalone aid is not bundled in any existing portable candidate and is not a teacher-facing application feature.

Local verification: offline Chromium DOM interaction test, responsive widths 320/390/1366, eight labeled selectors, all four status categories, exact export shape and pinned identity, reset and fresh-page defaults, no external requests or script errors; no storage API in the HTML. Test: `python docs/operator/test_operator.py` with Python Playwright and /usr/bin/chromium available. Direct file and loopback navigation were blocked by the execution environment; the passing test loaded the exact HTML into an offline Chromium page with set_content. Direct file opening and actual operator acceptance remain unverified. Test selections are synthetic, not operator evidence.
