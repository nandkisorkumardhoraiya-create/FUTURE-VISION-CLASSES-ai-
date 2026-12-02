# Project specific ProGuard rules for FUTURE VISION CLASSES

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod

# Keep ViewModels and Room entities
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}
-keep class com.example.data.local.** { *; }
-keep class com.example.ui.** { *; }

# Keep Firebase AI Logic & App Check classes
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-dontwarn com.google.firebase.ai.**
