# The app's own R8 rules (docs/07-decisions/0111-r8-for-the-release-build.md). The libraries bring their own.
# tools/dex-check.py reads the -keepnames rules and checks the mapping file against them.

# ER-08: the error report names a screen after the class of its key.
-keepnames class * implements androidx.navigation3.runtime.NavKey

# ER-01: stack traces keep their line numbers; the mapping file of the version turns them back.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ML Kit creates its registrars by reflection; the library's own rule keeps the classes, not their constructors,
# and the scanner then crashes when the camera starts.
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
