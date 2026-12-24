# ProEstate ProGuard/R8 Rules

# Keep Kotlinx Serialization models for Supabase DTOs
-keep class com.proestate.app.data.remote.dto.** { *; }
-keep class com.proestate.app.domain.model.** { *; }

# Keep Kotlinx Serialization generated serializers (specific)
-keep @kotlinx.serialization.Serializable class *
-keep class kotlinx.serialization.descriptors.SerialDescriptor { *; }
-keep class kotlinx.serialization.encoding.** { *; }
-keep class kotlinx.serialization.json.** { *; }

# Keep Supabase client and related classes
-keep class io.github.jan.supabase.** { *; }

# Keep Ktor client classes
-keep class io.ktor.** { *; }

# Keep annotations for serialization
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep Parcelable implementations (if any)
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Keep ViewModel and Lifecycle classes
-keep class androidx.lifecycle.** { *; }
-keep class com.proestate.app.ui.screens.**.*ViewModel { *; }

# Keep Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }

# Suppress warnings for unused classes in release build
-dontwarn kotlinx.serialization.**
-dontwarn io.github.jan.supabase.**
-dontwarn io.ktor.**
