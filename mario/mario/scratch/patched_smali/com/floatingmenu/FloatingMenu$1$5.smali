.class Lcom/floatingmenu/FloatingMenu$1$5;
.super Ljava/lang/Object;
.source "FloatingMenu.java"

# interfaces
.implements Landroid/text/TextWatcher;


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

    .line 403
    iput-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$5;->this$0:Lcom/floatingmenu/FloatingMenu$1;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public afterTextChanged(Landroid/text/Editable;)V
    .registers 2

    .line 406
    invoke-virtual {p1}, Ljava/lang/Object;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/floatingmenu/FloatingMenu;->access$502(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method public beforeTextChanged(Ljava/lang/CharSequence;III)V
    .registers 5

    .line 404
    return-void
.end method

.method public onTextChanged(Ljava/lang/CharSequence;III)V
    .registers 5

    .line 405
    return-void
.end method
