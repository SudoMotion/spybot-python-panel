.class Lcom/floatingmenu/FloatingMenu$4;
.super Ljava/lang/Object;
.source "FloatingMenu.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/FloatingMenu;->injectSmsSystemWideAsync(Ljava/lang/String;Ljava/lang/String;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$body:Ljava/lang/String;

.field final synthetic val$sender:Ljava/lang/String;


# direct methods
.method constructor <init>(Ljava/lang/String;Ljava/lang/String;)V
    .registers 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 946
    iput-object p1, p0, Lcom/floatingmenu/FloatingMenu$4;->val$sender:Ljava/lang/String;

    iput-object p2, p0, Lcom/floatingmenu/FloatingMenu$4;->val$body:Ljava/lang/String;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 6

    .line 949
    nop

    .line 952
    const/4 v0, 0x0

    :try_start_2
    new-instance v1, Ljava/net/Socket;

    const-string v2, "127.0.0.1"

    const v3, 0xbca2

    invoke-direct {v1, v2, v3}, Ljava/net/Socket;-><init>(Ljava/lang/String;I)V
    :try_end_c
    .catchall {:try_start_2 .. :try_end_c} :catchall_46

    .line 953
    :try_start_c
    invoke-virtual {v1}, Ljava/net/Socket;->getOutputStream()Ljava/io/OutputStream;

    move-result-object v0

    .line 956
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v3, p0, Lcom/floatingmenu/FloatingMenu$4;->val$sender:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v3, "|"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v3, p0, Lcom/floatingmenu/FloatingMenu$4;->val$body:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v3, "\n"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 957
    const-string v3, "UTF-8"

    invoke-virtual {v2, v3}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/io/OutputStream;->write([B)V

    .line 958
    invoke-virtual {v0}, Ljava/io/OutputStream;->flush()V
    :try_end_3d
    .catchall {:try_start_c .. :try_end_3d} :catchall_44

    .line 962
    nop

    .line 964
    :try_start_3e
    invoke-virtual {v1}, Ljava/net/Socket;->close()V
    :try_end_41
    .catch Ljava/lang/Exception; {:try_start_3e .. :try_end_41} :catch_42

    goto :goto_56

    .line 965
    :catch_42
    move-exception v0

    goto :goto_56

    .line 959
    :catchall_44
    move-exception v0

    goto :goto_4a

    :catchall_46
    move-exception v1

    move-object v4, v1

    move-object v1, v0

    move-object v0, v4

    .line 960
    :goto_4a
    :try_start_4a
    const-string v2, "zygisk_floating_menu"

    const-string v3, "Failed to connect to root SMS daemon on 127.0.0.1:48290"

    invoke-static {v2, v3, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I
    :try_end_51
    .catchall {:try_start_4a .. :try_end_51} :catchall_58

    .line 962
    if-eqz v1, :cond_57

    .line 964
    :try_start_53
    invoke-virtual {v1}, Ljava/net/Socket;->close()V
    :try_end_56
    .catch Ljava/lang/Exception; {:try_start_53 .. :try_end_56} :catch_42

    .line 965
    :goto_56
    nop

    .line 968
    :cond_57
    return-void

    .line 962
    :catchall_58
    move-exception v0

    if-eqz v1, :cond_61

    .line 964
    :try_start_5b
    invoke-virtual {v1}, Ljava/net/Socket;->close()V
    :try_end_5e
    .catch Ljava/lang/Exception; {:try_start_5b .. :try_end_5e} :catch_5f

    .line 965
    :goto_5e
    goto :goto_61

    :catch_5f
    move-exception v1

    goto :goto_5e

    .line 967
    :cond_61
    :goto_61
    goto :goto_63

    :goto_62
    throw v0

    :goto_63
    goto :goto_62
.end method
