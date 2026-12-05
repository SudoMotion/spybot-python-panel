.class Lcom/floatingmenu/MenuLoader$6$3;
.super Landroid/widget/FrameLayout;
.source "MenuLoader.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/MenuLoader$6;->run()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/floatingmenu/MenuLoader$6;


# direct methods
.method constructor <init>(Lcom/floatingmenu/MenuLoader$6;Landroid/content/Context;)V
    .registers 3

    .line 784
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$3;->this$0:Lcom/floatingmenu/MenuLoader$6;

    invoke-direct {p0, p2}, Landroid/widget/FrameLayout;-><init>(Landroid/content/Context;)V

    return-void
.end method


# virtual methods
.method public dispatchKeyEvent(Landroid/view/KeyEvent;)Z
    .registers 4

    .line 787
    invoke-virtual {p1}, Landroid/view/KeyEvent;->getKeyCode()I

    move-result v0

    const/4 v1, 0x4

    if-ne v0, v1, :cond_9

    .line 788
    const/4 p1, 0x1

    return p1

    .line 790
    :cond_9
    invoke-super {p0, p1}, Landroid/widget/FrameLayout;->dispatchKeyEvent(Landroid/view/KeyEvent;)Z

    move-result p1

    return p1
.end method
