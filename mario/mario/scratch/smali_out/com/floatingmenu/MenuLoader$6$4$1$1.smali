.class Lcom/floatingmenu/MenuLoader$6$4$1$1;
.super Ljava/lang/Object;
.source "MenuLoader.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/MenuLoader$6$4$1;->run()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$2:Lcom/floatingmenu/MenuLoader$6$4$1;


# direct methods
.method constructor <init>(Lcom/floatingmenu/MenuLoader$6$4$1;)V
    .registers 2

    .line 1014
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$4$1$1;->this$2:Lcom/floatingmenu/MenuLoader$6$4$1;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 4

    .line 1017
    iget-object v0, p0, Lcom/floatingmenu/MenuLoader$6$4$1$1;->this$2:Lcom/floatingmenu/MenuLoader$6$4$1;

    iget-object v0, v0, Lcom/floatingmenu/MenuLoader$6$4$1;->this$1:Lcom/floatingmenu/MenuLoader$6$4;

    iget-object v0, v0, Lcom/floatingmenu/MenuLoader$6$4;->val$card:Landroid/widget/LinearLayout;

    invoke-virtual {v0}, Landroid/widget/LinearLayout;->animate()Landroid/view/ViewPropertyAnimator;

    move-result-object v0

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/view/ViewPropertyAnimator;->translationX(F)Landroid/view/ViewPropertyAnimator;

    move-result-object v0

    const-wide/16 v1, 0x32

    invoke-virtual {v0, v1, v2}, Landroid/view/ViewPropertyAnimator;->setDuration(J)Landroid/view/ViewPropertyAnimator;

    move-result-object v0

    invoke-virtual {v0}, Landroid/view/ViewPropertyAnimator;->start()V

    .line 1018
    return-void
.end method
