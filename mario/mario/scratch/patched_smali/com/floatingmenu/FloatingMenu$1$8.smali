.class Lcom/floatingmenu/FloatingMenu$1$8;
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


# direct methods
.method constructor <init>(Lcom/floatingmenu/FloatingMenu$1;)V
    .registers 2

    .line 464
    iput-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$8;->this$0:Lcom/floatingmenu/FloatingMenu$1;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onCheckedChanged(Landroid/widget/CompoundButton;Z)V
    .registers 5

    .line 467
    sput-boolean p2, Lcom/floatingmenu/FloatingMenu;->sHookOutgoing:Z

    .line 468
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$8;->this$0:Lcom/floatingmenu/FloatingMenu$1;

    iget-object p1, p1, Lcom/floatingmenu/FloatingMenu$1;->val$activity:Landroid/app/Activity;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "Hook Outgoing SMS: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    if-eqz p2, :cond_16

    const-string p2, "ON"

    goto :goto_18

    :cond_16
    const-string p2, "OFF"

    :goto_18
    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-static {p1, p2}, Lcom/floatingmenu/FloatingMenu;->access$200(Landroid/content/Context;Ljava/lang/String;)V

    .line 469
    return-void
.end method
