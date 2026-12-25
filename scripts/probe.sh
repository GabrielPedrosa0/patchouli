#!/bin/bash
# PORT-26.4 helper: prints signatures of the classes listed below from the cached Minecraft jar.
JARS=$(find ~/.gradle/caches/fabric-loom .gradle -name '*.jar' 2>/dev/null | grep -i minecraft | grep -v sources | tr '\n' ':')
echo "$JARS" | tr ':' '\n' | head -20
for c in $(cat scripts/probe.txt); do
  echo "@@ $c"; javap -p -cp "$JARS" "$c" 2>&1 | grep -v Compiled
done
