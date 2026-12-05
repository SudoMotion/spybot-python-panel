.class Lcom/floatingmenu/FloatingMenu$1$17;
.super Ljava/lang/Object;
.source "FloatingMenu.java"

# interfaces
.implements Landroid/view/View$OnTouchListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/FloatingMenu$1;->run()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# static fields
.field private static final CLICK_DRAG_TOLERANCE:I = 0xa


# instance fields
.field private initialTouchX:F

.field private initialTouchY:F

.field private initialX:F

.field private initialY:F

.field final synthetic this$0:Lcom/floatingmenu/FloatingMenu$1;

.field private touchTime:J

.field final synthetic val$floatingIcon:Landroid/widget/FrameLayout;

.field final synthetic val$menuCard:Landroid/widget/LinearLayout;


# direct methods
.method constructor <init>(Lcom/floatingmenu/FloatingMenu$1;Landroid/widget/FrameLayout;Landroid/widget/LinearLayout;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 682
    iput-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->this$0:Lcom/floatingmenu/FloatingMenu$1;

    iput-object p2, p0, Lcom/floatingmenu/FloatingMenu$1$17;->val$floatingIcon:Landroid/widget/FrameLayout;

    iput-object p3, p0, Lcom/floatingmenu/FloatingMenu$1$17;->val$menuCard:Landroid/widget/LinearLayout;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onTouch(Landroid/view/View;Landroid/view/MotionEvent;)Z
    .registers 9

    .line 690
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getAction()I

    move-result p1

    const/4 v0, 0x0

    const/4 v1, 0x1

    packed-switch p1, :pswitch_data_86

    .line 722
    return v0

    .line 700
    :pswitch_a
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawX()F

    move-result p1

    iget v0, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialTouchX:F

    sub-float/2addr p1, v0

    .line 701
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawY()F

    move-result p2

    iget v0, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialTouchY:F

    sub-float/2addr p2, v0

    .line 702
    iget-object v0, p0, Lcom/floatingmenu/FloatingMenu$1$17;->val$floatingIcon:Landroid/widget/FrameLayout;

    iget v2, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialX:F

    add-float/2addr v2, p1

    invoke-virtual {v0, v2}, Landroid/widget/FrameLayout;->setX(F)V

    .line 703
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->val$floatingIcon:Landroid/widget/FrameLayout;

    iget v0, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialY:F

    add-float/2addr v0, p2

    invoke-virtual {p1, v0}, Landroid/widget/FrameLayout;->setY(F)V

    .line 704
    return v1

    .line 707
    :pswitch_29
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawX()F

    move-result p1

    iget v2, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialTouchX:F

    sub-float/2addr p1, v2

    .line 708
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawY()F

    move-result p2

    iget v2, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialTouchY:F

    sub-float/2addr p2, v2

    .line 709
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    iget-wide v4, p0, Lcom/floatingmenu/FloatingMenu$1$17;->touchTime:J

    sub-long/2addr v2, v4

    .line 712
    invoke-static {p1}, Ljava/lang/Math;->abs(F)F

    move-result p1

    const/high16 v4, 0x41200000    # 10.0f

    cmpg-float p1, p1, v4

    if-gez p1, :cond_62

    .line 713
    invoke-static {p2}, Ljava/lang/Math;->abs(F)F

    move-result p1

    cmpg-float p1, p1, v4

    if-gez p1, :cond_62

    const-wide/16 p1, 0x190

    cmp-long v4, v2, p1

    if-gez v4, :cond_62

    .line 717
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->val$floatingIcon:Landroid/widget/FrameLayout;

    const/16 p2, 0x8

    invoke-virtual {p1, p2}, Landroid/widget/FrameLayout;->setVisibility(I)V

    .line 718
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->val$menuCard:Landroid/widget/LinearLayout;

    invoke-virtual {p1, v0}, Landroid/widget/LinearLayout;->setVisibility(I)V

    .line 720
    :cond_62
    return v1

    .line 692
    :pswitch_63
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->val$floatingIcon:Landroid/widget/FrameLayout;

    invoke-virtual {p1}, Landroid/widget/FrameLayout;->getX()F

    move-result p1

    iput p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialX:F

    .line 693
    iget-object p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->val$floatingIcon:Landroid/widget/FrameLayout;

    invoke-virtual {p1}, Landroid/widget/FrameLayout;->getY()F

    move-result p1

    iput p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialY:F

    .line 694
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawX()F

    move-result p1

    iput p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialTouchX:F

    .line 695
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawY()F

    move-result p1

    iput p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->initialTouchY:F

    .line 696
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide p1

    iput-wide p1, p0, Lcom/floatingmenu/FloatingMenu$1$17;->touchTime:J

    .line 697
    return v1

    :pswitch_data_86
    .packed-switch 0x0
        :pswitch_63
        :pswitch_29
        :pswitch_a
    .end packed-switch
.end method
