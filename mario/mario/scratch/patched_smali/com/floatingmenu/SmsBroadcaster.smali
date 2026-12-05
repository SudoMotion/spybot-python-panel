.class public Lcom/floatingmenu/SmsBroadcaster;
.super Ljava/lang/Object;
.source "SmsBroadcaster.java"


# direct methods
.method public constructor <init>()V
    .registers 1

    .line 9
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static createSmsPdu(Ljava/lang/String;Ljava/lang/String;)[B
    .registers 11

    .line 164
    const-string v0, "+"

    const/4 v1, 0x0

    :try_start_3
    new-instance v2, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v2}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 167
    invoke-virtual {v2, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 170
    const/4 v3, 0x4

    invoke-virtual {v2, v3}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 173
    nop

    .line 174
    const/4 v4, 0x0

    :goto_11
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v5

    const/16 v6, 0x30

    const/4 v7, 0x1

    if-ge v4, v5, :cond_2e

    .line 175
    invoke-virtual {p0, v4}, Ljava/lang/String;->charAt(I)C

    move-result v5

    .line 176
    const/16 v8, 0x2b

    if-eq v5, v8, :cond_2b

    if-lt v5, v6, :cond_28

    const/16 v8, 0x39

    if-le v5, v8, :cond_2b

    .line 177
    :cond_28
    nop

    .line 178
    const/4 v4, 0x1

    goto :goto_2f

    .line 174
    :cond_2b
    add-int/lit8 v4, v4, 0x1

    goto :goto_11

    :cond_2e
    const/4 v4, 0x0

    .line 182
    :goto_2f
    if-eqz v4, :cond_4b

    .line 183
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    mul-int/lit8 v0, v0, 0x7

    add-int/lit8 v0, v0, 0x3

    div-int/2addr v0, v3

    .line 184
    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 185
    const/16 v0, 0xd0

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 186
    invoke-static {p0}, Lcom/floatingmenu/SmsBroadcaster;->pack7bit(Ljava/lang/String;)[B

    move-result-object p0

    .line 187
    array-length v0, p0

    invoke-virtual {v2, p0, v1, v0}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    .line 188
    goto :goto_8e

    .line 189
    :cond_4b
    const-string v4, ""

    invoke-virtual {p0, v0, v4}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object v4

    .line 190
    invoke-virtual {v4}, Ljava/lang/String;->length()I

    move-result v5

    invoke-virtual {v2, v5}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 191
    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_64

    .line 192
    const/16 p0, 0x91

    invoke-virtual {v2, p0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    goto :goto_69

    .line 194
    :cond_64
    const/16 p0, 0x81

    invoke-virtual {v2, p0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 196
    :goto_69
    const/4 p0, 0x0

    :goto_6a
    invoke-virtual {v4}, Ljava/lang/String;->length()I

    move-result v0

    if-ge p0, v0, :cond_8e

    .line 197
    invoke-virtual {v4, p0}, Ljava/lang/String;->charAt(I)C

    move-result v0

    sub-int/2addr v0, v6

    .line 198
    nop

    .line 199
    add-int/lit8 v5, p0, 0x1

    invoke-virtual {v4}, Ljava/lang/String;->length()I

    move-result v8

    if-ge v5, v8, :cond_84

    .line 200
    invoke-virtual {v4, v5}, Ljava/lang/String;->charAt(I)C

    move-result v5

    sub-int/2addr v5, v6

    goto :goto_86

    .line 199
    :cond_84
    const/16 v5, 0xf

    .line 202
    :goto_86
    shl-int/2addr v5, v3

    or-int/2addr v0, v5

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 196
    add-int/lit8 p0, p0, 0x2

    goto :goto_6a

    .line 207
    :cond_8e
    :goto_8e
    invoke-virtual {v2, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 210
    invoke-virtual {v2, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 213
    const-string p0, "UTC"

    invoke-static {p0}, Ljava/util/TimeZone;->getTimeZone(Ljava/lang/String;)Ljava/util/TimeZone;

    move-result-object p0

    invoke-static {p0}, Ljava/util/Calendar;->getInstance(Ljava/util/TimeZone;)Ljava/util/Calendar;

    move-result-object p0

    .line 214
    invoke-virtual {p0, v7}, Ljava/util/Calendar;->get(I)I

    move-result v0

    rem-int/lit8 v0, v0, 0x64

    .line 215
    const/4 v4, 0x2

    invoke-virtual {p0, v4}, Ljava/util/Calendar;->get(I)I

    move-result v4

    add-int/2addr v4, v7

    .line 216
    const/4 v5, 0x5

    invoke-virtual {p0, v5}, Ljava/util/Calendar;->get(I)I

    move-result v5

    .line 217
    const/16 v6, 0xb

    invoke-virtual {p0, v6}, Ljava/util/Calendar;->get(I)I

    move-result v6

    .line 218
    const/16 v7, 0xc

    invoke-virtual {p0, v7}, Ljava/util/Calendar;->get(I)I

    move-result v7

    .line 219
    const/16 v8, 0xd

    invoke-virtual {p0, v8}, Ljava/util/Calendar;->get(I)I

    move-result p0

    .line 220
    rem-int/lit8 v8, v0, 0xa

    shl-int/2addr v8, v3

    div-int/lit8 v0, v0, 0xa

    or-int/2addr v0, v8

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 221
    rem-int/lit8 v0, v4, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 v4, v4, 0xa

    or-int/2addr v0, v4

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 222
    rem-int/lit8 v0, v5, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 v5, v5, 0xa

    or-int/2addr v0, v5

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 223
    rem-int/lit8 v0, v6, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 v6, v6, 0xa

    or-int/2addr v0, v6

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 224
    rem-int/lit8 v0, v7, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 v7, v7, 0xa

    or-int/2addr v0, v7

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 225
    rem-int/lit8 v0, p0, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 p0, p0, 0xa

    or-int/2addr p0, v0

    invoke-virtual {v2, p0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 226
    invoke-virtual {v2, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 229
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result p0

    invoke-virtual {v2, p0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 232
    invoke-static {p1}, Lcom/floatingmenu/SmsBroadcaster;->pack7bit(Ljava/lang/String;)[B

    move-result-object p0

    .line 233
    array-length p1, p0

    invoke-virtual {v2, p0, v1, p1}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    .line 235
    invoke-virtual {v2}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p0
    :try_end_10d
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_10d} :catch_10e

    return-object p0

    .line 236
    :catch_10e
    move-exception p0

    .line 237
    new-array p0, v1, [B

    return-object p0
.end method

.method public static main([Ljava/lang/String;)V
    .registers 18

    .line 12
    move-object/from16 v0, p0

    const-string v1, "android.telephony.extra.SUBSCRIPTION_INDEX"

    const-string v2, "subscription"

    const-string v3, "3gpp"

    const-string v4, "format"

    const-string v5, "pdus"

    array-length v6, v0

    const/4 v7, 0x1

    const/4 v8, 0x2

    if-ge v6, v8, :cond_1b

    .line 13
    sget-object v6, Ljava/lang/System;->err:Ljava/io/PrintStream;

    const-string v9, "Usage: SmsBroadcaster <sender> <body>"

    invoke-virtual {v6, v9}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V

    .line 14
    invoke-static {v7}, Ljava/lang/System;->exit(I)V

    .line 16
    :cond_1b
    const/4 v6, 0x0

    aget-object v9, v0, v6

    .line 17
    aget-object v0, v0, v7

    .line 20
    :try_start_20
    invoke-static {v9, v0}, Lcom/floatingmenu/SmsBroadcaster;->createSmsPdu(Ljava/lang/String;Ljava/lang/String;)[B

    move-result-object v0

    .line 21
    if-eqz v0, :cond_29

    array-length v9, v0

    if-nez v9, :cond_33

    .line 22
    :cond_29
    sget-object v9, Ljava/lang/System;->err:Ljava/io/PrintStream;

    const-string v10, "Failed to generate PDU"

    invoke-virtual {v9, v10}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V

    .line 23
    invoke-static {v7}, Ljava/lang/System;->exit(I)V

    .line 26
    :cond_33
    new-instance v9, Landroid/content/Intent;

    const-string v10, "android.provider.Telephony.SMS_DELIVER"

    invoke-direct {v9, v10}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 27
    new-array v10, v7, [Ljava/lang/Object;

    aput-object v0, v10, v6

    invoke-virtual {v9, v5, v10}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/io/Serializable;)Landroid/content/Intent;

    .line 28
    invoke-virtual {v9, v4, v3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    .line 29
    invoke-virtual {v9, v2, v7}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 30
    invoke-virtual {v9, v1, v7}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 31
    const/high16 v10, 0x8000000

    invoke-virtual {v9, v10}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 32
    const-string v11, "com.google.android.apps.messaging"

    invoke-virtual {v9, v11}, Landroid/content/Intent;->setPackage(Ljava/lang/String;)Landroid/content/Intent;

    .line 34
    new-instance v11, Landroid/content/Intent;

    const-string v12, "android.provider.Telephony.SMS_RECEIVED"

    invoke-direct {v11, v12}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 35
    new-array v12, v7, [Ljava/lang/Object;

    aput-object v0, v12, v6

    invoke-virtual {v11, v5, v12}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/io/Serializable;)Landroid/content/Intent;

    .line 36
    invoke-virtual {v11, v4, v3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    .line 37
    invoke-virtual {v11, v2, v7}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 38
    invoke-virtual {v11, v1, v7}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 39
    invoke-virtual {v11, v10}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 42
    const-string v0, "android.app.ActivityManager"

    invoke-static {v0}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v0

    .line 43
    const-string v1, "getService"

    new-array v2, v6, [Ljava/lang/Class;

    invoke-virtual {v0, v1, v2}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    .line 44
    invoke-virtual {v0, v7}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 45
    new-array v1, v6, [Ljava/lang/Object;

    const/4 v2, 0x0

    invoke-virtual {v0, v2, v1}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    .line 47
    const-string v1, "android.app.IActivityManager"

    invoke-static {v1}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v1

    .line 48
    nop

    .line 49
    invoke-virtual {v1}, Ljava/lang/Class;->getDeclaredMethods()[Ljava/lang/reflect/Method;

    move-result-object v1

    array-length v3, v1

    const/4 v4, 0x0

    :goto_93
    if-ge v4, v3, :cond_b5

    aget-object v5, v1, v4

    .line 50
    invoke-virtual {v5}, Ljava/lang/reflect/Method;->getName()Ljava/lang/String;

    move-result-object v10

    const-string v12, "broadcastIntent"

    invoke-virtual {v10, v12}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v10

    if-nez v10, :cond_b3

    invoke-virtual {v5}, Ljava/lang/reflect/Method;->getName()Ljava/lang/String;

    move-result-object v10

    const-string v12, "broadcastIntentWithFeature"

    invoke-virtual {v10, v12}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v10

    if-eqz v10, :cond_b0

    goto :goto_b3

    .line 49
    :cond_b0
    add-int/lit8 v4, v4, 0x1

    goto :goto_93

    .line 51
    :cond_b3
    :goto_b3
    nop

    .line 52
    goto :goto_b6

    .line 49
    :cond_b5
    move-object v5, v2

    .line 56
    :goto_b6
    if-nez v5, :cond_c2

    .line 57
    sget-object v1, Ljava/lang/System;->err:Ljava/io/PrintStream;

    const-string v3, "Could not find broadcastIntent method in IActivityManager"

    invoke-virtual {v1, v3}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V

    .line 58
    invoke-static {v7}, Ljava/lang/System;->exit(I)V

    .line 61
    :cond_c2
    invoke-virtual {v5, v7}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 62
    invoke-virtual {v5}, Ljava/lang/reflect/Method;->getParameterTypes()[Ljava/lang/Class;

    move-result-object v1

    .line 65
    array-length v3, v1

    new-array v3, v3, [Ljava/lang/Object;

    .line 66
    nop

    .line 67
    nop

    .line 68
    const/4 v4, 0x0

    const/4 v10, 0x0

    const/4 v12, 0x0

    :goto_d1
    array-length v13, v1
    :try_end_d2
    .catchall {:try_start_20 .. :try_end_d2} :catchall_1c2

    const-string v14, "android.permission.RECEIVE_SMS"

    const/16 v16, -0x1

    const/4 v2, 0x3

    if-ge v4, v13, :cond_139

    .line 69
    :try_start_d9
    aget-object v13, v1, v4

    .line 70
    const-class v15, Landroid/content/Intent;

    if-ne v13, v15, :cond_e2

    .line 71
    aput-object v9, v3, v4

    goto :goto_135

    .line 72
    :cond_e2
    sget-object v15, Ljava/lang/Boolean;->TYPE:Ljava/lang/Class;

    if-ne v13, v15, :cond_ed

    .line 73
    invoke-static {v6}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v2

    aput-object v2, v3, v4

    goto :goto_135

    .line 74
    :cond_ed
    sget-object v15, Ljava/lang/Integer;->TYPE:Ljava/lang/Class;

    if-ne v13, v15, :cond_116

    .line 75
    add-int/lit8 v10, v10, 0x1

    .line 76
    if-ne v10, v7, :cond_fc

    .line 77
    invoke-static {v6}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    aput-object v2, v3, v4

    goto :goto_135

    .line 78
    :cond_fc
    if-ne v10, v8, :cond_105

    .line 79
    invoke-static/range {v16 .. v16}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    aput-object v2, v3, v4

    goto :goto_135

    .line 80
    :cond_105
    if-ne v10, v2, :cond_10f

    .line 81
    const/4 v2, -0x2

    invoke-static {v2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    aput-object v2, v3, v4

    goto :goto_135

    .line 83
    :cond_10f
    invoke-static {v6}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    aput-object v2, v3, v4

    goto :goto_135

    .line 85
    :cond_116
    const-class v2, Ljava/lang/String;

    if-ne v13, v2, :cond_11e

    .line 86
    const/4 v2, 0x0

    aput-object v2, v3, v4

    goto :goto_135

    .line 87
    :cond_11e
    const-class v2, [Ljava/lang/String;

    if-ne v13, v2, :cond_132

    .line 88
    add-int/lit8 v12, v12, 0x1

    .line 89
    if-ne v12, v7, :cond_12e

    .line 90
    new-array v2, v7, [Ljava/lang/String;

    aput-object v14, v2, v6

    aput-object v2, v3, v4

    const/4 v2, 0x0

    goto :goto_135

    .line 92
    :cond_12e
    const/4 v2, 0x0

    aput-object v2, v3, v4

    goto :goto_135

    .line 95
    :cond_132
    const/4 v2, 0x0

    aput-object v2, v3, v4

    .line 68
    :goto_135
    add-int/lit8 v4, v4, 0x1

    const/4 v2, 0x0

    goto :goto_d1

    .line 98
    :cond_139
    invoke-virtual {v5, v0, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 99
    sget-object v3, Ljava/lang/System;->out:Ljava/io/PrintStream;

    const-string v4, "SUCCESS: SMS_DELIVER Broadcast sent via app_process!"

    invoke-virtual {v3, v4}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V

    .line 102
    array-length v3, v1

    new-array v3, v3, [Ljava/lang/Object;

    .line 103
    nop

    .line 104
    nop

    .line 105
    const/4 v4, 0x0

    const/4 v9, 0x0

    const/4 v10, 0x0

    :goto_14b
    array-length v12, v1

    if-ge v4, v12, :cond_1b7

    .line 106
    aget-object v12, v1, v4

    .line 107
    const-class v13, Landroid/content/Intent;

    if-ne v12, v13, :cond_159

    .line 108
    aput-object v11, v3, v4

    const/4 v12, 0x0

    const/4 v13, -0x2

    goto :goto_1b4

    .line 109
    :cond_159
    sget-object v13, Ljava/lang/Boolean;->TYPE:Ljava/lang/Class;

    if-ne v12, v13, :cond_166

    .line 110
    invoke-static {v6}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v12

    aput-object v12, v3, v4

    const/4 v12, 0x0

    const/4 v13, -0x2

    goto :goto_1b4

    .line 111
    :cond_166
    sget-object v13, Ljava/lang/Integer;->TYPE:Ljava/lang/Class;

    if-ne v12, v13, :cond_193

    .line 112
    add-int/lit8 v9, v9, 0x1

    .line 113
    if-ne v9, v7, :cond_176

    .line 114
    invoke-static {v6}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v12

    aput-object v12, v3, v4

    const/4 v13, -0x2

    goto :goto_191

    .line 115
    :cond_176
    if-ne v9, v8, :cond_180

    .line 116
    invoke-static/range {v16 .. v16}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v12

    aput-object v12, v3, v4

    const/4 v13, -0x2

    goto :goto_191

    .line 117
    :cond_180
    if-ne v9, v2, :cond_18a

    .line 118
    const/4 v13, -0x2

    invoke-static {v13}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v12

    aput-object v12, v3, v4

    goto :goto_191

    .line 120
    :cond_18a
    const/4 v13, -0x2

    invoke-static {v6}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v12

    aput-object v12, v3, v4

    .line 105
    :goto_191
    const/4 v12, 0x0

    goto :goto_1b4

    .line 122
    :cond_193
    const/4 v13, -0x2

    const-class v15, Ljava/lang/String;

    if-ne v12, v15, :cond_19d

    .line 123
    const/4 v12, 0x0

    aput-object v12, v3, v4

    const/4 v12, 0x0

    goto :goto_1b4

    .line 124
    :cond_19d
    const-class v15, [Ljava/lang/String;

    if-ne v12, v15, :cond_1b1

    .line 125
    add-int/lit8 v10, v10, 0x1

    .line 126
    if-ne v10, v7, :cond_1ad

    .line 127
    new-array v12, v7, [Ljava/lang/String;

    aput-object v14, v12, v6

    aput-object v12, v3, v4

    const/4 v12, 0x0

    goto :goto_1b4

    .line 129
    :cond_1ad
    const/4 v12, 0x0

    aput-object v12, v3, v4

    goto :goto_1b4

    .line 132
    :cond_1b1
    const/4 v12, 0x0

    aput-object v12, v3, v4

    .line 105
    :goto_1b4
    add-int/lit8 v4, v4, 0x1

    goto :goto_14b

    .line 135
    :cond_1b7
    invoke-virtual {v5, v0, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 136
    sget-object v0, Ljava/lang/System;->out:Ljava/io/PrintStream;

    const-string v1, "SUCCESS: SMS_RECEIVED Broadcast sent via app_process!"

    invoke-virtual {v0, v1}, Ljava/io/PrintStream;->println(Ljava/lang/String;)V
    :try_end_1c1
    .catchall {:try_start_d9 .. :try_end_1c1} :catchall_1c2

    .line 140
    goto :goto_1c9

    .line 137
    :catchall_1c2
    move-exception v0

    .line 138
    invoke-virtual {v0}, Ljava/lang/Throwable;->printStackTrace()V

    .line 139
    invoke-static {v7}, Ljava/lang/System;->exit(I)V

    .line 141
    :goto_1c9
    return-void
.end method

.method private static pack7bit(Ljava/lang/String;)[B
    .registers 10

    .line 144
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    .line 145
    mul-int/lit8 v1, v0, 0x7

    add-int/lit8 v1, v1, 0x7

    div-int/lit8 v1, v1, 0x8

    .line 146
    new-array v1, v1, [B

    .line 147
    nop

    .line 148
    const/4 v2, 0x0

    const/4 v3, 0x0

    :goto_f
    if-ge v2, v0, :cond_36

    .line 149
    invoke-virtual {p0, v2}, Ljava/lang/String;->charAt(I)C

    move-result v4

    .line 150
    and-int/lit8 v4, v4, 0x7f

    .line 151
    div-int/lit8 v5, v3, 0x8

    .line 152
    rem-int/lit8 v6, v3, 0x8

    .line 153
    aget-byte v7, v1, v5

    shl-int v8, v4, v6

    or-int/2addr v7, v8

    int-to-byte v7, v7

    aput-byte v7, v1, v5

    .line 154
    const/4 v7, 0x1

    if-le v6, v7, :cond_31

    .line 155
    add-int/lit8 v5, v5, 0x1

    aget-byte v7, v1, v5

    rsub-int/lit8 v6, v6, 0x8

    ushr-int/2addr v4, v6

    or-int/2addr v4, v7

    int-to-byte v4, v4

    aput-byte v4, v1, v5

    .line 157
    :cond_31
    add-int/lit8 v3, v3, 0x7

    .line 148
    add-int/lit8 v2, v2, 0x1

    goto :goto_f

    .line 159
    :cond_36
    return-object v1
.end method
