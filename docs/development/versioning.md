# release versions

The release series is `1.1`, `1.11`, `1.12`, `1.13` and so on. After `1.19`
comes `1.20`. The two-part version appears unchanged in Gradle, the mod
metadata and both release JAR filenames.

`gradle/versioning.gradle` counts first-parent `build(release):` commits after
the last release of the old series, at first-parent count 139. Multiple feature
commits in one update do not skip numbers. Unreleased feature commits or local
changes under the source/build paths predict the next release version. IDE
files, local extras and release archives do not affect that prediction.

Build both supported Minecraft targets, then commit the checked JARs with a
lowercase `build(release): <version> for 26.2 and 26.3` message. That release
commit keeps the predicted version rather than incrementing it again. Keep
only the newest pair in `releases`. Do not launch Minecraft during checks.

`checkVersioning` verifies the sequence and the transition from a pending
release to its release commit. Full Git history is required for automatic
versioning; `-Pmod_version=<version>` remains available for historical builds.
