-dontobfuscate

# Keep receivers invoked via explicit component intents
-keep class com.crossbowffs.nekosms.app.BlockedSmsReceiver {
    void <init>();
}
-keep class com.crossbowffs.nekosms.app.NotificationActionReceiver {
    void <init>();
}

# Keep the LibXposed module entry class referenced from META-INF/xposed/java_init.list
-keep class com.crossbowffs.nekosms.xposed.NekoSmsXposedModule {
    void <init>();
}
