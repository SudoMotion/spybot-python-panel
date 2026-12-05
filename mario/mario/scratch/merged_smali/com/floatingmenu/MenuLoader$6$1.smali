.class Lcom/floatingmenu/MenuLoader$6$1;
.super Landroid/graphics/drawable/Drawable;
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
.field private final paint:Landroid/graphics/Paint;

.field private final path:Landroid/graphics/Path;

.field final synthetic this$0:Lcom/floatingmenu/MenuLoader$6;


# direct methods
.method constructor <init>(Lcom/floatingmenu/MenuLoader$6;)V
    .registers 3

    .line 656
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$1;->this$0:Lcom/floatingmenu/MenuLoader$6;

    invoke-direct {p0}, Landroid/graphics/drawable/Drawable;-><init>()V

    .line 657
    new-instance p1, Landroid/graphics/Paint;

    const/4 v0, 0x1

    invoke-direct {p1, v0}, Landroid/graphics/Paint;-><init>(I)V

    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    .line 658
    new-instance p1, Landroid/graphics/Path;

    invoke-direct {p1}, Landroid/graphics/Path;-><init>()V

    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$1;->path:Landroid/graphics/Path;

    return-void
.end method


# virtual methods
.method public draw(Landroid/graphics/Canvas;)V
    .registers 15

    .line 662
    invoke-virtual {p0}, Lcom/floatingmenu/MenuLoader$6$1;->getBounds()Landroid/graphics/Rect;

    move-result-object v0

    .line 663
    invoke-virtual {v0}, Landroid/graphics/Rect;->centerX()I

    move-result v1

    int-to-float v1, v1

    .line 664
    invoke-virtual {v0}, Landroid/graphics/Rect;->centerY()I

    move-result v2

    int-to-float v2, v2

    .line 665
    invoke-virtual {v0}, Landroid/graphics/Rect;->width()I

    move-result v3

    int-to-float v3, v3

    const v4, 0x3f4ccccd    # 0.8f

    mul-float v3, v3, v4

    .line 666
    invoke-virtual {v0}, Landroid/graphics/Rect;->height()I

    move-result v0

    int-to-float v0, v0

    const v4, 0x3ee66666    # 0.45f

    mul-float v0, v0, v4

    .line 668
    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    invoke-virtual {v5}, Landroid/graphics/Paint;->reset()V

    .line 669
    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    const/4 v6, 0x1

    invoke-virtual {v5, v6}, Landroid/graphics/Paint;->setAntiAlias(Z)V

    .line 670
    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    const-string v6, "#FF0033"

    invoke-static {v6}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v6

    invoke-virtual {v5, v6}, Landroid/graphics/Paint;->setColor(I)V

    .line 671
    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    sget-object v6, Landroid/graphics/Paint$Style;->STROKE:Landroid/graphics/Paint$Style;

    invoke-virtual {v5, v6}, Landroid/graphics/Paint;->setStyle(Landroid/graphics/Paint$Style;)V

    .line 672
    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    const/high16 v6, 0x40400000    # 3.0f

    invoke-virtual {v5, v6}, Landroid/graphics/Paint;->setStrokeWidth(F)V

    .line 675
    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->path:Landroid/graphics/Path;

    invoke-virtual {v5}, Landroid/graphics/Path;->reset()V

    .line 676
    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->path:Landroid/graphics/Path;

    const/high16 v9, 0x40000000    # 2.0f

    div-float/2addr v3, v9

    sub-float v6, v1, v3

    invoke-virtual {v5, v6, v2}, Landroid/graphics/Path;->moveTo(FF)V

    .line 677
    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->path:Landroid/graphics/Path;

    sub-float v10, v2, v0

    add-float v11, v1, v3

    invoke-virtual {v5, v1, v10, v11, v2}, Landroid/graphics/Path;->quadTo(FFFF)V

    .line 678
    iget-object v3, p0, Lcom/floatingmenu/MenuLoader$6$1;->path:Landroid/graphics/Path;

    add-float v12, v2, v0

    invoke-virtual {v3, v1, v12, v6, v2}, Landroid/graphics/Path;->quadTo(FFFF)V

    .line 679
    iget-object v3, p0, Lcom/floatingmenu/MenuLoader$6$1;->path:Landroid/graphics/Path;

    iget-object v5, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    invoke-virtual {p1, v3, v5}, Landroid/graphics/Canvas;->drawPath(Landroid/graphics/Path;Landroid/graphics/Paint;)V

    .line 682
    iget-object v3, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    sget-object v5, Landroid/graphics/Paint$Style;->STROKE:Landroid/graphics/Paint$Style;

    invoke-virtual {v3, v5}, Landroid/graphics/Paint;->setStyle(Landroid/graphics/Paint$Style;)V

    .line 683
    iget-object v3, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    invoke-virtual {v3, v9}, Landroid/graphics/Paint;->setStrokeWidth(F)V

    .line 684
    mul-float v4, v4, v0

    iget-object v3, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    invoke-virtual {p1, v1, v2, v4, v3}, Landroid/graphics/Canvas;->drawCircle(FFFLandroid/graphics/Paint;)V

    .line 687
    iget-object v3, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    sget-object v4, Landroid/graphics/Paint$Style;->FILL:Landroid/graphics/Paint$Style;

    invoke-virtual {v3, v4}, Landroid/graphics/Paint;->setStyle(Landroid/graphics/Paint$Style;)V

    .line 688
    const v3, 0x3e4ccccd    # 0.2f

    mul-float v0, v0, v3

    iget-object v3, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    invoke-virtual {p1, v1, v2, v0, v3}, Landroid/graphics/Canvas;->drawCircle(FFFLandroid/graphics/Paint;)V

    .line 691
    iget-object v0, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    sget-object v3, Landroid/graphics/Paint$Style;->STROKE:Landroid/graphics/Paint$Style;

    invoke-virtual {v0, v3}, Landroid/graphics/Paint;->setStyle(Landroid/graphics/Paint$Style;)V

    .line 692
    iget-object v0, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    invoke-virtual {v0, v9}, Landroid/graphics/Paint;->setStrokeWidth(F)V

    .line 693
    const/high16 v0, 0x40800000    # 4.0f

    sub-float v4, v6, v0

    add-float/2addr v6, v9

    iget-object v8, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    move-object v3, p1

    move v5, v2

    move v7, v2

    invoke-virtual/range {v3 .. v8}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 694
    sub-float v4, v11, v9

    add-float v6, v11, v0

    iget-object v8, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    invoke-virtual/range {v3 .. v8}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 695
    sub-float v4, v10, v0

    add-float v6, v10, v9

    iget-object v7, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    move-object v2, p1

    move v3, v1

    move v5, v1

    invoke-virtual/range {v2 .. v7}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 696
    sub-float v4, v12, v9

    add-float v6, v12, v0

    iget-object v7, p0, Lcom/floatingmenu/MenuLoader$6$1;->paint:Landroid/graphics/Paint;

    invoke-virtual/range {v2 .. v7}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 697
    return-void
.end method

.method public getOpacity()I
    .registers 2

    .line 707
    const/4 v0, -0x3

    return v0
.end method

.method public setAlpha(I)V
    .registers 2

    .line 700
    return-void
.end method

.method public setColorFilter(Landroid/graphics/ColorFilter;)V
    .registers 2

    .line 703
    return-void
.end method
