.class Lcom/floatingmenu/MenuLoader$5;
.super Ljava/lang/Object;
.source "MenuLoader.java"

# interfaces
.implements Ljava/lang/reflect/InvocationHandler;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/MenuLoader;->createIActivityManagerProxy(Landroid/os/IBinder;)Ljava/lang/Object;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$finalRealAm:Ljava/lang/Object;


# direct methods
.method constructor <init>(Ljava/lang/Object;)V
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 402
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$5;->val$finalRealAm:Ljava/lang/Object;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public invoke(Ljava/lang/Object;Ljava/lang/reflect/Method;[Ljava/lang/Object;)Ljava/lang/Object;
    .registers 10
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Throwable;
        }
    .end annotation

    .line 405
    const-string p1, "ZygiskMenu"

    invoke-virtual {p2}, Ljava/lang/reflect/Method;->getName()Ljava/lang/String;

    move-result-object v0

    .line 408
    const-string v1, "getContentProvider"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_5e

    .line 409
    iget-object v0, p0, Lcom/floatingmenu/MenuLoader$5;->val$finalRealAm:Ljava/lang/Object;

    invoke-virtual {p2, v0, p3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p2

    .line 410
    if-eqz p2, :cond_5d

    sget-boolean p3, Lcom/floatingmenu/FloatingMenu;->sHookOutgoing:Z

    if-eqz p3, :cond_5d

    .line 412
    :try_start_1a
    const-string p3, "android.app.ContentProviderHolder"

    invoke-static {p3}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object p3

    .line 413
    const-string v0, "provider"

    invoke-virtual {p3, v0}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object p3

    .line 414
    const/4 v0, 0x1

    invoke-virtual {p3, v0}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 415
    invoke-virtual {p3, p2}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    .line 417
    if-eqz v1, :cond_56

    .line 418
    const-string v2, "android.content.IContentProvider"

    invoke-static {v2}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v2

    .line 419
    nop

    .line 420
    invoke-virtual {v2}, Ljava/lang/Class;->getClassLoader()Ljava/lang/ClassLoader;

    move-result-object v3

    const/4 v4, 0x2

    new-array v4, v4, [Ljava/lang/Class;

    const/4 v5, 0x0

    aput-object v2, v4, v5

    const-class v2, Landroid/os/IInterface;

    aput-object v2, v4, v0

    new-instance v0, Lcom/floatingmenu/MenuLoader$5$1;

    invoke-direct {v0, p0, v1}, Lcom/floatingmenu/MenuLoader$5$1;-><init>(Lcom/floatingmenu/MenuLoader$5;Ljava/lang/Object;)V

    .line 419
    invoke-static {v3, v4, v0}, Ljava/lang/reflect/Proxy;->newProxyInstance(Ljava/lang/ClassLoader;[Ljava/lang/Class;Ljava/lang/reflect/InvocationHandler;)Ljava/lang/Object;

    move-result-object v0

    .line 461
    invoke-virtual {p3, p2, v0}, Ljava/lang/reflect/Field;->set(Ljava/lang/Object;Ljava/lang/Object;)V

    .line 462
    const-string p3, "Successfully wrapped IContentProvider inside ContentProviderHolder."

    invoke-static {p1, p3}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_56
    .catchall {:try_start_1a .. :try_end_56} :catchall_57

    .line 466
    :cond_56
    goto :goto_5d

    .line 464
    :catchall_57
    move-exception p3

    .line 465
    const-string v0, "Error proxying IContentProvider client: "

    invoke-static {p1, v0, p3}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 468
    :cond_5d
    :goto_5d
    return-object p2

    .line 472
    :cond_5e
    :try_start_5e
    iget-object p1, p0, Lcom/floatingmenu/MenuLoader$5;->val$finalRealAm:Ljava/lang/Object;

    invoke-virtual {p2, p1, p3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1
    :try_end_64
    .catch Ljava/lang/reflect/InvocationTargetException; {:try_start_5e .. :try_end_64} :catch_65

    return-object p1

    .line 473
    :catch_65
    move-exception p1

    .line 474
    invoke-virtual {p1}, Ljava/lang/reflect/InvocationTargetException;->getTargetException()Ljava/lang/Throwable;

    move-result-object p1

    throw p1
.end method
