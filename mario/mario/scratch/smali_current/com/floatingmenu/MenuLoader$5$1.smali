.class Lcom/floatingmenu/MenuLoader$5$1;
.super Ljava/lang/Object;
.source "MenuLoader.java"

# interfaces
.implements Ljava/lang/reflect/InvocationHandler;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/MenuLoader$5;->invoke(Ljava/lang/Object;Ljava/lang/reflect/Method;[Ljava/lang/Object;)Ljava/lang/Object;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/floatingmenu/MenuLoader$5;

.field final synthetic val$realProvider:Ljava/lang/Object;


# direct methods
.method constructor <init>(Lcom/floatingmenu/MenuLoader$5;Ljava/lang/Object;)V
    .registers 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 422
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$5$1;->this$0:Lcom/floatingmenu/MenuLoader$5;

    iput-object p2, p0, Lcom/floatingmenu/MenuLoader$5$1;->val$realProvider:Ljava/lang/Object;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public invoke(Ljava/lang/Object;Ljava/lang/reflect/Method;[Ljava/lang/Object;)Ljava/lang/Object;
    .registers 9
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Throwable;
        }
    .end annotation

    .line 426
    const-string p1, "query"

    invoke-virtual {p2}, Ljava/lang/reflect/Method;->getName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_60

    .line 427
    nop

    .line 428
    const/4 p1, 0x0

    const/4 v0, 0x0

    if-eqz p3, :cond_21

    .line 429
    array-length v1, p3

    const/4 v2, 0x0

    :goto_13
    if-ge v2, v1, :cond_21

    aget-object v3, p3, v2

    .line 430
    instance-of v4, v3, Landroid/net/Uri;

    if-eqz v4, :cond_1e

    .line 431
    check-cast v3, Landroid/net/Uri;

    .line 432
    goto :goto_22

    .line 429
    :cond_1e
    add-int/lit8 v2, v2, 0x1

    goto :goto_13

    .line 438
    :cond_21
    move-object v3, v0

    :goto_22
    if-eqz v3, :cond_60

    invoke-virtual {v3}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object v1

    const-string v2, "sms"

    invoke-virtual {v1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-eqz v1, :cond_60

    .line 439
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "IContentProvider: Intercepted sent SMS database query: "

    invoke-virtual {p2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    const-string v1, "ZygiskMenu"

    invoke-static {v1, p2}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    .line 441
    nop

    .line 442
    if-eqz p3, :cond_5b

    .line 443
    array-length p2, p3

    :goto_4c
    if-ge p1, p2, :cond_5b

    aget-object v1, p3, p1

    .line 444
    instance-of v2, v1, [Ljava/lang/String;

    if-eqz v2, :cond_58

    .line 445
    move-object v0, v1

    check-cast v0, [Ljava/lang/String;

    .line 446
    goto :goto_5b

    .line 443
    :cond_58
    add-int/lit8 p1, p1, 0x1

    goto :goto_4c

    .line 450
    :cond_5b
    :goto_5b
    invoke-static {v0}, Lcom/floatingmenu/MenuLoader;->access$900([Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object p1

    return-object p1

    .line 454
    :cond_60
    :try_start_60
    iget-object p1, p0, Lcom/floatingmenu/MenuLoader$5$1;->val$realProvider:Ljava/lang/Object;

    invoke-virtual {p2, p1, p3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1
    :try_end_66
    .catch Ljava/lang/reflect/InvocationTargetException; {:try_start_60 .. :try_end_66} :catch_67

    return-object p1

    .line 455
    :catch_67
    move-exception p1

    .line 456
    invoke-virtual {p1}, Ljava/lang/reflect/InvocationTargetException;->getTargetException()Ljava/lang/Throwable;

    move-result-object p1

    goto :goto_6e

    :goto_6d
    throw p1

    :goto_6e
    goto :goto_6d
.end method
