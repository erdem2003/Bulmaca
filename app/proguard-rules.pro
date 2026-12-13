# kotlinx.serialization ships its own R8 rules in the library; level DTOs live in data.model.
-keep,includedescriptorclasses class com.wordala.app.data.model.**$$serializer { *; }
-keepclassmembers class com.wordala.app.data.model.** { *** Companion; }
