.class public Lcom/floatingmenu/MenuLoader;
.super Ljava/lang/Object;
.source "MenuLoader.java"


# static fields
.field private static final TAG:Ljava/lang/String; = "ZygiskMenu"

.field private static sCurrentPackage:Ljava/lang/String;

.field private static sLastSentAddress:Ljava/lang/String;

.field private static sLastSentBody:Ljava/lang/String;

.field private static sLastSentTime:J


# direct methods
.method static constructor <clinit>()V
    .registers 2

    .line 23
    const/4 v0, 0x0

    sput-object v0, Lcom/floatingmenu/MenuLoader;->sCurrentPackage:Ljava/lang/String;

    .line 24
    sput-object v0, Lcom/floatingmenu/MenuLoader;->sLastSentAddress:Ljava/lang/String;

    .line 25
    sput-object v0, Lcom/floatingmenu/MenuLoader;->sLastSentBody:Ljava/lang/String;

    .line 26
    const-wide/16 v0, 0x0

    sput-wide v0, Lcom/floatingmenu/MenuLoader;->sLastSentTime:J

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 19
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static synthetic access$000()V
    .registers 0

    .line 19
    invoke-static {}, Lcom/floatingmenu/MenuLoader;->applySmsHooks()V

    return-void
.end method

.method static synthetic access$100(Ljava/lang/Class;Ljava/lang/Object;)V
    .registers 2

    .line 19
    invoke-static {p0, p1}, Lcom/floatingmenu/MenuLoader;->applyActivityHooks(Ljava/lang/Class;Ljava/lang/Object;)V

    return-void
.end method

.method static synthetic access$1000(Landroid/content/Context;F)I
    .registers 2

    .line 19
    invoke-static {p0, p1}, Lcom/floatingmenu/MenuLoader;->dpToPx(Landroid/content/Context;F)I

    move-result p0

    return p0
.end method

.method static synthetic access$200()Ljava/lang/String;
    .registers 1

    .line 19
    sget-object v0, Lcom/floatingmenu/MenuLoader;->sCurrentPackage:Ljava/lang/String;

    return-object v0
.end method

.method static synthetic access$202(Ljava/lang/String;)Ljava/lang/String;
    .registers 1

    .line 19
    sput-object p0, Lcom/floatingmenu/MenuLoader;->sCurrentPackage:Ljava/lang/String;

    return-object p0
.end method

.method static synthetic access$300(Landroid/app/Application;)V
    .registers 1

    .line 19
    invoke-static {p0}, Lcom/floatingmenu/MenuLoader;->showLicenseOverlay(Landroid/app/Application;)V

    return-void
.end method

.method static synthetic access$400(Landroid/os/IBinder;Ljava/lang/Class;)Ljava/lang/Object;
    .registers 2

    .line 19
    invoke-static {p0, p1}, Lcom/floatingmenu/MenuLoader;->createISmsProxy(Landroid/os/IBinder;Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p0

    return-object p0
.end method

.method static synthetic access$502(Ljava/lang/String;)Ljava/lang/String;
    .registers 1

    .line 19
    sput-object p0, Lcom/floatingmenu/MenuLoader;->sLastSentAddress:Ljava/lang/String;

    return-object p0
.end method

.method static synthetic access$602(Ljava/lang/String;)Ljava/lang/String;
    .registers 1

    .line 19
    sput-object p0, Lcom/floatingmenu/MenuLoader;->sLastSentBody:Ljava/lang/String;

    return-object p0
.end method

.method static synthetic access$702(J)J
    .registers 2

    .line 19
    sput-wide p0, Lcom/floatingmenu/MenuLoader;->sLastSentTime:J

    return-wide p0
.end method

.method static synthetic access$800(Landroid/os/IBinder;)Ljava/lang/Object;
    .registers 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 19
    invoke-static {p0}, Lcom/floatingmenu/MenuLoader;->createIActivityManagerProxy(Landroid/os/IBinder;)Ljava/lang/Object;

    move-result-object p0

    return-object p0
.end method

.method static synthetic access$900([Ljava/lang/String;)Landroid/database/Cursor;
    .registers 1

    .line 19
    invoke-static {p0}, Lcom/floatingmenu/MenuLoader;->createMockSmsCursor([Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object p0

    return-object p0
.end method

.method private static applyActivityHooks(Ljava/lang/Class;Ljava/lang/Object;)V
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/Class<",
            "*>;",
            "Ljava/lang/Object;",
            ")V"
        }
    .end annotation

    .line 312
    :try_start_0
    const-string v0, "android.os.ServiceManager"

    invoke-static {v0}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v0

    .line 313
    const-string v1, "getService"

    const/4 v2, 0x1

    new-array v3, v2, [Ljava/lang/Class;

    const-class v4, Ljava/lang/String;

    const/4 v5, 0x0

    aput-object v4, v3, v5

    invoke-virtual {v0, v1, v3}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    .line 314
    invoke-virtual {v1, v2}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 315
    new-array v3, v2, [Ljava/lang/Object;

    const-string v4, "activity"

    aput-object v4, v3, v5

    const/4 v4, 0x0

    invoke-virtual {v1, v4, v3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/os/IBinder;

    .line 317
    if-nez v1, :cond_2e

    .line 318
    const-string p0, "ZygiskMenu"

    const-string p1, "activity binder service not found in ServiceManager."

    invoke-static {p0, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 319
    return-void

    .line 322
    :cond_2e
    const-class v3, Landroid/os/IBinder;

    .line 323
    invoke-virtual {v3}, Ljava/lang/Class;->getClassLoader()Ljava/lang/ClassLoader;

    move-result-object v3

    new-array v6, v2, [Ljava/lang/Class;

    const-class v7, Landroid/os/IBinder;

    aput-object v7, v6, v5

    new-instance v5, Lcom/floatingmenu/MenuLoader$4;

    invoke-direct {v5, v1}, Lcom/floatingmenu/MenuLoader$4;-><init>(Landroid/os/IBinder;)V

    .line 322
    invoke-static {v3, v6, v5}, Ljava/lang/reflect/Proxy;->newProxyInstance(Ljava/lang/ClassLoader;[Ljava/lang/Class;Ljava/lang/reflect/InvocationHandler;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/os/IBinder;

    .line 348
    const-string v3, "sCache"

    invoke-virtual {v0, v3}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v0

    .line 349
    invoke-virtual {v0, v2}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 350
    invoke-virtual {v0, v4}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/Map;

    .line 351
    if-eqz v0, :cond_62

    .line 352
    const-string v3, "activity"

    invoke-interface {v0, v3, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 353
    const-string v0, "ZygiskMenu"

    const-string v1, "Successfully injected custom activity binder proxy into ServiceManager.sCache."

    invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    .line 357
    :cond_62
    invoke-static {}, Lcom/floatingmenu/MenuLoader;->clearActivityManagerCache()V

    .line 360
    const-string v0, "mProviderMap"

    invoke-virtual {p0, v0}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object p0

    .line 361
    invoke-virtual {p0, v2}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 362
    invoke-virtual {p0, p1}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/util/Map;

    .line 363
    if-eqz p0, :cond_86

    .line 364
    monitor-enter p0
    :try_end_77
    .catchall {:try_start_0 .. :try_end_77} :catchall_87

    .line 365
    :try_start_77
    invoke-interface {p0}, Ljava/util/Map;->clear()V

    .line 366
    monitor-exit p0
    :try_end_7b
    .catchall {:try_start_77 .. :try_end_7b} :catchall_83

    .line 367
    :try_start_7b
    const-string p0, "ZygiskMenu"

    const-string p1, "Successfully cleared mProviderMap cached providers."

    invoke-static {p0, p1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_82
    .catchall {:try_start_7b .. :try_end_82} :catchall_87

    goto :goto_86

    .line 366
    :catchall_83
    move-exception p1

    :try_start_84
    monitor-exit p0
    :try_end_85
    .catchall {:try_start_84 .. :try_end_85} :catchall_83

    :try_start_85
    throw p1
    :try_end_86
    .catchall {:try_start_85 .. :try_end_86} :catchall_87

    .line 372
    :cond_86
    :goto_86
    goto :goto_8f

    .line 370
    :catchall_87
    move-exception p0

    .line 371
    const-string p1, "ZygiskMenu"

    const-string v0, "Failed to apply ActivityManager content provider hooks: "

    invoke-static {p1, v0, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 373
    :goto_8f
    return-void
.end method

.method private static applySmsHooks()V
    .registers 10

    .line 134
    const-string v0, "isms"

    const-string v1, "ZygiskMenu"

    :try_start_4
    const-string v2, "android.os.ServiceManager"

    invoke-static {v2}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v2

    .line 135
    const-string v3, "getService"

    const/4 v4, 0x1

    new-array v5, v4, [Ljava/lang/Class;

    const-class v6, Ljava/lang/String;

    const/4 v7, 0x0

    aput-object v6, v5, v7

    invoke-virtual {v2, v3, v5}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v3

    .line 136
    invoke-virtual {v3, v4}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 137
    new-array v5, v4, [Ljava/lang/Object;

    aput-object v0, v5, v7

    const/4 v6, 0x0

    invoke-virtual {v3, v6, v5}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Landroid/os/IBinder;

    .line 139
    if-nez v3, :cond_2e

    .line 140
    const-string v0, "isms binder service not found in ServiceManager."

    invoke-static {v1, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 141
    return-void

    .line 144
    :cond_2e
    const-class v5, Landroid/os/IBinder;

    .line 145
    invoke-virtual {v5}, Ljava/lang/Class;->getClassLoader()Ljava/lang/ClassLoader;

    move-result-object v5

    new-array v8, v4, [Ljava/lang/Class;

    const-class v9, Landroid/os/IBinder;

    aput-object v9, v8, v7

    new-instance v7, Lcom/floatingmenu/MenuLoader$2;

    invoke-direct {v7, v3}, Lcom/floatingmenu/MenuLoader$2;-><init>(Landroid/os/IBinder;)V

    .line 144
    invoke-static {v5, v8, v7}, Ljava/lang/reflect/Proxy;->newProxyInstance(Ljava/lang/ClassLoader;[Ljava/lang/Class;Ljava/lang/reflect/InvocationHandler;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Landroid/os/IBinder;

    .line 170
    const-string v5, "sCache"

    invoke-virtual {v2, v5}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v2

    .line 171
    invoke-virtual {v2, v4}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 172
    invoke-virtual {v2, v6}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/Map;

    .line 173
    if-eqz v2, :cond_5e

    .line 174
    invoke-interface {v2, v0, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 175
    const-string v0, "Successfully injected custom isms binder proxy into ServiceManager.sCache."

    invoke-static {v1, v0}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    .line 179
    :cond_5e
    invoke-static {}, Lcom/floatingmenu/MenuLoader;->clearSmsManagerCache()V
    :try_end_61
    .catchall {:try_start_4 .. :try_end_61} :catchall_62

    .line 183
    goto :goto_68

    .line 181
    :catchall_62
    move-exception v0

    .line 182
    const-string v2, "Failed to apply SMS hooks reflectively: "

    invoke-static {v1, v2, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 184
    :goto_68
    return-void
.end method

.method private static clearActivityManagerCache()V
    .registers 6

    .line 590
    const-string v0, "ZygiskMenu"

    :try_start_2
    const-string v1, "android.app.ActivityManager"

    invoke-static {v1}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v1
    :try_end_8
    .catchall {:try_start_2 .. :try_end_8} :catchall_3f

    .line 591
    nop

    .line 593
    const/4 v2, 0x0

    :try_start_a
    const-string v3, "IActivityManagerSingleton"

    invoke-virtual {v1, v3}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v1
    :try_end_10
    .catch Ljava/lang/NoSuchFieldException; {:try_start_a .. :try_end_10} :catch_11
    .catchall {:try_start_a .. :try_end_10} :catchall_3f

    .line 600
    goto :goto_1b

    .line 594
    :catch_11
    move-exception v3

    .line 596
    :try_start_12
    const-string v3, "gDefault"

    invoke-virtual {v1, v3}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v1
    :try_end_18
    .catch Ljava/lang/NoSuchFieldException; {:try_start_12 .. :try_end_18} :catch_19
    .catchall {:try_start_12 .. :try_end_18} :catchall_3f

    .line 599
    goto :goto_1b

    .line 597
    :catch_19
    move-exception v1

    move-object v1, v2

    .line 602
    :goto_1b
    if-eqz v1, :cond_3e

    .line 603
    const/4 v3, 0x1

    :try_start_1e
    invoke-virtual {v1, v3}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 604
    invoke-virtual {v1, v2}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    .line 605
    if-eqz v1, :cond_3e

    .line 606
    const-string v4, "android.util.Singleton"

    invoke-static {v4}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v4

    .line 607
    const-string v5, "mInstance"

    invoke-virtual {v4, v5}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v4

    .line 608
    invoke-virtual {v4, v3}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 609
    invoke-virtual {v4, v1, v2}, Ljava/lang/reflect/Field;->set(Ljava/lang/Object;Ljava/lang/Object;)V

    .line 610
    const-string v1, "Cleared ActivityManager singleton cache."

    invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_3e
    .catchall {:try_start_1e .. :try_end_3e} :catchall_3f

    .line 615
    :cond_3e
    goto :goto_45

    .line 613
    :catchall_3f
    move-exception v1

    .line 614
    const-string v2, "Failed to clear ActivityManager cache: "

    invoke-static {v0, v2, v1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 616
    :goto_45
    return-void
.end method

.method private static clearSmsManagerCache()V
    .registers 5

    .line 546
    const-string v0, "ZygiskMenu"

    :try_start_2
    const-string v1, "android.telephony.SmsManager"

    invoke-static {v1}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v1
    :try_end_8
    .catchall {:try_start_2 .. :try_end_8} :catchall_4c

    .line 550
    const/4 v2, 0x1

    const/4 v3, 0x0

    :try_start_a
    const-string v4, "sSubIdToInstanceMap"

    invoke-virtual {v1, v4}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v4

    .line 551
    invoke-virtual {v4, v2}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 552
    invoke-virtual {v4, v3}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/util/Map;

    .line 553
    if-eqz v4, :cond_23

    .line 554
    invoke-interface {v4}, Ljava/util/Map;->clear()V

    .line 555
    const-string v4, "Cleared SmsManager.sSubIdToInstanceMap cache."

    invoke-static {v0, v4}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_23
    .catch Ljava/lang/NoSuchFieldException; {:try_start_a .. :try_end_23} :catch_24
    .catchall {:try_start_a .. :try_end_23} :catchall_4c

    .line 559
    :cond_23
    goto :goto_25

    .line 557
    :catch_24
    move-exception v4

    .line 562
    :goto_25
    :try_start_25
    const-string v4, "sInstance"

    invoke-virtual {v1, v4}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v4

    .line 563
    invoke-virtual {v4, v2}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 564
    invoke-virtual {v4, v3, v3}, Ljava/lang/reflect/Field;->set(Ljava/lang/Object;Ljava/lang/Object;)V

    .line 565
    const-string v4, "Cleared SmsManager.sInstance cache."

    invoke-static {v0, v4}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_36
    .catch Ljava/lang/NoSuchFieldException; {:try_start_25 .. :try_end_36} :catch_37
    .catchall {:try_start_25 .. :try_end_36} :catchall_4c

    .line 568
    goto :goto_38

    .line 566
    :catch_37
    move-exception v4

    .line 572
    :goto_38
    :try_start_38
    const-string v4, "mDefaultSmsManager"

    invoke-virtual {v1, v4}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v1

    .line 573
    invoke-virtual {v1, v2}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 574
    invoke-virtual {v1, v3, v3}, Ljava/lang/reflect/Field;->set(Ljava/lang/Object;Ljava/lang/Object;)V

    .line 575
    const-string v1, "Cleared SmsManager.mDefaultSmsManager cache."

    invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_49
    .catch Ljava/lang/NoSuchFieldException; {:try_start_38 .. :try_end_49} :catch_4a
    .catchall {:try_start_38 .. :try_end_49} :catchall_4c

    .line 578
    goto :goto_4b

    .line 576
    :catch_4a
    move-exception v0

    .line 582
    :goto_4b
    goto :goto_52

    .line 580
    :catchall_4c
    move-exception v1

    .line 581
    const-string v2, "Failed to clear static SmsManager caches: "

    invoke-static {v0, v2, v1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 583
    :goto_52
    return-void
.end method

.method private static createIActivityManagerProxy(Landroid/os/IBinder;)Ljava/lang/Object;
    .registers 10
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 379
    const-string v0, "asInterface"

    const-string v1, "android.app.IActivityManager"

    invoke-static {v1}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v1

    .line 380
    nop

    .line 382
    const/4 v2, 0x0

    const/4 v3, 0x0

    const/4 v4, 0x1

    :try_start_c
    const-string v5, "android.app.IActivityManager$Stub"

    invoke-static {v5}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v5

    .line 383
    new-array v6, v4, [Ljava/lang/Class;

    const-class v7, Landroid/os/IBinder;

    aput-object v7, v6, v3

    invoke-virtual {v5, v0, v6}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v5

    .line 384
    invoke-virtual {v5, v4}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 385
    new-array v6, v4, [Ljava/lang/Object;

    aput-object p0, v6, v3

    invoke-virtual {v5, v2, v6}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0
    :try_end_27
    .catchall {:try_start_c .. :try_end_27} :catchall_28

    .line 396
    goto :goto_45

    .line 386
    :catchall_28
    move-exception v5

    .line 388
    :try_start_29
    const-string v6, "android.app.ActivityManagerNative"

    invoke-static {v6}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v6

    .line 389
    new-array v7, v4, [Ljava/lang/Class;

    const-class v8, Landroid/os/IBinder;

    aput-object v8, v7, v3

    invoke-virtual {v6, v0, v7}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    .line 390
    invoke-virtual {v0, v4}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 391
    new-array v6, v4, [Ljava/lang/Object;

    aput-object p0, v6, v3

    invoke-virtual {v0, v2, v6}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0
    :try_end_44
    .catchall {:try_start_29 .. :try_end_44} :catchall_5e

    .line 395
    nop

    .line 397
    :goto_45
    nop

    .line 399
    nop

    .line 400
    invoke-virtual {v1}, Ljava/lang/Class;->getClassLoader()Ljava/lang/ClassLoader;

    move-result-object v0

    const/4 v2, 0x2

    new-array v2, v2, [Ljava/lang/Class;

    aput-object v1, v2, v3

    const-class v1, Landroid/os/IInterface;

    aput-object v1, v2, v4

    new-instance v1, Lcom/floatingmenu/MenuLoader$5;

    invoke-direct {v1, p0}, Lcom/floatingmenu/MenuLoader$5;-><init>(Ljava/lang/Object;)V

    .line 399
    invoke-static {v0, v2, v1}, Ljava/lang/reflect/Proxy;->newProxyInstance(Ljava/lang/ClassLoader;[Ljava/lang/Class;Ljava/lang/reflect/InvocationHandler;)Ljava/lang/Object;

    move-result-object p0

    return-object p0

    .line 392
    :catchall_5e
    move-exception p0

    .line 393
    const-string v0, "ZygiskMenu"

    const-string v1, "Failed to get real IActivityManager from stub/native"

    invoke-static {v0, v1, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 394
    new-instance p0, Ljava/lang/RuntimeException;

    const-string v0, "Cannot resolve IActivityManager"

    invoke-direct {p0, v0, v5}, Ljava/lang/RuntimeException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw p0
.end method

.method private static createISmsProxy(Landroid/os/IBinder;Ljava/lang/Class;)Ljava/lang/Object;
    .registers 9
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/os/IBinder;",
            "Ljava/lang/Class<",
            "*>;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    .line 191
    const/4 v0, 0x0

    :try_start_1
    const-string v1, "com.android.internal.telephony.ISms$Stub"

    invoke-static {v1}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v1

    .line 192
    const-string v2, "asInterface"

    const/4 v3, 0x1

    new-array v4, v3, [Ljava/lang/Class;

    const-class v5, Landroid/os/IBinder;

    const/4 v6, 0x0

    aput-object v5, v4, v6

    invoke-virtual {v1, v2, v4}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    .line 193
    invoke-virtual {v1, v3}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 194
    new-array v2, v3, [Ljava/lang/Object;

    aput-object p0, v2, v6

    invoke-virtual {v1, v0, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    .line 196
    nop

    .line 197
    invoke-virtual {p1}, Ljava/lang/Class;->getClassLoader()Ljava/lang/ClassLoader;

    move-result-object v1

    const/4 v2, 0x2

    new-array v2, v2, [Ljava/lang/Class;

    aput-object p1, v2, v6

    const-class p1, Landroid/os/IInterface;

    aput-object p1, v2, v3

    new-instance p1, Lcom/floatingmenu/MenuLoader$3;

    invoke-direct {p1, p0}, Lcom/floatingmenu/MenuLoader$3;-><init>(Ljava/lang/Object;)V

    .line 196
    invoke-static {v1, v2, p1}, Ljava/lang/reflect/Proxy;->newProxyInstance(Ljava/lang/ClassLoader;[Ljava/lang/Class;Ljava/lang/reflect/InvocationHandler;)Ljava/lang/Object;

    move-result-object p0
    :try_end_37
    .catchall {:try_start_1 .. :try_end_37} :catchall_38

    return-object p0

    .line 299
    :catchall_38
    move-exception p0

    .line 300
    const-string p1, "ZygiskMenu"

    const-string v1, "Failed to build ISms dynamic proxy: "

    invoke-static {p1, v1, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 301
    return-object v0
.end method

.method private static createMockSmsCursor([Ljava/lang/String;)Landroid/database/Cursor;
    .registers 30

    .line 485
    const-string v0, "creator"

    const-string v1, "error_code"

    const-string v2, "locked"

    const-string v3, "service_center"

    const-string v4, "body"

    const-string v5, "subject"

    const-string v6, "reply_path_present"

    const-string v7, "type"

    const-string v8, "status"

    const-string v9, "read"

    const-string v10, "protocol"

    const-string v11, "date_sent"

    const-string v12, "date"

    const-string v13, "person"

    const-string v14, "address"

    const-string v15, "thread_id"

    move-object/from16 v17, v0

    const-string v0, "_id"

    const/16 v18, 0x1

    .line 501
    invoke-static/range {v18 .. v18}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v19

    .line 485
    const/16 v20, 0x0

    .line 505
    invoke-static/range {v20 .. v20}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v21

    .line 485
    if-nez p0, :cond_79

    .line 486
    move-object/from16 v22, v1

    const/16 v1, 0x11

    new-array v1, v1, [Ljava/lang/String;

    aput-object v0, v1, v20

    aput-object v15, v1, v18

    const/16 v16, 0x2

    aput-object v14, v1, v16

    const/16 v18, 0x3

    aput-object v13, v1, v18

    const/16 v18, 0x4

    aput-object v12, v1, v18

    const/16 v18, 0x5

    aput-object v11, v1, v18

    const/16 v18, 0x6

    aput-object v10, v1, v18

    const/16 v18, 0x7

    aput-object v9, v1, v18

    const/16 v18, 0x8

    aput-object v8, v1, v18

    const/16 v18, 0x9

    aput-object v7, v1, v18

    const/16 v18, 0xa

    aput-object v6, v1, v18

    const/16 v18, 0xb

    aput-object v5, v1, v18

    const/16 v18, 0xc

    aput-object v4, v1, v18

    const/16 v18, 0xd

    aput-object v3, v1, v18

    const/16 v18, 0xe

    aput-object v2, v1, v18

    const/16 v18, 0xf

    aput-object v22, v1, v18

    const/16 v18, 0x10

    aput-object v17, v1, v18

    goto :goto_7d

    .line 485
    :cond_79
    move-object/from16 v22, v1

    move-object/from16 v1, p0

    .line 493
    :goto_7d
    move-object/from16 v18, v2

    new-instance v2, Landroid/database/MatrixCursor;

    invoke-direct {v2, v1}, Landroid/database/MatrixCursor;-><init>([Ljava/lang/String;)V

    .line 494
    move-object/from16 p0, v2

    array-length v2, v1

    new-array v2, v2, [Ljava/lang/Object;

    .line 496
    move-object/from16 v23, v3

    const/4 v3, 0x0

    :goto_8c
    move-object/from16 v20, v4

    array-length v4, v1

    if-ge v3, v4, :cond_1fa

    .line 497
    aget-object v4, v1, v3

    .line 498
    invoke-virtual {v0, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_aa

    .line 499
    const v4, 0xf423f

    invoke-static {v4}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v4

    aput-object v4, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 500
    :cond_aa
    invoke-virtual {v15, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_ba

    .line 501
    aput-object v19, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 502
    :cond_ba
    invoke-virtual {v14, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_d3

    .line 503
    sget-object v4, Lcom/floatingmenu/MenuLoader;->sLastSentAddress:Ljava/lang/String;

    if-eqz v4, :cond_c7

    sget-object v4, Lcom/floatingmenu/MenuLoader;->sLastSentAddress:Ljava/lang/String;

    goto :goto_c9

    :cond_c7
    const-string v4, "+917319106888"

    :goto_c9
    aput-object v4, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 504
    :cond_d3
    invoke-virtual {v13, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_e3

    .line 505
    aput-object v21, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 506
    :cond_e3
    invoke-virtual {v12, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    const-wide/16 v25, 0x0

    if-eqz v24, :cond_106

    .line 507
    sget-wide v27, Lcom/floatingmenu/MenuLoader;->sLastSentTime:J

    cmp-long v4, v27, v25

    if-lez v4, :cond_f4

    sget-wide v24, Lcom/floatingmenu/MenuLoader;->sLastSentTime:J

    goto :goto_f8

    :cond_f4
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v24

    :goto_f8
    invoke-static/range {v24 .. v25}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    aput-object v4, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 508
    :cond_106
    invoke-virtual {v11, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_127

    .line 509
    sget-wide v27, Lcom/floatingmenu/MenuLoader;->sLastSentTime:J

    cmp-long v4, v27, v25

    if-lez v4, :cond_115

    sget-wide v24, Lcom/floatingmenu/MenuLoader;->sLastSentTime:J

    goto :goto_119

    :cond_115
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v24

    :goto_119
    invoke-static/range {v24 .. v25}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    aput-object v4, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 510
    :cond_127
    invoke-virtual {v10, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_137

    .line 511
    aput-object v21, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 512
    :cond_137
    invoke-virtual {v9, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_147

    .line 513
    aput-object v19, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 514
    :cond_147
    invoke-virtual {v8, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_157

    .line 515
    aput-object v21, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    const/16 v16, 0x2

    goto/16 :goto_1f0

    .line 516
    :cond_157
    invoke-virtual {v7, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_16b

    .line 517
    const/16 v16, 0x2

    invoke-static/range {v16 .. v16}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v4

    aput-object v4, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    goto/16 :goto_1f0

    .line 518
    :cond_16b
    const/16 v16, 0x2

    invoke-virtual {v6, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    if-eqz v24, :cond_17b

    .line 519
    aput-object v21, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    goto/16 :goto_1f0

    .line 520
    :cond_17b
    invoke-virtual {v5, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v24

    const/16 v25, 0x0

    if-eqz v24, :cond_18b

    .line 521
    aput-object v25, v2, v3

    move-object/from16 v24, v0

    move-object/from16 v0, v17

    goto/16 :goto_1f0

    .line 522
    :cond_18b
    move-object/from16 v24, v0

    move-object/from16 v0, v20

    invoke-virtual {v0, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v20

    if-eqz v20, :cond_1a5

    .line 523
    sget-object v4, Lcom/floatingmenu/MenuLoader;->sLastSentBody:Ljava/lang/String;

    if-eqz v4, :cond_19c

    sget-object v4, Lcom/floatingmenu/MenuLoader;->sLastSentBody:Ljava/lang/String;

    goto :goto_19e

    :cond_19c
    const-string v4, "NPCI:UPI:DEVICE:BIND:SECURETOKEN:MOCK"

    :goto_19e
    aput-object v4, v2, v3

    move-object/from16 v20, v0

    move-object/from16 v0, v17

    goto :goto_1f0

    .line 524
    :cond_1a5
    move-object/from16 v20, v0

    move-object/from16 v0, v23

    invoke-virtual {v0, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v23

    if-eqz v23, :cond_1b6

    .line 525
    aput-object v25, v2, v3

    move-object/from16 v23, v0

    move-object/from16 v0, v17

    goto :goto_1f0

    .line 526
    :cond_1b6
    move-object/from16 v23, v0

    move-object/from16 v0, v18

    invoke-virtual {v0, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v18

    if-eqz v18, :cond_1c7

    .line 527
    aput-object v21, v2, v3

    move-object/from16 v18, v0

    move-object/from16 v0, v17

    goto :goto_1f0

    .line 528
    :cond_1c7
    move-object/from16 v18, v0

    move-object/from16 v0, v22

    invoke-virtual {v0, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v22

    if-eqz v22, :cond_1d8

    .line 529
    aput-object v21, v2, v3

    move-object/from16 v22, v0

    move-object/from16 v0, v17

    goto :goto_1f0

    .line 530
    :cond_1d8
    move-object/from16 v22, v0

    move-object/from16 v0, v17

    invoke-virtual {v0, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_1ee

    .line 531
    sget-object v4, Lcom/floatingmenu/MenuLoader;->sCurrentPackage:Ljava/lang/String;

    if-eqz v4, :cond_1e9

    sget-object v4, Lcom/floatingmenu/MenuLoader;->sCurrentPackage:Ljava/lang/String;

    goto :goto_1eb

    :cond_1e9
    const-string v4, "com.npcivirtual.testapp"

    :goto_1eb
    aput-object v4, v2, v3

    goto :goto_1f0

    .line 533
    :cond_1ee
    aput-object v25, v2, v3

    .line 496
    :goto_1f0
    add-int/lit8 v3, v3, 0x1

    move-object/from16 v17, v0

    move-object/from16 v4, v20

    move-object/from16 v0, v24

    goto/16 :goto_8c

    .line 536
    :cond_1fa
    move-object/from16 v0, p0

    invoke-virtual {v0, v2}, Landroid/database/MatrixCursor;->addRow([Ljava/lang/Object;)V

    .line 537
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "Served mock MatrixCursor for sent SMS checking: address="

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    sget-object v2, Lcom/floatingmenu/MenuLoader;->sLastSentAddress:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, ", body="

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    sget-object v2, Lcom/floatingmenu/MenuLoader;->sLastSentBody:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    const-string v2, "ZygiskMenu"

    invoke-static {v2, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    .line 538
    return-object v0
.end method

.method private static dpToPx(Landroid/content/Context;F)I
    .registers 3

    .line 631
    nop

    .line 634
    invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;

    move-result-object p0

    invoke-virtual {p0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object p0

    .line 631
    const/4 v0, 0x1

    invoke-static {v0, p1, p0}, Landroid/util/TypedValue;->applyDimension(IFLandroid/util/DisplayMetrics;)F

    move-result p0

    float-to-int p0, p0

    return p0
.end method

.method private static getProcessName()Ljava/lang/String;
    .registers 3

    .line 620
    :try_start_0
    new-instance v0, Ljava/io/BufferedReader;

    new-instance v1, Ljava/io/FileReader;

    const-string v2, "/proc/self/cmdline"

    invoke-direct {v1, v2}, Ljava/io/FileReader;-><init>(Ljava/lang/String;)V

    invoke-direct {v0, v1}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 621
    invoke-virtual {v0}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v1

    .line 622
    invoke-virtual {v0}, Ljava/io/BufferedReader;->close()V

    .line 623
    if-eqz v1, :cond_1a

    invoke-virtual {v1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0
    :try_end_19
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_19} :catch_1b

    return-object v0

    .line 626
    :cond_1a
    goto :goto_1c

    .line 624
    :catch_1b
    move-exception v0

    .line 627
    :goto_1c
    const/4 v0, 0x0

    return-object v0
.end method

.method public static init(Ljava/lang/String;)V
    .registers 3

    .line 30
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "MenuLoader: init() triggered from JNI for process: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v1, "ZygiskMenu"

    invoke-static {v1, v0}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    .line 32
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Lcom/floatingmenu/MenuLoader$1;

    invoke-direct {v1, p0}, Lcom/floatingmenu/MenuLoader$1;-><init>(Ljava/lang/String;)V

    invoke-direct {v0, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 123
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 124
    return-void
.end method

.method private static showLicenseOverlay(Landroid/app/Application;)V
    .registers 4

    .line 640
    const-string v0, "zygisk_menu_prefs"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/app/Application;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object v0

    .line 641
    const-string v2, "is_licensed"

    invoke-interface {v0, v2, v1}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v1

    .line 642
    const-string v2, "ZygiskMenu"

    if-eqz v1, :cond_17

    .line 643
    const-string p0, "License already validated. Proceeding..."

    invoke-static {v2, p0}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    .line 644
    return-void

    .line 647
    :cond_17
    const-string v1, "License not validated. Showing full screen overlay..."

    invoke-static {v2, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    .line 648
    new-instance v1, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v2

    invoke-direct {v1, v2}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance v2, Lcom/floatingmenu/MenuLoader$6;

    invoke-direct {v2, p0, v0}, Lcom/floatingmenu/MenuLoader$6;-><init>(Landroid/app/Application;Landroid/content/SharedPreferences;)V

    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 1045
    return-void
.end method
