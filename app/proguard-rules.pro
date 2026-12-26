# kotlinx.serialization ships its own R8 rules in the library; level DTOs live in data.model.
-keep,includedescriptorclasses class com.voyaword.app.data.model.**$$serializer { *; }
-keepclassmembers class com.voyaword.app.data.model.** { *** Companion; }

# The ads library brings WorkManager with an old Room, whose own rule keeps the generated database
# class but not its constructor. Without it the release version crashes when it starts.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
