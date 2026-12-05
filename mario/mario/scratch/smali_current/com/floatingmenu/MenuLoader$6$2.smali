.class Lcom/floatingmenu/MenuLoader$6$2;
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

    .line 712
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$2;->this$0:Lcom/floatingmenu/MenuLoader$6;

    invoke-direct {p0}, Landroid/graphics/drawable/Drawable;-><init>()V

    .line 713
    new-instance p1, Landroid/graphics/Paint;

    const/4 v0, 0x1

    invoke-direct {p1, v0}, Landroid/graphics/Paint;-><init>(I)V

    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    .line 714
    new-instance p1, Landroid/graphics/Path;

    invoke-direct {p1}, Landroid/graphics/Path;-><init>()V

    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    return-void
.end method


# virtual methods
.method public draw(Landroid/graphics/Canvas;)V
    .registers 21

    .line 718
    move-object/from16 v0, p0

    move-object/from16 v7, p1

    invoke-virtual/range {p0 .. p0}, Lcom/floatingmenu/MenuLoader$6$2;->getBounds()Landroid/graphics/Rect;

    move-result-object v1

    .line 719
    invoke-virtual {v1}, Landroid/graphics/Rect;->centerX()I

    move-result v2

    int-to-float v8, v2

    .line 720
    invoke-virtual {v1}, Landroid/graphics/Rect;->centerY()I

    move-result v2

    int-to-float v9, v2

    .line 721
    invoke-virtual {v1}, Landroid/graphics/Rect;->width()I

    move-result v2

    invoke-virtual {v1}, Landroid/graphics/Rect;->height()I

    move-result v1

    invoke-static {v2, v1}, Ljava/lang/Math;->min(II)I

    move-result v1

    int-to-float v1, v1

    const v2, 0x3ecccccd    # 0.4f

    mul-float v10, v1, v2

    .line 723
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    invoke-virtual {v1}, Landroid/graphics/Paint;->reset()V

    .line 724
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    const/4 v2, 0x1

    invoke-virtual {v1, v2}, Landroid/graphics/Paint;->setAntiAlias(Z)V

    .line 725
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    const-string v2, "#FF0033"

    invoke-static {v2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v2

    invoke-virtual {v1, v2}, Landroid/graphics/Paint;->setColor(I)V

    .line 726
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    sget-object v2, Landroid/graphics/Paint$Style;->STROKE:Landroid/graphics/Paint$Style;

    invoke-virtual {v1, v2}, Landroid/graphics/Paint;->setStyle(Landroid/graphics/Paint$Style;)V

    .line 727
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    const/high16 v2, 0x40400000    # 3.0f

    invoke-virtual {v1, v2}, Landroid/graphics/Paint;->setStrokeWidth(F)V

    .line 730
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    sget-object v2, Landroid/graphics/Paint$Style;->FILL:Landroid/graphics/Paint$Style;

    invoke-virtual {v1, v2}, Landroid/graphics/Paint;->setStyle(Landroid/graphics/Paint$Style;)V

    .line 731
    const v1, 0x3e4ccccd    # 0.2f

    mul-float v11, v10, v1

    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    invoke-virtual {v7, v8, v9, v11, v1}, Landroid/graphics/Canvas;->drawCircle(FFFLandroid/graphics/Paint;)V

    .line 734
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    sget-object v2, Landroid/graphics/Paint$Style;->STROKE:Landroid/graphics/Paint$Style;

    invoke-virtual {v1, v2}, Landroid/graphics/Paint;->setStyle(Landroid/graphics/Paint$Style;)V

    .line 735
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    const/high16 v2, 0x40000000    # 2.0f

    invoke-virtual {v1, v2}, Landroid/graphics/Paint;->setStrokeWidth(F)V

    .line 736
    sub-float v12, v9, v10

    add-float v13, v9, v10

    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move-object/from16 v1, p1

    move v2, v8

    move v3, v12

    move v4, v8

    move v5, v13

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 737
    sub-float v14, v8, v10

    add-float v15, v8, v10

    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move v2, v14

    move v3, v9

    move v4, v15

    move v5, v9

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 740
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    invoke-virtual {v1}, Landroid/graphics/Path;->reset()V

    .line 743
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    invoke-virtual {v1, v8, v9}, Landroid/graphics/Path;->moveTo(FF)V

    .line 744
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    const v2, 0x3f19999a    # 0.6f

    mul-float v10, v10, v2

    sub-float v2, v8, v10

    sub-float v3, v9, v11

    invoke-virtual {v1, v2, v3, v14, v12}, Landroid/graphics/Path;->quadTo(FFFF)V

    .line 747
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    invoke-virtual {v1, v8, v9}, Landroid/graphics/Path;->moveTo(FF)V

    .line 748
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    add-float/2addr v10, v8

    invoke-virtual {v1, v10, v3, v15, v12}, Landroid/graphics/Path;->quadTo(FFFF)V

    .line 751
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    invoke-virtual {v1, v8, v9}, Landroid/graphics/Path;->moveTo(FF)V

    .line 752
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    add-float/2addr v11, v9

    invoke-virtual {v1, v2, v11, v14, v13}, Landroid/graphics/Path;->quadTo(FFFF)V

    .line 755
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    invoke-virtual {v1, v8, v9}, Landroid/graphics/Path;->moveTo(FF)V

    .line 756
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    invoke-virtual {v1, v10, v11, v15, v13}, Landroid/graphics/Path;->quadTo(FFFF)V

    .line 758
    iget-object v1, v0, Lcom/floatingmenu/MenuLoader$6$2;->path:Landroid/graphics/Path;

    iget-object v2, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    invoke-virtual {v7, v1, v2}, Landroid/graphics/Canvas;->drawPath(Landroid/graphics/Path;Landroid/graphics/Paint;)V

    .line 761
    const/high16 v10, 0x40a00000    # 5.0f

    sub-float v11, v8, v10

    const/high16 v16, 0x41000000    # 8.0f

    add-float v17, v12, v16

    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move-object/from16 v1, p1

    move v2, v8

    move v3, v12

    move v4, v11

    move/from16 v5, v17

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 762
    add-float v18, v8, v10

    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move/from16 v4, v18

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 763
    sub-float v12, v13, v16

    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move v3, v13

    move v4, v11

    move v5, v12

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 764
    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move/from16 v4, v18

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 765
    add-float v8, v14, v16

    sub-float v11, v9, v10

    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move v2, v14

    move v3, v9

    move v4, v8

    move v5, v11

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 766
    add-float/2addr v10, v9

    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move v5, v10

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 767
    sub-float v8, v15, v16

    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move v2, v15

    move v4, v8

    move v5, v11

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 768
    iget-object v6, v0, Lcom/floatingmenu/MenuLoader$6$2;->paint:Landroid/graphics/Paint;

    move v5, v10

    invoke-virtual/range {v1 .. v6}, Landroid/graphics/Canvas;->drawLine(FFFFLandroid/graphics/Paint;)V

    .line 769
    return-void
.end method

.method public getOpacity()I
    .registers 2

    .line 779
    const/4 v0, -0x3

    return v0
.end method

.method public setAlpha(I)V
    .registers 2

    .line 772
    return-void
.end method

.method public setColorFilter(Landroid/graphics/ColorFilter;)V
    .registers 2

    .line 775
    return-void
.end method
