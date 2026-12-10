# Stage 0 — AI Baseline

## AI Generation

- Tool: ChatGPT
- Model: GPT-6.2 Sol Medium
- Number of prompts: 1
- Java version: 17.0.21.1
- Maven version: 3.9.9
- JUnit version: 5.11.4
- JaCoCo version: 0.8.12
- PIT version: 1.20.4
- Mutation operators: STRONGER

## Original Prompt

Analyze the three attached Java classes and provide the following:

1. A comprehensive JUnit 5 test suite for the functionality of these classes. Place the tests in the package `edu.university.enrollment.baseline_ai`.
2. An Equivalence Partitioning (EP) and Boundary Value Analysis (BVA) table for the main input-dependent behaviors.
3. A Finite State Machine (FSM) model describing the course enrollment system, including its states, events, and transitions.

Provide complete Java test files with all necessary imports. Use Java 17 and JUnit 5. Do not modify the original source code.

## Manual Corrections

No manual corrections were required. All AI-generated tests compiled and passed without modifications.

## Baseline Results

| Metric | Result |
|---|---:|
| CourseEnrollment test cases | 61 |
| Participant test cases | 11 |
| ScholarshipParticipant test cases | 20 |
| Total executed test cases | 92 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| JaCoCo instruction coverage | 99.87% |
| JaCoCo line coverage | 99.25% |
| JaCoCo branch coverage | 98.04% |
| Generated mutants | 172 |
| Killed mutants | 169 |
| Surviving mutants | 3 |
| Uncovered mutants | 0 |
| Mutation coverage | 98.26% |
| Test strength | 98.26% |

## Surviving Mutants

| ID | Method | Line | Mutation index | Block |
|---|---|---:|---:|---:|
| M1 | calculatePayableAmount | 99 | 58 | 15 |
| M2 | promoteNextWaitlisted | 147 | 26 | 4 |
| M3 | promoteNextWaitlisted | 147 | 30 | 5 |

## Initial Assessment

The AI-generated baseline demonstrates high structural coverage and mutation detection effectiveness. Nevertheless, high coverage does not establish completeness of equivalence partitions, boundary values, FSM transitions, or logical clause independence. The three surviving mutants require further investigation to distinguish testing weaknesses from equivalent mutations. Independent black-box and white-box analysis will be performed in the subsequent stages.

## Limitation

The original baseline produced only three surviving mutants, fewer than the four requested by the assignment. The original AI-generated suite and mutation configuration have been preserved without deliberate weakening.

## Preserved Reports

- JaCoCo: `reports/baseline/jacoco/index.html`
- PIT: `reports/baseline/pit/index.html`
- Initial EP/BVA and FSM: `reports/baseline/Enrollment-Testing-Analysis.md`