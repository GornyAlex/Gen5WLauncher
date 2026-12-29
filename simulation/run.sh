#!/bin/bash
set -eu
b=$1
mkdir -p "$b/test"
javac --release 8 -cp "$b/classes:$ANDROID_JAR" -encoding UTF-8 -d "$b/test" $(find simulation stubs -name '*.java') \
    app/java/com/gen5w/launcher/media/{RadioArtwork,Station,RadioFeed,HdFeed,SxmFeed,SatelliteControl,SatellitePresets}.java
java -cp "$b/test" com.gen5w.launcher.media.RadioTestHost
java -cp "$b/test:$b/classes:$ANDROID_JAR" com.gen5w.launcher.media.SourceSwitchTest
java -cp "$b/test:$b/classes" UserMuteTest
java -cp "$b/test:$b/classes:$ANDROID_JAR" com.gen5w.launcher.media.MediaRemoteTest
java -ea -cp "$b/test:$b/classes" RadioLevelTest
java -ea -cp "$b/test:$b/classes" QuietTest
javac --release 8 -cp "$b/service" -d "$b/test" tests/ProjectionWidthTest.java
java -ea -cp "$b/test:$b/service" com.gen5w.launcher.svc.ProjectionWidthTest
# Run the callback test separately so its IPC stub never shadows the production client elsewhere.
javac --release 8 -cp "$b/classes" -d "$b/switch-test" tests/projection/*.java
java -ea -cp "$b/switch-test:$b/classes" com.gen5w.launcher.ProjectionSwitchTest
java -ea -cp "$b/test:$b/classes:$ANDROID_JAR" com.gen5w.launcher.TraceTest "$b"
java -ea -Djava.awt.headless=true -cp "$b/test:$b/classes:$ANDROID_JAR" com.gen5w.launcher.media.ProjectionSamplesTest "$b"
java -ea -cp "$b/test:$b/classes:$ANDROID_JAR" com.gen5w.launcher.media.BluetoothControlsTest
java -ea -cp "$b/test:$b/classes:$ANDROID_JAR" com.gen5w.launcher.media.Gen5wBluetoothTest
