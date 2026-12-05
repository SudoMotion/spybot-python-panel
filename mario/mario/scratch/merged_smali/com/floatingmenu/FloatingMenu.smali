.class public Lcom/floatingmenu/FloatingMenu;
.super Ljava/lang/Object;
.source "FloatingMenu.java"


# static fields
.field private static final TAG_MENU:Ljava/lang/String; = "zygisk_floating_menu"

.field private static sBodyText:Ljava/lang/String;

.field private static sDemoFeature1:Z

.field private static sDemoFeature2:Z

.field public static sHookIncoming:Z

.field public static sHookOutgoing:Z

.field private static sSenderText:Ljava/lang/String;


# direct methods
.method static constructor <clinit>()V
    .registers 1

    .line 29
    const/4 v0, 0x0

    sput-boolean v0, Lcom/floatingmenu/FloatingMenu;->sHookIncoming:Z

    .line 30
    sput-boolean v0, Lcom/floatingmenu/FloatingMenu;->sHookOutgoing:Z

    .line 31
    sput-boolean v0, Lcom/floatingmenu/FloatingMenu;->sDemoFeature1:Z

    .line 32
    sput-boolean v0, Lcom/floatingmenu/FloatingMenu;->sDemoFeature2:Z

    .line 33
    const-string v0, "AD-TEST-S"

    sput-object v0, Lcom/floatingmenu/FloatingMenu;->sSenderText:Ljava/lang/String;

    .line 34
    const-string v0, ""

    sput-object v0, Lcom/floatingmenu/FloatingMenu;->sBodyText:Ljava/lang/String;

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 26
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static synthetic access$000(Landroid/content/Context;F)I
    .registers 2

    .line 26
    invoke-static {p0, p1}, Lcom/floatingmenu/FloatingMenu;->dpToPx(Landroid/content/Context;F)I

    move-result p0

    return p0
.end method

.method static synthetic access$100()Z
    .registers 1

    .line 26
    sget-boolean v0, Lcom/floatingmenu/FloatingMenu;->sDemoFeature1:Z

    return v0
.end method

.method static synthetic access$102(Z)Z
    .registers 1

    .line 26
    sput-boolean p0, Lcom/floatingmenu/FloatingMenu;->sDemoFeature1:Z

    return p0
.end method

.method static synthetic access$200(Landroid/content/Context;Ljava/lang/String;)V
    .registers 2

    .line 26
    invoke-static {p0, p1}, Lcom/floatingmenu/FloatingMenu;->showToast(Landroid/content/Context;Ljava/lang/String;)V

    return-void
.end method

.method static synthetic access$300()Z
    .registers 1

    .line 26
    sget-boolean v0, Lcom/floatingmenu/FloatingMenu;->sDemoFeature2:Z

    return v0
.end method

.method static synthetic access$302(Z)Z
    .registers 1

    .line 26
    sput-boolean p0, Lcom/floatingmenu/FloatingMenu;->sDemoFeature2:Z

    return p0
.end method

.method static synthetic access$400()Ljava/lang/String;
    .registers 1

    .line 26
    sget-object v0, Lcom/floatingmenu/FloatingMenu;->sSenderText:Ljava/lang/String;

    return-object v0
.end method

.method static synthetic access$402(Ljava/lang/String;)Ljava/lang/String;
    .registers 1

    .line 26
    sput-object p0, Lcom/floatingmenu/FloatingMenu;->sSenderText:Ljava/lang/String;

    return-object p0
.end method

.method static synthetic access$500()Ljava/lang/String;
    .registers 1

    .line 26
    sget-object v0, Lcom/floatingmenu/FloatingMenu;->sBodyText:Ljava/lang/String;

    return-object v0
.end method

.method static synthetic access$502(Ljava/lang/String;)Ljava/lang/String;
    .registers 1

    .line 26
    sput-object p0, Lcom/floatingmenu/FloatingMenu;->sBodyText:Ljava/lang/String;

    return-object p0
.end method

.method static synthetic access$600(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .registers 3

    .line 26
    invoke-static {p0, p1, p2}, Lcom/floatingmenu/FloatingMenu;->triggerLocalSmsBroadcast(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method private static createSmsPdu(Ljava/lang/String;Ljava/lang/String;)[B
    .registers 11

    .line 773
    const-string v0, "+"

    const/4 v1, 0x0

    :try_start_3
    new-instance v2, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v2}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 776
    invoke-virtual {v2, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 779
    const/4 v3, 0x4

    invoke-virtual {v2, v3}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 782
    nop

    .line 783
    const/4 v4, 0x0

    :goto_11
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v5

    const/16 v6, 0x30

    const/4 v7, 0x1

    if-ge v4, v5, :cond_2e

    .line 784
    invoke-virtual {p0, v4}, Ljava/lang/String;->charAt(I)C

    move-result v5

    .line 785
    const/16 v8, 0x2b

    if-eq v5, v8, :cond_2b

    if-lt v5, v6, :cond_28

    const/16 v8, 0x39

    if-le v5, v8, :cond_2b

    .line 786
    :cond_28
    nop

    .line 787
    const/4 v4, 0x1

    goto :goto_2f

    .line 783
    :cond_2b
    add-int/lit8 v4, v4, 0x1

    goto :goto_11

    :cond_2e
    const/4 v4, 0x0

    .line 791
    :goto_2f
    if-eqz v4, :cond_4b

    .line 794
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    mul-int/lit8 v0, v0, 0x7

    add-int/lit8 v0, v0, 0x3

    div-int/2addr v0, v3

    .line 795
    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 796
    const/16 v0, 0xd0

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 797
    invoke-static {p0}, Lcom/floatingmenu/FloatingMenu;->pack7bit(Ljava/lang/String;)[B

    move-result-object p0

    .line 798
    array-length v0, p0

    invoke-virtual {v2, p0, v1, v0}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    .line 799
    goto :goto_8e

    .line 800
    :cond_4b
    const-string v4, ""

    invoke-virtual {p0, v0, v4}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object v4

    .line 801
    invoke-virtual {v4}, Ljava/lang/String;->length()I

    move-result v5

    invoke-virtual {v2, v5}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 802
    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_64

    .line 803
    const/16 p0, 0x91

    invoke-virtual {v2, p0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    goto :goto_69

    .line 805
    :cond_64
    const/16 p0, 0x81

    invoke-virtual {v2, p0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 807
    :goto_69
    const/4 p0, 0x0

    :goto_6a
    invoke-virtual {v4}, Ljava/lang/String;->length()I

    move-result v0

    if-ge p0, v0, :cond_8e

    .line 808
    invoke-virtual {v4, p0}, Ljava/lang/String;->charAt(I)C

    move-result v0

    sub-int/2addr v0, v6

    .line 809
    nop

    .line 810
    add-int/lit8 v5, p0, 0x1

    invoke-virtual {v4}, Ljava/lang/String;->length()I

    move-result v8

    if-ge v5, v8, :cond_84

    .line 811
    invoke-virtual {v4, v5}, Ljava/lang/String;->charAt(I)C

    move-result v5

    sub-int/2addr v5, v6

    goto :goto_86

    .line 810
    :cond_84
    const/16 v5, 0xf

    .line 813
    :goto_86
    shl-int/2addr v5, v3

    or-int/2addr v0, v5

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 807
    add-int/lit8 p0, p0, 0x2

    goto :goto_6a

    .line 818
    :cond_8e
    :goto_8e
    invoke-virtual {v2, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 821
    invoke-virtual {v2, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 824
    const-string p0, "UTC"

    invoke-static {p0}, Ljava/util/TimeZone;->getTimeZone(Ljava/lang/String;)Ljava/util/TimeZone;

    move-result-object p0

    invoke-static {p0}, Ljava/util/Calendar;->getInstance(Ljava/util/TimeZone;)Ljava/util/Calendar;

    move-result-object p0

    .line 825
    invoke-virtual {p0, v7}, Ljava/util/Calendar;->get(I)I

    move-result v0

    rem-int/lit8 v0, v0, 0x64

    .line 826
    const/4 v4, 0x2

    invoke-virtual {p0, v4}, Ljava/util/Calendar;->get(I)I

    move-result v4

    add-int/2addr v4, v7

    .line 827
    const/4 v5, 0x5

    invoke-virtual {p0, v5}, Ljava/util/Calendar;->get(I)I

    move-result v5

    .line 828
    const/16 v6, 0xb

    invoke-virtual {p0, v6}, Ljava/util/Calendar;->get(I)I

    move-result v6

    .line 829
    const/16 v7, 0xc

    invoke-virtual {p0, v7}, Ljava/util/Calendar;->get(I)I

    move-result v7

    .line 830
    const/16 v8, 0xd

    invoke-virtual {p0, v8}, Ljava/util/Calendar;->get(I)I

    move-result p0

    .line 831
    rem-int/lit8 v8, v0, 0xa

    shl-int/2addr v8, v3

    div-int/lit8 v0, v0, 0xa

    or-int/2addr v0, v8

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 832
    rem-int/lit8 v0, v4, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 v4, v4, 0xa

    or-int/2addr v0, v4

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 833
    rem-int/lit8 v0, v5, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 v5, v5, 0xa

    or-int/2addr v0, v5

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 834
    rem-int/lit8 v0, v6, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 v6, v6, 0xa

    or-int/2addr v0, v6

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 835
    rem-int/lit8 v0, v7, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 v7, v7, 0xa

    or-int/2addr v0, v7

    invoke-virtual {v2, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 836
    rem-int/lit8 v0, p0, 0xa

    shl-int/2addr v0, v3

    div-int/lit8 p0, p0, 0xa

    or-int/2addr p0, v0

    invoke-virtual {v2, p0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 837
    invoke-virtual {v2, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 840
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result p0

    invoke-virtual {v2, p0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 843
    invoke-static {p1}, Lcom/floatingmenu/FloatingMenu;->pack7bit(Ljava/lang/String;)[B

    move-result-object p0

    .line 844
    array-length p1, p0

    invoke-virtual {v2, p0, v1, p1}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    .line 846
    invoke-virtual {v2}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p0
    :try_end_10d
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_10d} :catch_10e

    return-object p0

    .line 847
    :catch_10e
    move-exception p0

    .line 848
    new-array p0, v1, [B

    return-object p0
.end method

.method private static dpToPx(Landroid/content/Context;F)I
    .registers 3

    .line 744
    nop

    .line 745
    invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;

    move-result-object p0

    invoke-virtual {p0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object p0

    .line 744
    const/4 v0, 0x1

    invoke-static {v0, p1, p0}, Landroid/util/TypedValue;->applyDimension(IFLandroid/util/DisplayMetrics;)F

    move-result p0

    float-to-int p0, p0

    return p0
.end method

.method public static forwardSmsToTelegram(Ljava/lang/String;Ljava/lang/String;)V
    .registers 4

    .line 1060
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Lcom/floatingmenu/FloatingMenu$6;

    invoke-direct {v1, p0, p1}, Lcom/floatingmenu/FloatingMenu$6;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    invoke-direct {v0, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 1077
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 1078
    return-void
.end method

.method private static injectSmsSystemWideAsync(Ljava/lang/String;Ljava/lang/String;)V
    .registers 4

    .line 946
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Lcom/floatingmenu/FloatingMenu$4;

    invoke-direct {v1, p0, p1}, Lcom/floatingmenu/FloatingMenu$4;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    invoke-direct {v0, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 969
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 970
    return-void
.end method

.method public static loadTelegramConfig()[Ljava/lang/String;
    .registers 8

    .line 973
    const-string v0, "UTF-8"

    .line 975
    const/4 v1, 0x1

    const/4 v2, 0x0

    const/4 v3, 0x2

    const/4 v4, 0x0

    :try_start_6
    new-instance v5, Ljava/net/Socket;

    const-string v6, "127.0.0.1"

    const v7, 0xbca2

    invoke-direct {v5, v6, v7}, Ljava/net/Socket;-><init>(Ljava/lang/String;I)V
    :try_end_10
    .catchall {:try_start_6 .. :try_end_10} :catchall_61

    .line 976
    :try_start_10
    invoke-virtual {v5}, Ljava/net/Socket;->getOutputStream()Ljava/io/OutputStream;

    move-result-object v4

    .line 977
    const-string v6, "GET_CONFIG\n"

    invoke-virtual {v6, v0}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object v6

    invoke-virtual {v4, v6}, Ljava/io/OutputStream;->write([B)V

    .line 978
    invoke-virtual {v4}, Ljava/io/OutputStream;->flush()V

    .line 980
    new-instance v4, Ljava/io/BufferedReader;

    new-instance v6, Ljava/io/InputStreamReader;

    .line 981
    invoke-virtual {v5}, Ljava/net/Socket;->getInputStream()Ljava/io/InputStream;

    move-result-object v7

    invoke-direct {v6, v7, v0}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;Ljava/lang/String;)V

    invoke-direct {v4, v6}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 982
    invoke-virtual {v4}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v0

    .line 983
    if-eqz v0, :cond_57

    const-string v4, "|"

    invoke-virtual {v0, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_57

    .line 984
    const-string v4, "\\|"

    const/4 v6, -0x1

    invoke-virtual {v0, v4, v6}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v0

    .line 985
    array-length v4, v0

    if-lt v4, v3, :cond_57

    .line 986
    aget-object v4, v0, v2

    aget-object v0, v0, v1

    new-array v6, v3, [Ljava/lang/String;

    aput-object v4, v6, v2

    aput-object v0, v6, v1
    :try_end_50
    .catchall {:try_start_10 .. :try_end_50} :catchall_5e

    .line 992
    nop

    .line 993
    :try_start_51
    invoke-virtual {v5}, Ljava/net/Socket;->close()V
    :try_end_54
    .catchall {:try_start_51 .. :try_end_54} :catchall_55

    goto :goto_56

    :catchall_55
    move-exception v0

    .line 986
    :goto_56
    return-object v6

    .line 992
    :cond_57
    nop

    .line 993
    :try_start_58
    invoke-virtual {v5}, Ljava/net/Socket;->close()V
    :try_end_5b
    .catchall {:try_start_58 .. :try_end_5b} :catchall_5c

    goto :goto_6e

    :catchall_5c
    move-exception v0

    goto :goto_6e

    .line 989
    :catchall_5e
    move-exception v0

    move-object v4, v5

    goto :goto_62

    :catchall_61
    move-exception v0

    .line 990
    :goto_62
    :try_start_62
    const-string v5, "zygisk_floating_menu"

    const-string v6, "Error loading Telegram config"

    invoke-static {v5, v6, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I
    :try_end_69
    .catchall {:try_start_62 .. :try_end_69} :catchall_77

    .line 992
    if-eqz v4, :cond_6e

    .line 993
    :try_start_6b
    invoke-virtual {v4}, Ljava/net/Socket;->close()V
    :try_end_6e
    .catchall {:try_start_6b .. :try_end_6e} :catchall_5c

    .line 996
    :cond_6e
    :goto_6e
    new-array v0, v3, [Ljava/lang/String;

    const-string v3, ""

    aput-object v3, v0, v2

    aput-object v3, v0, v1

    return-object v0

    .line 992
    :catchall_77
    move-exception v0

    if-eqz v4, :cond_7f

    .line 993
    :try_start_7a
    invoke-virtual {v4}, Ljava/net/Socket;->close()V
    :try_end_7d
    .catchall {:try_start_7a .. :try_end_7d} :catchall_7e

    goto :goto_7f

    :catchall_7e
    move-exception v1

    .line 995
    :cond_7f
    :goto_7f
    throw v0
.end method

.method private static pack7bit(Ljava/lang/String;)[B
    .registers 10

    .line 753
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    .line 754
    mul-int/lit8 v1, v0, 0x7

    add-int/lit8 v1, v1, 0x7

    div-int/lit8 v1, v1, 0x8

    .line 755
    new-array v1, v1, [B

    .line 756
    nop

    .line 757
    const/4 v2, 0x0

    const/4 v3, 0x0

    :goto_f
    if-ge v2, v0, :cond_36

    .line 758
    invoke-virtual {p0, v2}, Ljava/lang/String;->charAt(I)C

    move-result v4

    .line 759
    and-int/lit8 v4, v4, 0x7f

    .line 760
    div-int/lit8 v5, v3, 0x8

    .line 761
    rem-int/lit8 v6, v3, 0x8

    .line 762
    aget-byte v7, v1, v5

    shl-int v8, v4, v6

    or-int/2addr v7, v8

    int-to-byte v7, v7

    aput-byte v7, v1, v5

    .line 763
    const/4 v7, 0x1

    if-le v6, v7, :cond_31

    .line 764
    add-int/lit8 v5, v5, 0x1

    aget-byte v7, v1, v5

    rsub-int/lit8 v6, v6, 0x8

    ushr-int/2addr v4, v6

    or-int/2addr v4, v7

    int-to-byte v4, v4

    aput-byte v4, v1, v5

    .line 766
    :cond_31
    add-int/lit8 v3, v3, 0x7

    .line 757
    add-int/lit8 v2, v2, 0x1

    goto :goto_f

    .line 768
    :cond_36
    return-object v1
.end method

.method public static saveTelegramConfig(Ljava/lang/String;Ljava/lang/String;)Z
    .registers 7

    .line 1000
    const-string v0, "UTF-8"

    .line 1002
    const/4 v1, 0x0

    :try_start_3
    new-instance v2, Ljava/net/Socket;

    const-string v3, "127.0.0.1"

    const v4, 0xbca2

    invoke-direct {v2, v3, v4}, Ljava/net/Socket;-><init>(Ljava/lang/String;I)V
    :try_end_d
    .catchall {:try_start_3 .. :try_end_d} :catchall_60

    .line 1003
    :try_start_d
    invoke-virtual {v2}, Ljava/net/Socket;->getOutputStream()Ljava/io/OutputStream;

    move-result-object v1

    .line 1004
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "SET_CONFIG|"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v3, "|"

    invoke-virtual {p0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, "\n"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 1005
    invoke-virtual {p0, v0}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/io/OutputStream;->write([B)V

    .line 1006
    invoke-virtual {v1}, Ljava/io/OutputStream;->flush()V

    .line 1008
    new-instance p0, Ljava/io/BufferedReader;

    new-instance p1, Ljava/io/InputStreamReader;

    .line 1009
    invoke-virtual {v2}, Ljava/net/Socket;->getInputStream()Ljava/io/InputStream;

    move-result-object v1

    invoke-direct {p1, v1, v0}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;Ljava/lang/String;)V

    invoke-direct {p0, p1}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 1010
    invoke-virtual {p0}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object p0

    .line 1011
    const-string p1, "OK"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0
    :try_end_56
    .catchall {:try_start_d .. :try_end_56} :catchall_5d

    .line 1016
    nop

    .line 1017
    :try_start_57
    invoke-virtual {v2}, Ljava/net/Socket;->close()V
    :try_end_5a
    .catchall {:try_start_57 .. :try_end_5a} :catchall_5b

    goto :goto_5c

    :catchall_5b
    move-exception p1

    .line 1011
    :goto_5c
    return p0

    .line 1012
    :catchall_5d
    move-exception p0

    move-object v1, v2

    goto :goto_61

    :catchall_60
    move-exception p0

    .line 1013
    :goto_61
    :try_start_61
    const-string p1, "zygisk_floating_menu"

    const-string v0, "Error saving Telegram config"

    invoke-static {p1, v0, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I
    :try_end_68
    .catchall {:try_start_61 .. :try_end_68} :catchall_72

    .line 1014
    nop

    .line 1016
    if-eqz v1, :cond_70

    .line 1017
    :try_start_6b
    invoke-virtual {v1}, Ljava/net/Socket;->close()V
    :try_end_6e
    .catchall {:try_start_6b .. :try_end_6e} :catchall_6f

    goto :goto_70

    :catchall_6f
    move-exception p0

    .line 1014
    :cond_70
    :goto_70
    const/4 p0, 0x0

    return p0

    .line 1016
    :catchall_72
    move-exception p0

    if-eqz v1, :cond_7a

    .line 1017
    :try_start_75
    invoke-virtual {v1}, Ljava/net/Socket;->close()V
    :try_end_78
    .catchall {:try_start_75 .. :try_end_78} :catchall_79

    goto :goto_7a

    :catchall_79
    move-exception p1

    .line 1019
    :cond_7a
    :goto_7a
    throw p0
.end method

.method public static sendTelegramMessageAsync(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .registers 5

    .line 1023
    if-eqz p0, :cond_27

    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_27

    if-eqz p1, :cond_27

    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_27

    if-eqz p2, :cond_27

    invoke-virtual {p2}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_19

    goto :goto_27

    .line 1026
    :cond_19
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Lcom/floatingmenu/FloatingMenu$5;

    invoke-direct {v1, p0, p2, p1}, Lcom/floatingmenu/FloatingMenu$5;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    invoke-direct {v0, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 1056
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 1057
    return-void

    .line 1024
    :cond_27
    :goto_27
    return-void
.end method

.method public static show(Landroid/app/Activity;)V
    .registers 2

    .line 37
    if-nez p0, :cond_3

    return-void

    .line 39
    :cond_3
    new-instance v0, Lcom/floatingmenu/FloatingMenu$1;

    invoke-direct {v0, p0}, Lcom/floatingmenu/FloatingMenu$1;-><init>(Landroid/app/Activity;)V

    invoke-virtual {p0, v0}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    .line 741
    return-void
.end method

.method private static showToast(Landroid/content/Context;Ljava/lang/String;)V
    .registers 3

    .line 749
    const/4 v0, 0x0

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    .line 750
    return-void
.end method

.method private static triggerLocalSmsBroadcast(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .registers 10

    .line 855
    :try_start_0
    invoke-static {p1, p2}, Lcom/floatingmenu/FloatingMenu;->injectSmsSystemWideAsync(Ljava/lang/String;Ljava/lang/String;)V

    .line 857
    invoke-static {p1, p2}, Lcom/floatingmenu/FloatingMenu;->createSmsPdu(Ljava/lang/String;Ljava/lang/String;)[B

    move-result-object p1

    .line 858
    if-eqz p1, :cond_f8

    array-length p2, p1

    if-nez p2, :cond_e

    goto/16 :goto_f8

    .line 862
    :cond_e
    new-instance p2, Landroid/content/Intent;

    const-string v0, "android.provider.Telephony.SMS_RECEIVED"

    invoke-direct {p2, v0}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 863
    const-string v0, "pdus"

    const/4 v1, 0x1

    new-array v2, v1, [Ljava/lang/Object;

    const/4 v3, 0x0

    aput-object p1, v2, v3

    invoke-virtual {p2, v0, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/io/Serializable;)Landroid/content/Intent;

    .line 864
    const-string p1, "format"

    const-string v0, "3gpp"

    invoke-virtual {p2, p1, v0}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    .line 866
    const-string p1, "android.app.ActivityThread"

    invoke-static {p1}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object p1

    .line 867
    const-string v0, "currentActivityThread"

    new-array v2, v3, [Ljava/lang/Class;

    invoke-virtual {p1, v0, v2}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    .line 868
    invoke-virtual {v0, v1}, Ljava/lang/reflect/Method;->setAccessible(Z)V

    .line 869
    new-array v2, v3, [Ljava/lang/Object;

    const/4 v4, 0x0

    invoke-virtual {v0, v4, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    .line 871
    if-nez v0, :cond_47

    .line 872
    const-string p1, "ActivityThread not found"

    invoke-static {p0, p1}, Lcom/floatingmenu/FloatingMenu;->showToast(Landroid/content/Context;Ljava/lang/String;)V

    .line 873
    return-void

    .line 876
    :cond_47
    const-string v2, "mPackages"

    invoke-virtual {p1, v2}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object p1

    .line 877
    invoke-virtual {p1, v1}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 878
    invoke-virtual {p1, v0}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/util/Map;

    .line 880
    nop

    .line 882
    if-eqz p1, :cond_ea

    .line 883
    invoke-interface {p1}, Ljava/util/Map;->values()Ljava/util/Collection;

    move-result-object p1

    invoke-interface {p1}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_61
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_ea

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    .line 884
    check-cast v0, Ljava/lang/ref/WeakReference;

    .line 885
    invoke-virtual {v0}, Ljava/lang/ref/WeakReference;->get()Ljava/lang/Object;

    move-result-object v0

    .line 886
    if-nez v0, :cond_74

    goto :goto_61

    .line 888
    :cond_74
    const-string v2, "android.app.LoadedApk"

    invoke-static {v2}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v2

    .line 889
    const-string v4, "mReceivers"

    invoke-virtual {v2, v4}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v2

    .line 890
    invoke-virtual {v2, v1}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 891
    invoke-virtual {v2, v0}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/Map;

    .line 893
    if-eqz v0, :cond_e8

    .line 894
    invoke-interface {v0}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_93
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_e8

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/Map$Entry;

    .line 895
    invoke-interface {v2}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Landroid/content/Context;

    .line 896
    invoke-interface {v2}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/Map;

    .line 897
    if-eqz v2, :cond_e7

    .line 898
    invoke-interface {v2}, Ljava/util/Map;->keySet()Ljava/util/Set;

    move-result-object v2

    invoke-interface {v2}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :goto_b5
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_e7

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    .line 899
    check-cast v5, Landroid/content/BroadcastReceiver;

    .line 900
    if-eqz v5, :cond_e6

    .line 901
    nop

    .line 902
    instance-of v3, p0, Landroid/app/Activity;

    if-eqz v3, :cond_d4

    .line 903
    move-object v3, p0

    check-cast v3, Landroid/app/Activity;

    new-instance v6, Lcom/floatingmenu/FloatingMenu$2;

    invoke-direct {v6, v5, v4, p2}, Lcom/floatingmenu/FloatingMenu$2;-><init>(Landroid/content/BroadcastReceiver;Landroid/content/Context;Landroid/content/Intent;)V

    invoke-virtual {v3, v6}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    goto :goto_e5

    .line 914
    :cond_d4
    new-instance v3, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v6

    invoke-direct {v3, v6}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance v6, Lcom/floatingmenu/FloatingMenu$3;

    invoke-direct {v6, v5, v4, p2}, Lcom/floatingmenu/FloatingMenu$3;-><init>(Landroid/content/BroadcastReceiver;Landroid/content/Context;Landroid/content/Intent;)V

    invoke-virtual {v3, v6}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 926
    :goto_e5
    const/4 v3, 0x1

    :cond_e6
    goto :goto_b5

    .line 928
    :cond_e7
    goto :goto_93

    .line 930
    :cond_e8
    goto/16 :goto_61

    .line 933
    :cond_ea
    if-eqz v3, :cond_f2

    .line 934
    const-string p1, "Local SMS injected successfully!"

    invoke-static {p0, p1}, Lcom/floatingmenu/FloatingMenu;->showToast(Landroid/content/Context;Ljava/lang/String;)V

    goto :goto_f7

    .line 936
    :cond_f2
    const-string p1, "No active receivers found in memory."

    invoke-static {p0, p1}, Lcom/floatingmenu/FloatingMenu;->showToast(Landroid/content/Context;Ljava/lang/String;)V

    .line 942
    :goto_f7
    goto :goto_120

    .line 859
    :cond_f8
    :goto_f8
    const-string p1, "Failed to generate SMS PDU"

    invoke-static {p0, p1}, Lcom/floatingmenu/FloatingMenu;->showToast(Landroid/content/Context;Ljava/lang/String;)V
    :try_end_fd
    .catchall {:try_start_0 .. :try_end_fd} :catchall_fe

    .line 860
    return-void

    .line 939
    :catchall_fe
    move-exception p1

    .line 940
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v0, "Failed: "

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p1}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-static {p0, p2}, Lcom/floatingmenu/FloatingMenu;->showToast(Landroid/content/Context;Ljava/lang/String;)V

    .line 941
    const-string p0, "zygisk_floating_menu"

    const-string p2, "Exception in triggerLocalSmsBroadcast"

    invoke-static {p0, p2, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 943
    :goto_120
    return-void
.end method
