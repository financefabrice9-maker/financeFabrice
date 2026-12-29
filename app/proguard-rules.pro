# ClairBudget release ProGuard / R8 rules (Google Play ready)

# Preserve @Keep annotated classes (including Firestore data models)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
    @com.google.firebase.firestore.PropertyName *;
}

# Moshi JSON codegen & Retrofit interfaces
-keep class com.squareup.moshi.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers,allowobfuscation class * {
    @com.squareup.moshi.Json *;
}
-keep interface com.example.data.remote.** { *; }

# Keep stack trace line numbers for Play Console crash symbolication
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
