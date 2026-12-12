# Keep kotlinx.serialization serializers for API DTOs and local models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt

-keepclassmembers class com.wrtguard.android.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.wrtguard.android.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.wrtguard.android.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.wrtguard.android.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# Retrofit service interface methods
-keep,allowobfuscation,allowshrinking interface com.wrtguard.android.data.remote.WrtGuardApiService {
    *;
}
-keep,allowobfuscation,allowshrinking interface com.wrtguard.android.data.remote.GitHubApiService {
    *;
}

# Compile-only ErrorProne annotations referenced by Google Tink inside androidx.security:security-crypto
-dontwarn com.google.errorprone.annotations.CanIgnoreReturnValue
-dontwarn com.google.errorprone.annotations.CheckReturnValue
-dontwarn com.google.errorprone.annotations.Immutable
-dontwarn com.google.errorprone.annotations.RestrictedApi
