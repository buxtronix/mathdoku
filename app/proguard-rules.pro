# Remove unused code, but keep the names. The source is public, and this keeps
# crash reports readable without a mapping file.
-dontobfuscate

# AChartEngine creates its chart classes by reflection.
-keep class org.achartengine.** { *; }
