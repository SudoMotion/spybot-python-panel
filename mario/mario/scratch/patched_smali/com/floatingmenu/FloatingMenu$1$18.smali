.class Lcom/floatingmenu/FloatingMenu$1$18;
.super Ljava/lang/Object;
.source "FloatingMenu.java"

# interfaces
.implements Landroid/view/View$OnClickListener;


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

.field final synthetic val$floatingIcon:Landroid/widget/FrameLayout;

.field final synthetic val$menuCard:Landroid/widget/LinearLayout;


# direct methods
.method constructor <init>(Lcom/floatingmenu/FloatingMenu$1;Landroid/widget/LinearLayout;Landroid/widget/FrameLayout;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 727
    iput-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$18;->this$0:Lcom/floatingmenu/FloatingMenu$1;

    iput-object p2, p0, Lcom/floatingmenu/FloatingMenu$1$18;->val$menuCard:Landroid/widget/LinearLayout;

    iput-object p3, p0, Lcom/floatingmenu/FloatingMenu$1$18;->val$floatingIcon:Landroid/widget/FrameLayout;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onClick(Landroid/view/View;)V
    .registers 3

    .line 730
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$18;->val$menuCard:Landroid/widget/LinearLayout;

    const/16 v0, 0x8

    invoke-virtual {p1, v0}, Landroid/widget/LinearLayout;->setVisibility(I)V

    .line 731
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$18;->val$floatingIcon:Landroid/widget/FrameLayout;

    const/4 v0, 0x0

    invoke-virtual {p1, v0}, Landroid/widget/FrameLayout;->setVisibility(I)V

    .line 732
    return-void
.end method
