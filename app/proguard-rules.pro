# kotlinx.serialization ships its own R8 rules in the library; level DTOs live in data.model.
-keep,includedescriptorclasses class com.voyaword.app.data.model.**$$serializer { *; }
-keepclassmembers class com.voyaword.app.data.model.** { *** Companion; }
