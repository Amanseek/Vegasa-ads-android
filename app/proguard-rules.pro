-keep class com.vegasatech.ads.work.** { *; }
-dontwarn com.google.mlkit.**

# Crash reports: keep file names and line numbers so each report points at the exact line
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception
