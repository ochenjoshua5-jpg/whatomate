# The wrapper exposes no JavaScript bridge. Keep only the Activity referenced by
# the manifest; Android's optimized default rules handle platform WebView APIs.
-keep class com.ochenjoshua.whatomate.MainActivity { *; }
