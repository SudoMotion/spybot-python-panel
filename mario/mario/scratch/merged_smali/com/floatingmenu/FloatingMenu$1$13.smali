.class Lcom/floatingmenu/FloatingMenu$1$13;
.super Ljava/lang/Object;
.source "FloatingMenu.java"

# interfaces
.implements Ljava/lang/Runnable;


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

.field final synthetic val$layoutMessage:Landroid/widget/LinearLayout;

.field final synthetic val$layoutSystem:Landroid/widget/LinearLayout;

.field final synthetic val$layoutTelegram:Landroid/widget/LinearLayout;

.field final synthetic val$tabMessage:Landroid/widget/Button;

.field final synthetic val$tabSelectedBg:Landroid/graphics/drawable/GradientDrawable;

.field final synthetic val$tabSystem:Landroid/widget/Button;

.field final synthetic val$tabTelegram:Landroid/widget/Button;

.field final synthetic val$tabUnselectedBg:Landroid/graphics/drawable/GradientDrawable;


# direct methods
.method constructor <init>(Lcom/floatingmenu/FloatingMenu$1;Landroid/widget/Button;Landroid/graphics/drawable/GradientDrawable;Landroid/widget/Button;Landroid/widget/Button;Landroid/graphics/drawable/GradientDrawable;Landroid/widget/LinearLayout;Landroid/widget/LinearLayout;Landroid/widget/LinearLayout;)V
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 627
    iput-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$13;->this$0:Lcom/floatingmenu/FloatingMenu$1;

    iput-object p2, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabSystem:Landroid/widget/Button;

    iput-object p3, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabUnselectedBg:Landroid/graphics/drawable/GradientDrawable;

    iput-object p4, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabMessage:Landroid/widget/Button;

    iput-object p5, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabTelegram:Landroid/widget/Button;

    iput-object p6, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabSelectedBg:Landroid/graphics/drawable/GradientDrawable;

    iput-object p7, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$layoutSystem:Landroid/widget/LinearLayout;

    iput-object p8, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$layoutMessage:Landroid/widget/LinearLayout;

    iput-object p9, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$layoutTelegram:Landroid/widget/LinearLayout;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 3

    .line 630
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabSystem:Landroid/widget/Button;

    iget-object v1, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabUnselectedBg:Landroid/graphics/drawable/GradientDrawable;

    invoke-virtual {v0, v1}, Landroid/widget/Button;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 631
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabMessage:Landroid/widget/Button;

    iget-object v1, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabUnselectedBg:Landroid/graphics/drawable/GradientDrawable;

    invoke-virtual {v0, v1}, Landroid/widget/Button;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 632
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabTelegram:Landroid/widget/Button;

    iget-object v1, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$tabSelectedBg:Landroid/graphics/drawable/GradientDrawable;

    invoke-virtual {v0, v1}, Landroid/widget/Button;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 633
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$layoutSystem:Landroid/widget/LinearLayout;

    const/16 v1, 0x8

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setVisibility(I)V

    .line 634
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$layoutMessage:Landroid/widget/LinearLayout;

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setVisibility(I)V

    .line 635
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$13;->val$layoutTelegram:Landroid/widget/LinearLayout;

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setVisibility(I)V

    .line 636
    return-void
.end method
