# Third-party material

The patch and the metadata comparison tool rely on the observed behavior and save layout of Project Zomboid 42.23.0 by The Indie Stone. The Java classes under `java/src/test/java/zombie` and `java/src/test/java/me` are minimal test doubles written for this project. They model the parts of the game and [ZombieBuddy](https://github.com/zed-0xff/ZombieBuddy) used by the patch. They are excluded from the runtime JAR.

The integration test requires a separate installation of Project Zomboid and ZombieBuddy. The test world used [Real USA](https://steamcommunity.com/sharedfiles/filedetails/?id=3829712469). No game binaries, dependencies, map data, or save files are distributed here.

The cover and icon were supplied by the mod author. Any underlying third-party imagery remains the property of its respective owners. The project license covers the original code and documentation only.
