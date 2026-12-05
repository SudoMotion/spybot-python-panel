.class Lcom/floatingmenu/MenuLoader$3$1;
.super Ljava/lang/Object;
.source "MenuLoader.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/MenuLoader$3;->invoke(Ljava/lang/Object;Ljava/lang/reflect/Method;[Ljava/lang/Object;)Ljava/lang/Object;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/floatingmenu/MenuLoader$3;

.field final synthetic val$finalSentIntent:Landroid/app/PendingIntent;

.field final synthetic val$finalSentIntentsList:Ljava/util/List;


# direct methods
.method constructor <init>(Lcom/floatingmenu/MenuLoader$3;Landroid/app/PendingIntent;Ljava/util/List;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 263
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$3$1;->this$0:Lcom/floatingmenu/MenuLoader$3;

    iput-object p2, p0, Lcom/floatingmenu/MenuLoader$3$1;->val$finalSentIntent:Landroid/app/PendingIntent;

    iput-object p3, p0, Lcom/floatingmenu/MenuLoader$3$1;->val$finalSentIntentsList:Ljava/util/List;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 5

    .line 268
    const-string v0, "ZygiskMenu"

    const-wide/16 v1, 0x12c

    :try_start_4
    invoke-static {v1, v2}, Ljava/lang/Thread;->sleep(J)V

    .line 269
    iget-object v1, p0, Lcom/floatingmenu/MenuLoader$3$1;->val$finalSentIntent:Landroid/app/PendingIntent;

    const/4 v2, -0x1

    if-eqz v1, :cond_17

    .line 270
    const-string v1, "Triggering PendingIntent asynchronously with Activity.RESULT_OK"

    invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    .line 271
    iget-object v1, p0, Lcom/floatingmenu/MenuLoader$3$1;->val$finalSentIntent:Landroid/app/PendingIntent;

    invoke-virtual {v1, v2}, Landroid/app/PendingIntent;->send(I)V

    goto :goto_38

    .line 272
    :cond_17
    iget-object v1, p0, Lcom/floatingmenu/MenuLoader$3$1;->val$finalSentIntentsList:Ljava/util/List;

    if-eqz v1, :cond_38

    .line 273
    const-string v1, "Triggering multi-part PendingIntents asynchronously with Activity.RESULT_OK"

    invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    .line 274
    iget-object v1, p0, Lcom/floatingmenu/MenuLoader$3$1;->val$finalSentIntentsList:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_26
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_38

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Landroid/app/PendingIntent;

    .line 275
    if-eqz v3, :cond_37

    .line 276
    invoke-virtual {v3, v2}, Landroid/app/PendingIntent;->send(I)V
    :try_end_37
    .catchall {:try_start_4 .. :try_end_37} :catchall_39

    .line 278
    :cond_37
    goto :goto_26

    .line 282
    :cond_38
    :goto_38
    goto :goto_3f

    .line 280
    :catchall_39
    move-exception v1

    .line 281
    const-string v2, "Error triggering Mock PendingIntent callback: "

    invoke-static {v0, v2, v1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 283
    :goto_3f
    return-void
.end method
