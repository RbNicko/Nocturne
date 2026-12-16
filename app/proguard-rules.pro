# Reglas de ProGuard/R8 para Nocturne

# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class com.nocturne.player.data.** { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Media3 (las reglas de consumo de las AAR se aplican automáticamente)
-keep class androidx.media3.common.util.UnstableApi { *; }
-keepclassmembers class * {
    @androidx.media3.common.util.UnstableApi *;
}
-dontwarn androidx.media3.**

# Enum usados por nombre (valores guardados en preferencias y base de datos)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# SnakeYAML (parser de Lyricsfile)
-keep class org.snakeyaml.** { *; }
-dontwarn org.snakeyaml.**

# Metadatos
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
