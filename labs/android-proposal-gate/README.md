# Deterministic source / abstention gate (isolated engineering component)

This is the next step after the archived 8/12 strict bilingual model-quality failure
(December 1, 2026). It is **not** a model-quality retest, not an APK change, and not
approval to use Qwen3 for teaching. The existing manual Android and desktop candidates
remain unchanged. No network, weights, inference, extra app permission, user data,
third-party library, or automatic review/export.

## Deliberately narrow contract

1. The teacher (or an already reviewed deterministic data entry path) selects an exact
   fact key, an operation (LOOKUP, ADD, SUBTRACT) and bounded typed evidence, up to eight
   rows. Keys are opaque ASCII identifiers; values may be Unicode English/Filipino.
   Multiple rows can have the same source ID only if they refer to different keys.
   Arbitrary prose, question understanding, model-extracted facts, inferred source
   scope, and semantic equivalence are **not** trusted by this component.
2. LOOKUP requires a curated exact literal; ADD/SUBTRACT require both explicitly typed
   integer operands in the same source. Each operand is 0–1,000,000; negative
   subtraction results are mathematically valid. The model cannot choose an operation,
   key, evidence row or operands. All rows with the selected key participate.
   Conflicting values/operands (even equal derived results) or incompatible evidence
   cause abstention; equivalent identical rows can support either explicit source ID.
3. The bounded model candidate must be complete and contain exactly one object with
   string `answer` and `source_id` (or the reserved `UNKNOWN` and JSON null).
   Duplicate/unknown fields, malformed/oversized data, extra text, invisible controls,
   unpaired surrogates and noncanonical value normalization are refused.
4. Only an exact deterministic match plus cited supporting record can create an
   immutable in-memory PRIVATE_PROPOSAL, always UNREVIEWED. Otherwise the decision
   is ABSTAIN (valid UNKNOWN with no resolved fact) or REJECT (invalid, unsupported,
   wrong answer/source, incomplete, or false abstention); neither returns a proposal.
   No automatic replacement answer or repair is returned on rejection. Source snapshot
   is frozen; use a new context after a teacher edit. No API exists to approve, persist,
   export, or bypass the application's separate teacher review gate.

The parser is a tiny, deliberately restricted JSON recognizer, not a general-purpose
JSON library. All values and output are bounded before parsing. No diagnostic logs of
input text are emitted by the component. Its input authority is a **teacher-curated
structured context**, not arbitrary sources; injection detection on raw text, curriculum
verification, and autonomous extraction are explicitly out of scope.

## Verification

- 24 new disjoint synthetic bilingual candidate decisions (12 typed facts/operations;
  one valid match/abstention and one incorrect candidate per case). These exercise
  deterministic safeguards, not language understanding or independent LLM accuracy.
- Exact original 12 real output strings replayed from the preserved report, with SHA256
  pins for the report and fixture file, and independently transcribed typed source
  rows/operations. Expected gate disposition: five UNREVIEWED proposals, three
  abstentions and four rejections. The original quality score remains 8/12 FAIL;
  passing rejection tests cannot change that score or promote the model.
- Strict JSON/schema, hidden Unicode, stale-context mutation, missing/duplicate records,
  unsupported type, identical/conflicting evidence, wrong citations, and arithmetic
  range/exhaustive small-domain contracts. The separate JDK 17 CI gate runs automatically
  only when this component, replay inputs, or its workflow changes. No model download.

Run from repo root (JDK 17 and Python 3 available):

```sh
mkdir -p /tmp/teachmate-gate-classes
python3 labs/android-proposal-gate/tests/extract_replay.py > /tmp/teachmate-gate-replay.tsv
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d /tmp/teachmate-gate-classes \
  labs/android-proposal-gate/src/org/teachmate/offline/gate/EvidenceGate.java \
  labs/android-proposal-gate/tests/EvidenceGateContract.java
java -cp /tmp/teachmate-gate-classes org.teachmate.offline.gate.EvidenceGateContract /tmp/teachmate-gate-replay.tsv
```

Future app integration requires independently evaluated model candidate and held-out
bilingual cases, real device resource evidence, teacher-reviewed evidence-entry and
intent-selection UI, review-state binding across edits, APK engineering gate and
physical acceptance; no release claim from this host-side component.
