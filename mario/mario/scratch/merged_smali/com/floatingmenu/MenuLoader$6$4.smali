.class Lcom/floatingmenu/MenuLoader$6$4;
.super Ljava/lang/Object;
.source "MenuLoader.java"

# interfaces
.implements Landroid/view/View$OnClickListener;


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

.field final synthetic val$card:Landroid/widget/LinearLayout;

.field final synthetic val$errorText:Landroid/widget/TextView;

.field final synthetic val$input:Landroid/widget/EditText;

.field final synthetic val$rootLayout:Landroid/widget/FrameLayout;

.field final synthetic val$wm:Landroid/view/WindowManager;


# direct methods
.method constructor <init>(Lcom/floatingmenu/MenuLoader$6;Landroid/widget/EditText;Landroid/view/WindowManager;Landroid/widget/FrameLayout;Landroid/widget/TextView;Landroid/widget/LinearLayout;)V
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 1000
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$4;->this$0:Lcom/floatingmenu/MenuLoader$6;

    iput-object p2, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$input:Landroid/widget/EditText;

    iput-object p3, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$wm:Landroid/view/WindowManager;

    iput-object p4, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$rootLayout:Landroid/widget/FrameLayout;

    iput-object p5, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$errorText:Landroid/widget/TextView;

    iput-object p6, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$card:Landroid/widget/LinearLayout;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onClick(Landroid/view/View;)V
    .registers 5

    .line 1003
    iget-object p1, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$input:Landroid/widget/EditText;

    invoke-virtual {p1}, Landroid/widget/EditText;->getText()Landroid/text/Editable;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/Object;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    .line 1004
    const-string v0, ""

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    const/4 v0, 0x0

    if-eqz p1, :cond_3e

    .line 1005
    iget-object p1, p0, Lcom/floatingmenu/MenuLoader$6$4;->this$0:Lcom/floatingmenu/MenuLoader$6;

    iget-object p1, p1, Lcom/floatingmenu/MenuLoader$6;->val$prefs:Landroid/content/SharedPreferences;

    invoke-interface {p1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    const-string v1, "is_licensed"

    const/4 v2, 0x1

    invoke-interface {p1, v1, v2}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 1006
    iget-object p1, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$wm:Landroid/view/WindowManager;

    iget-object v1, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$rootLayout:Landroid/widget/FrameLayout;

    invoke-interface {p1, v1}, Landroid/view/WindowManager;->removeView(Landroid/view/View;)V

    .line 1007
    iget-object p1, p0, Lcom/floatingmenu/MenuLoader$6$4;->this$0:Lcom/floatingmenu/MenuLoader$6;

    iget-object p1, p1, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const-string v1, "Welcome to My Domain!"

    invoke-static {p1, v1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    goto :goto_61

    .line 1009
    :cond_3e
    iget-object p1, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$errorText:Landroid/widget/TextView;

    invoke-virtual {p1, v0}, Landroid/widget/TextView;->setVisibility(I)V

    .line 1011
    iget-object p1, p0, Lcom/floatingmenu/MenuLoader$6$4;->val$card:Landroid/widget/LinearLayout;

    invoke-virtual {p1}, Landroid/widget/LinearLayout;->animate()Landroid/view/ViewPropertyAnimator;

    move-result-object p1

    const/high16 v0, 0x41a00000    # 20.0f

    invoke-virtual {p1, v0}, Landroid/view/ViewPropertyAnimator;->translationX(F)Landroid/view/ViewPropertyAnimator;

    move-result-object p1

    const-wide/16 v0, 0x32

    invoke-virtual {p1, v0, v1}, Landroid/view/ViewPropertyAnimator;->setDuration(J)Landroid/view/ViewPropertyAnimator;

    move-result-object p1

    new-instance v0, Lcom/floatingmenu/MenuLoader$6$4$1;

    invoke-direct {v0, p0}, Lcom/floatingmenu/MenuLoader$6$4$1;-><init>(Lcom/floatingmenu/MenuLoader$6$4;)V

    invoke-virtual {p1, v0}, Landroid/view/ViewPropertyAnimator;->withEndAction(Ljava/lang/Runnable;)Landroid/view/ViewPropertyAnimator;

    move-result-object p1

    .line 1021
    invoke-virtual {p1}, Landroid/view/ViewPropertyAnimator;->start()V

    .line 1023
    :goto_61
    return-void
.end method
