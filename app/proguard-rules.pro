# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep app entry points, services, and broadcast receivers intact for release shrinking
-keep class com.example.LuminaApplication { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.core.service.DynamicIslandService { *; }
-keep class com.example.core.service.IslandNotificationListener { *; }
-keep class com.example.core.receiver.BootRestartReceiver { *; }
-keep class com.example.core.model.** { *; }

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
