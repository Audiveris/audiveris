# Measuring OMR accuracy — a proposal

> **Status: proposal for discussion.** Nothing described here is implemented yet.
> The goal of this document is to agree on the method *before* writing any code.
> The open questions are gathered in the [last section](#open-questions).

- [Why](#why)
- [Goals and non-goals](#goals-and-non-goals)
- [Principles](#principles)
- [Ground truth](#ground-truth)
- [Scoring](#scoring)
- [Validating the scorer itself](#validating-the-scorer-itself)
- [Test protocol](#test-protocol)
- [Integration with the existing regression test](#integration-with-the-existing-regression-test)
- [Phased plan](#phased-plan)
- [Open questions](#open-questions)

## Why

`XmlExportRegressionTest` transcribes the 11 inputs of `data/regression` and compares the produced
MusicXML with a reference `<name>.xml`.
That reference is Audiveris' own previous output.
This is very good at detecting **that** something changed,
but it cannot tell whether the change made the transcription better or worse:
the program is graded against itself.

The `<name>.target.xml` files, introduced in commit 72bf455, are the first step towards an
independent reference: a hand-written correct result.
Today only the 2 drum samples have one, and the score is the number of deltas of a *line* diff
between the normalized XML texts. That number has limits:

- one delta can hide one wrong note or a whole wrong measure;
- two encodings of the same music (for example another voice numbering) count as differences;
- the numbers cannot be compared between two inputs, nor added up into a global figure.

So today we cannot answer simple questions such as
*"does release N+1 recognize notes better than release N, and by how much?"*

## Goals and non-goals

Goals — an accuracy measure that is:

1. **independent**: judged against ground truth that does not come from Audiveris;
2. **music-aware**: it compares notes, rests, clefs, keys… not lines of XML;
3. **trustworthy**: the scorer itself is tested, and the uncertainty of the result is reported;
4. **reproducible**: anybody running it on the same data gets the same numbers, and it can run in CI.

Non-goals:

- replacing the current baseline comparison: it stays, it does change detection well;
- publishing comparisons with other OMR programs (possible later, out of scope here);
- handwritten scores (Audiveris targets printed music).

## Principles

- **The referee is not a player.**
  Ground truth is never produced by correcting Audiveris output:
  whoever corrects is anchored by what they see, and errors that look plausible survive.
- **Change detection and accuracy are two different things**, kept in two different files:
  `<name>.xml` (what Audiveris produces today) and `<name>.target.xml` (what is correct).
- **Test the test**: the scorer is validated on known, injected errors.
- **Report uncertainty**, not just a single number.

## Ground truth

Three tiers, from the most exact to the most realistic:

| Tier | Image | Ground truth | Exactness | Realism |
| :--- | :--- | :--- | :--- | :--- |
| A. Synthetic | rendered from MusicXML (MuseScore, Verovio, LilyPond), several music fonts, plus simulated defects (noise, skew, blur, compression) | the source MusicXML | exact by construction | medium |
| B. Print and scan | tier A renderings, **printed on paper**, then scanned or photographed | the source MusicXML | exact by construction | high: real paper, ink, skew, lighting |
| C. Real scores | scans of real editions (public domain) | transcribed independently by two people, differences settled by a third one, or an existing independent edition (e.g. OpenScore) | high, measured | full |

Notes:

- Tier B gives real-world images with an exact answer, at almost no annotation cost.
  It is probably the best ratio of value to effort.
- For tier C, the agreement rate between the two transcribers is published with the data.
- **Finding errors in the ground truth**: where Audiveris (and possibly other OMR programs)
  disagree with the ground truth, a person checks which one is wrong.
  Regions where everybody agrees are sampled at random and checked too,
  to estimate the residual error rate of the ground truth itself.
- Only public-domain or freely licensed material enters the repository.
  The in-repository set stays small; a larger set could live elsewhere (see open questions).

## Scoring

### 1. Canonical form

Both MusicXML files (ground truth and output) are converted into the same canonical list of events,
per part, staff and measure:

- notes and rests: onset within the measure (as a rational number), duration (rational),
  pitch (step, alter, octave), chord membership, grace flag, tie start/stop;
- other symbols: clef, key signature, time signature, barline and repeat, ending,
  dynamics, articulation, ornament, tuplet, slur, lyrics syllable, text.

Layout is ignored, as the current `normalize()` already does
(positions, distances, fonts, stem directions, beam grouping).

### 2. Equivalence rules

A written table states what counts and what does not. Initial proposal:

| Counted as an error | Not counted |
| :--- | :--- |
| wrong pitch, including pitch spelling (C♯ vs D♭) | stem direction |
| wrong duration or onset | beam grouping |
| missing or extra note, rest, symbol | voice *numbering*, when the voices are otherwise identical |
| wrong clef, key, time signature | system and page breaks |
| missing or wrong tie, slur, tuplet, dynamics, articulation | layout and fonts |

For spots that are genuinely ambiguous, the ground truth may list several acceptable answers.

### 3. Alignment

1. Measures are aligned first (dynamic programming over the measure sequence,
   allowing missing or extra measures), so that one missed barline does not shift everything after it.
2. Inside aligned measures, events are matched on (onset, pitch).

### 4. Metrics

- precision, recall and F1 **per category** (notes, rests, clefs, keys, times, barlines,
  ties and slurs, dynamics, articulations, lyrics…);
- a note-level F1 requiring pitch, onset and duration to be right,
  plus "pitch only" and "rhythm only" variants to see where errors come from;
- the percentage of **measures with no error at all**, a figure users understand immediately;
- later, a weighted error score whose weights reflect the user's correction effort
  (see [phase 4](#phased-plan)).

### 5. Uncertainty

Results come with a 95 % confidence interval, computed by bootstrap over pages.
When two versions are compared, a paired bootstrap on the same pages tells whether the difference
is real or just noise.

## Validating the scorer itself

Mutation tests, part of the unit tests:
take a ground-truth file, inject a known set of errors
(delete 3 notes, change 5 pitches, shift 2 onsets, remove a key signature…),
score the mutated file against the original, and check that the scorer reports **exactly** these errors.
A scorer that is not tested this way cannot be trusted, whatever its numbers.

## Test protocol

- The test set is versioned and stratified by difficulty:
  engraving quality, density, polyphony, instruments, scan vs photo.
- A **development set** lives in the repository and may be looked at freely.
- A **held-out set** is never used to tune the engine, otherwise we would be tuning to the exam.
  How to keep it in an open-source project is an [open question](#open-questions).
- Each release gets a short report: metrics per category with their confidence intervals,
  and the comparison with the previous release.

## Integration with the existing regression test

- `XmlExportRegressionTest` keeps its current baseline comparison unchanged.
- The line-diff count of `reportTarget()` is replaced by the music-aware scorer
  when a `<name>.target.xml` exists.
- The scorer writes a summary report (text or JSON) next to the test reports, so that CI can keep it
  as an artifact.
- A new value of the existing `regression` Gradle property (for example `-Pregression=score`)
  could run only the scoring.

## Phased plan

0. **Agree on this document.**
1. Scorer + mutation tests, run on the 2 existing targets.
2. Targets for the other 9 regression inputs, transcribed independently (not by fixing the output),
   and a first tier A set of about 50 pages.
3. Tier B (print and scan) and tier C sets, report published for each release.
4. Calibration of weights: volunteers correct a few outputs, time and number of edits are recorded,
   and the weights are fitted so that the score predicts the correction effort.

## Open questions

1. Is `<name>.target.xml` in `data/regression` the right home for ground truth,
   or should accuracy data live in a separate folder (e.g. `data/accuracy`)?
2. Scorer language: Java in the test sources (single toolchain, runs in the current Gradle CI)
   or a Python tool based on music21 (mature MusicXML parsing, faster to write)?
3. Are the categories and the equivalence rules above the right ones?
   In particular: should voice assignment count? beam grouping?
4. Data size and licensing: how much image data is acceptable in the main repository?
   Git LFS, a separate repository, or a download step?
5. Held-out set: who keeps it, and how often is it run (each release? on demand?)
6. CI: should a significant accuracy drop fail the build, or only be reported?
7. Who can help transcribe tier C ground truth (it needs at least two people per page)?
