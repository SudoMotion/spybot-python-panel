.class Lcom/floatingmenu/FloatingBridgeHelper$1;
.super Ljava/lang/Object;
.source "FloatingBridgeHelper.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/FloatingBridgeHelper;->connectAndVerify(Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$activity:Landroid/app/Activity;

.field final synthetic val$chatId:Ljava/lang/String;

.field final synthetic val$token:Ljava/lang/String;


# direct methods
.method constructor <init>(Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 87
    iput-object p1, p0, Lcom/floatingmenu/FloatingBridgeHelper$1;->val$token:Ljava/lang/String;

    iput-object p2, p0, Lcom/floatingmenu/FloatingBridgeHelper$1;->val$chatId:Ljava/lang/String;

    iput-object p3, p0, Lcom/floatingmenu/FloatingBridgeHelper$1;->val$activity:Landroid/app/Activity;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 7

    .line 90
    const-string v0, "UTF-8"

    iget-object v1, p0, Lcom/floatingmenu/FloatingBridgeHelper$1;->val$token:Ljava/lang/String;

    iget-object v2, p0, Lcom/floatingmenu/FloatingBridgeHelper$1;->val$chatId:Ljava/lang/String;

    invoke-static {v1, v2}, Lcom/floatingmenu/FloatingBridgeHelper;->saveConfig(Ljava/lang/String;Ljava/lang/String;)Z

    .line 92
    nop

    .line 95
    const/4 v1, 0x0

    :try_start_b
    new-instance v2, Ljava/net/URL;

    iget-object v3, p0, Lcom/floatingmenu/FloatingBridgeHelper$1;->val$token:Ljava/lang/String;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "https://api.telegram.org/bot"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, "/sendMessage"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-direct {v2, v3}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    .line 96
    invoke-virtual {v2}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object v2

    check-cast v2, Ljava/net/HttpURLConnection;
    :try_end_31
    .catch Ljava/lang/SecurityException; {:try_start_b .. :try_end_31} :catch_15c
    .catch Ljava/net/SocketTimeoutException; {:try_start_b .. :try_end_31} :catch_153
    .catch Ljava/io/IOException; {:try_start_b .. :try_end_31} :catch_12f
    .catchall {:try_start_b .. :try_end_31} :catchall_111

    .line 97
    :try_start_31
    const-string v1, "POST"

    invoke-virtual {v2, v1}, Ljava/net/HttpURLConnection;->setRequestMethod(Ljava/lang/String;)V

    .line 98
    const/4 v1, 0x1

    invoke-virtual {v2, v1}, Ljava/net/HttpURLConnection;->setDoOutput(Z)V

    .line 99
    const/16 v1, 0x2710

    invoke-virtual {v2, v1}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    .line 100
    invoke-virtual {v2, v1}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    .line 101
    const-string v1, "Content-Type"

    const-string v3, "application/json; charset=UTF-8"

    invoke-virtual {v2, v1, v3}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 103
    sget-object v1, Landroid/os/Build;->MODEL:Ljava/lang/String;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "\ud83d\udcf1 <b>MARIO CORE Alert Bridge Connected!</b>\nDevice: "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v3, "\nStatus: Online & Verified"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    .line 104
    iget-object v3, p0, Lcom/floatingmenu/FloatingBridgeHelper$1;->val$chatId:Ljava/lang/String;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "{\"chat_id\":\""

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, "\",\"text\":\""

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v3, "\",\"parse_mode\":\"HTML\"}"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    .line 106
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->getOutputStream()Ljava/io/OutputStream;

    move-result-object v3

    .line 107
    invoke-virtual {v1, v0}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object v1

    invoke-virtual {v3, v1}, Ljava/io/OutputStream;->write([B)V

    .line 108
    invoke-virtual {v3}, Ljava/io/OutputStream;->flush()V

    .line 109
    invoke-virtual {v3}, Ljava/io/OutputStream;->close()V

    .line 111
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result v1

    .line 112
    const/16 v3, 0xc8

    if-ne v1, v3, :cond_d4

    .line 113
    new-instance v1, Ljava/io/BufferedReader;

    new-instance v3, Ljava/io/InputStreamReader;

    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v4

    invoke-direct {v3, v4, v0}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;Ljava/lang/String;)V

    invoke-direct {v1, v3}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 114
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    .line 116
    :goto_b5
    invoke-virtual {v1}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v3

    if-eqz v3, :cond_bf

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_b5

    .line 117
    :cond_bf
    invoke-virtual {v1}, Ljava/io/BufferedReader;->close()V

    .line 118
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v1, "\"ok\":true"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_d1

    .line 119
    const-string v0, "Connected Successfully! Test message delivered."

    goto :goto_d3

    .line 121
    :cond_d1
    const-string v0, "Connection Failed: Telegram returned non-ok response."

    .line 123
    :goto_d3
    goto :goto_fc

    :cond_d4
    const/16 v0, 0x191

    if-ne v1, v0, :cond_db

    .line 124
    const-string v0, "Connection Failed: 401 Unauthorized (Invalid Bot Token)"

    goto :goto_fc

    .line 125
    :cond_db
    const/16 v0, 0x190

    if-ne v1, v0, :cond_e2

    .line 126
    const-string v0, "Connection Failed: 400 Bad Request (Invalid Destination ID)"

    goto :goto_fc

    .line 127
    :cond_e2
    const/16 v0, 0x193

    if-ne v1, v0, :cond_e9

    .line 128
    const-string v0, "Connection Failed: 403 Forbidden (Bot blocked or not in channel)"

    goto :goto_fc

    .line 130
    :cond_e9
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "Connection Failed: HTTP "

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0
    :try_end_fc
    .catch Ljava/lang/SecurityException; {:try_start_31 .. :try_end_fc} :catch_10e
    .catch Ljava/net/SocketTimeoutException; {:try_start_31 .. :try_end_fc} :catch_10b
    .catch Ljava/io/IOException; {:try_start_31 .. :try_end_fc} :catch_108
    .catchall {:try_start_31 .. :try_end_fc} :catchall_105

    .line 141
    :goto_fc
    if-eqz v2, :cond_164

    .line 142
    :try_start_fe
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_101
    .catchall {:try_start_fe .. :try_end_101} :catchall_103

    goto/16 :goto_164

    :catchall_103
    move-exception v1

    goto :goto_164

    .line 138
    :catchall_105
    move-exception v0

    move-object v1, v2

    goto :goto_112

    .line 136
    :catch_108
    move-exception v0

    move-object v1, v2

    goto :goto_130

    .line 134
    :catch_10b
    move-exception v0

    move-object v1, v2

    goto :goto_154

    .line 132
    :catch_10e
    move-exception v0

    move-object v1, v2

    goto :goto_15d

    .line 138
    :catchall_111
    move-exception v0

    .line 139
    :goto_112
    :try_start_112
    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "Connection Failed: "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0
    :try_end_129
    .catchall {:try_start_112 .. :try_end_129} :catchall_170

    .line 141
    if-eqz v1, :cond_164

    .line 142
    :try_start_12b
    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_12e
    .catchall {:try_start_12b .. :try_end_12e} :catchall_103

    goto :goto_164

    .line 136
    :catch_12f
    move-exception v0

    .line 137
    :goto_130
    :try_start_130
    invoke-virtual {v0}, Ljava/io/IOException;->getMessage()Ljava/lang/String;

    move-result-object v0

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "Connection Failed: Network unreachable or error ("

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, ")"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0
    :try_end_14d
    .catchall {:try_start_130 .. :try_end_14d} :catchall_170

    .line 141
    if-eqz v1, :cond_164

    .line 142
    :try_start_14f
    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_152
    .catchall {:try_start_14f .. :try_end_152} :catchall_103

    goto :goto_164

    .line 134
    :catch_153
    move-exception v0

    .line 135
    :goto_154
    :try_start_154
    const-string v0, "Connection Failed: Telegram connection timed out."
    :try_end_156
    .catchall {:try_start_154 .. :try_end_156} :catchall_170

    .line 141
    if-eqz v1, :cond_164

    .line 142
    :try_start_158
    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_15b
    .catchall {:try_start_158 .. :try_end_15b} :catchall_103

    goto :goto_164

    .line 132
    :catch_15c
    move-exception v0

    .line 133
    :goto_15d
    :try_start_15d
    const-string v0, "Connection Failed: Current app lacks Internet permission. Open Google Messages & tap Connect."
    :try_end_15f
    .catchall {:try_start_15d .. :try_end_15f} :catchall_170

    .line 141
    if-eqz v1, :cond_164

    .line 142
    :try_start_161
    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_164
    .catchall {:try_start_161 .. :try_end_164} :catchall_103

    .line 146
    :cond_164
    :goto_164
    nop

    .line 147
    iget-object v1, p0, Lcom/floatingmenu/FloatingBridgeHelper$1;->val$activity:Landroid/app/Activity;

    new-instance v2, Lcom/floatingmenu/FloatingBridgeHelper$1$1;

    invoke-direct {v2, p0, v0}, Lcom/floatingmenu/FloatingBridgeHelper$1$1;-><init>(Lcom/floatingmenu/FloatingBridgeHelper$1;Ljava/lang/String;)V

    invoke-virtual {v1, v2}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    .line 153
    return-void

    .line 141
    :catchall_170
    move-exception v0

    if-eqz v1, :cond_178

    .line 142
    :try_start_173
    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_176
    .catchall {:try_start_173 .. :try_end_176} :catchall_177

    goto :goto_178

    :catchall_177
    move-exception v1

    .line 144
    :cond_178
    :goto_178
    goto :goto_17a

    :goto_179
    throw v0

    :goto_17a
    goto :goto_179
.end method
