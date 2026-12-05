.class Lcom/floatingmenu/FloatingMenu$1$7;
.super Ljava/lang/Object;
.source "FloatingMenu.java"

# interfaces
.implements Landroid/widget/CompoundButton$OnCheckedChangeListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/FloatingMenu$1;->run()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/floatingmenu/FloatingMenu$1;

.field final synthetic val$bodyLabel:Landroid/widget/TextView;

.field final synthetic val$injectBtn:Landroid/widget/Button;

.field final synthetic val$inputBody:Landroid/widget/EditText;

.field final synthetic val$inputSender:Landroid/widget/EditText;

.field final synthetic val$msgDivider:Landroid/view/View;

.field final synthetic val$senderLabel:Landroid/widget/TextView;


# direct methods
.method constructor <init>(Lcom/floatingmenu/FloatingMenu$1;Landroid/view/View;Landroid/widget/TextView;Landroid/widget/EditText;Landroid/widget/TextView;Landroid/widget/EditText;Landroid/widget/Button;)V
    .registers 8
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 449
    iput-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$7;->this$0:Lcom/floatingmenu/FloatingMenu$1;

    iput-object p2, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$msgDivider:Landroid/view/View;

    iput-object p3, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$senderLabel:Landroid/widget/TextView;

    iput-object p4, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$inputSender:Landroid/widget/EditText;

    iput-object p5, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$bodyLabel:Landroid/widget/TextView;

    iput-object p6, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$inputBody:Landroid/widget/EditText;

    iput-object p7, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$injectBtn:Landroid/widget/Button;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onCheckedChanged(Landroid/widget/CompoundButton;Z)V
    .registers 5

    .line 452
    sput-boolean p2, Lcom/floatingmenu/FloatingMenu;->sHookIncoming:Z

    .line 453
    if-eqz p2, :cond_6

    const/4 p1, 0x0

    goto :goto_8

    :cond_6
    const/16 p1, 0x8

    .line 454
    :goto_8
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$msgDivider:Landroid/view/View;

    invoke-virtual {v0, p1}, Landroid/view/View;->setVisibility(I)V

    .line 455
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$senderLabel:Landroid/widget/TextView;

    invoke-virtual {v0, p1}, Landroid/widget/TextView;->setVisibility(I)V

    .line 456
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$inputSender:Landroid/widget/EditText;

    invoke-virtual {v0, p1}, Landroid/widget/EditText;->setVisibility(I)V

    .line 457
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$bodyLabel:Landroid/widget/TextView;

    invoke-virtual {v0, p1}, Landroid/widget/TextView;->setVisibility(I)V

    .line 458
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$inputBody:Landroid/widget/EditText;

    invoke-virtual {v0, p1}, Landroid/widget/EditText;->setVisibility(I)V

    .line 459
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$7;->val$injectBtn:Landroid/widget/Button;

    invoke-virtual {v0, p1}, Landroid/widget/Button;->setVisibility(I)V

    .line 460
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$7;->this$0:Lcom/floatingmenu/FloatingMenu$1;

    iget-object p1, p1, Lcom/floatingmenu/FloatingMenu$1;->val$activity:Landroid/app/Activity;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Hook Incoming SMS: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    if-eqz p2, :cond_3a

    const-string p2, "ON"

    goto :goto_3c

    :cond_3a
    const-string p2, "OFF"

    :goto_3c
    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-static {p1, p2}, Lcom/floatingmenu/FloatingMenu;->access$200(Landroid/content/Context;Ljava/lang/String;)V

    .line 461
    return-void
.end method
