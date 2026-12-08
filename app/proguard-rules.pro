# TehNalog – R8 pravila.
# Room, Compose, Navigation i Coil donose vlastita (consumer) pravila,
# pa ovdje nije potrebno ništa dodatno.

# Zadrži nazive enum konstanti (koriste se za čuvanje u bazi i u JSON backupu).
-keepclassmembers enum com.tehnalog.app.data.model.** {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Ljepši stack trace u slučaju greške
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
