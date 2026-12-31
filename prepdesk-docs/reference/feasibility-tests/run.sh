#!/bin/bash
# Repeats both tests with the installed Java 25. Needs macOS. Compiled files go to a temporary folder. Downloads nothing.
set -e
cd "$(dirname "$0")"; T=$(mktemp -d); SRC=../../../prepdesk/backend/runner/src/main; P=com.prepdesk.runner
mkdir -p "$T/driver/com/prepdesk/runner"
cp "$SRC"/resources/com/prepdesk/runner/* "$T/driver/com/prepdesk/runner/"
javac -d "$T/driver" "$SRC"/java/com/prepdesk/runner/*.java recording/{RecordingTest,HardCases,Oracle}.java autocomplete/Completion*.java
javac -d "$T/recorder" recording/Rec.java recording/TraceMain.java
javac -Xlint:none -d "$T/completer" autocomplete/Completer.java
(cd recording; java -cp "$T/driver" $P.RecordingTest "$T/recorder" "$T/steps" 4; python3 compare.py "$T/driver" "$T/steps" "$T/debugger") &
(cd recording; java -cp "$T/driver" $P.HardCases "$T/recorder") &
wait
cd autocomplete
for v in 17 21 25; do java -cp "$T/driver" $P.CompletionTest "$T/completer" $v cases.txt; done
java -cp "$T/driver" $P.CompletionTest "$T/completer" 21 cases-unseen.txt
java -cp "$T/driver" $P.CompletionStress "$T/completer"
