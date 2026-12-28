# Qualification: empty-range rotate

Baseline `500b5bd0b9dce8320baa049fd01bcb4b689affc3`, exact 108 input Git blobs, all 104 production Java files. Java 21.0.2 targeting Java 8; real JUnit Platform Console 1.11.4 with Vintage JUnit4, assertions enabled.

RED: `ListRotationRangeTest` ran 102 tests across generic, 8 primitive, and 8 boxed families, each GapList and BigList. 68 controls passed, 34 zero-length tests failed (ArithmeticException / by zero at the owner doRotate method). Existing 11 growth/offset tests independently passed. Current documented rotate permits a valid zero-length range; it has no elements to move.

Repair: canonical IList.doRotate returns before modulo when length is zero; exact corresponding guard projected to all eight checked-in generated IList primitive mirrors. Public validation occurs before the guard; no other source behavior/format/API change. Existing generator BuildSourceIList remains owner; full generator execution not qualified (test tool dependencies absent). Repeat projection has no changed bytes.

GREEN: recompiled all 104 source files and three test files; strict test lint `-Xlint:all,-options -Werror`. Production lint 515 baseline warnings and identical 515 candidate warnings (normalized checkout prefix and line number only); this patch adds none. Real JUnit selected the two existing growth tests and new rotation suite: 113/113 passed independently in mixed and `-Xint` Java21, zero fail/skip/abort. Positive non-empty range tested against JDK Collections.rotate, invalid ordinary ranges retain IndexOutOfBoundsException and unchanged list. No merge/release, no full Gradle/MagicTest/hosted CI claim.

The tests are ordinary JUnit4 and live alongside the existing GapListArrayGrowthTest/GapListOffsetGrowthTest; no new build framework or dependency added.
