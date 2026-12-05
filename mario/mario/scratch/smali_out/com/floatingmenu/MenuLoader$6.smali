.class Lcom/floatingmenu/MenuLoader$6;
.super Ljava/lang/Object;
.source "MenuLoader.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/floatingmenu/MenuLoader;->showLicenseOverlay(Landroid/app/Application;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$app:Landroid/app/Application;

.field final synthetic val$prefs:Landroid/content/SharedPreferences;


# direct methods
.method constructor <init>(Landroid/app/Application;Landroid/content/SharedPreferences;)V
    .registers 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 648
    iput-object p1, p0, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    iput-object p2, p0, Lcom/floatingmenu/MenuLoader$6;->val$prefs:Landroid/content/SharedPreferences;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 21

    .line 652
    move-object/from16 v8, p0

    const-string v9, "ZygiskMenu"

    const-string v1, "serif"

    const-string v2, "#FF0033"

    :try_start_8
    iget-object v0, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const-string v3, "window"

    invoke-virtual {v0, v3}, Landroid/app/Application;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    move-object v10, v0

    check-cast v10, Landroid/view/WindowManager;

    .line 653
    if-nez v10, :cond_16

    return-void

    .line 656
    :cond_16
    new-instance v3, Lcom/floatingmenu/MenuLoader$6$1;

    invoke-direct {v3, v8}, Lcom/floatingmenu/MenuLoader$6$1;-><init>(Lcom/floatingmenu/MenuLoader$6;)V

    .line 712
    new-instance v4, Lcom/floatingmenu/MenuLoader$6$2;

    invoke-direct {v4, v8}, Lcom/floatingmenu/MenuLoader$6$2;-><init>(Lcom/floatingmenu/MenuLoader$6;)V

    .line 784
    new-instance v11, Lcom/floatingmenu/MenuLoader$6$3;

    iget-object v0, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v11, v8, v0}, Lcom/floatingmenu/MenuLoader$6$3;-><init>(Lcom/floatingmenu/MenuLoader$6;Landroid/content/Context;)V

    .line 795
    new-instance v5, Landroid/widget/ImageView;

    iget-object v0, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v5, v0}, Landroid/widget/ImageView;-><init>(Landroid/content/Context;)V

    .line 796
    sget-object v0, Landroid/widget/ImageView$ScaleType;->CENTER_CROP:Landroid/widget/ImageView$ScaleType;

    invoke-virtual {v5, v0}, Landroid/widget/ImageView;->setScaleType(Landroid/widget/ImageView$ScaleType;)V
    :try_end_33
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_33} :catch_39a

    .line 799
    const/4 v6, 0x0

    :try_start_34
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    .line 800
    sget-object v7, Lcom/floatingmenu/BgData;->PARTS:[Ljava/lang/String;

    array-length v12, v7

    const/4 v13, 0x0

    :goto_3d
    if-ge v13, v12, :cond_47

    aget-object v14, v7, v13

    .line 801
    invoke-virtual {v0, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 800
    add-int/lit8 v13, v13, 0x1

    goto :goto_3d

    .line 803
    :cond_47
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0, v6}, Landroid/util/Base64;->decode(Ljava/lang/String;I)[B

    move-result-object v0

    .line 804
    array-length v7, v0

    invoke-static {v0, v6, v7}, Landroid/graphics/BitmapFactory;->decodeByteArray([BII)Landroid/graphics/Bitmap;

    move-result-object v0

    .line 805
    invoke-virtual {v5, v0}, Landroid/widget/ImageView;->setImageBitmap(Landroid/graphics/Bitmap;)V
    :try_end_57
    .catch Ljava/lang/Exception; {:try_start_34 .. :try_end_57} :catch_58

    .line 809
    goto :goto_63

    .line 806
    :catch_58
    move-exception v0

    .line 807
    :try_start_59
    const-string v7, "Error decoding background image: "

    invoke-static {v9, v7, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 808
    const/high16 v0, -0x1000000

    invoke-virtual {v5, v0}, Landroid/widget/ImageView;->setBackgroundColor(I)V

    .line 810
    :goto_63
    new-instance v0, Landroid/widget/FrameLayout$LayoutParams;

    const/4 v7, -0x1

    invoke-direct {v0, v7, v7}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    invoke-virtual {v11, v5, v0}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 816
    new-instance v0, Landroid/widget/ScrollView;

    iget-object v5, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v0, v5}, Landroid/widget/ScrollView;-><init>(Landroid/content/Context;)V

    .line 817
    const/4 v5, 0x1

    invoke-virtual {v0, v5}, Landroid/widget/ScrollView;->setFillViewport(Z)V

    .line 818
    invoke-virtual {v0, v6}, Landroid/widget/ScrollView;->setVerticalScrollBarEnabled(Z)V

    .line 819
    new-instance v12, Landroid/widget/FrameLayout$LayoutParams;

    invoke-direct {v12, v7, v7}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    invoke-virtual {v11, v0, v12}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 825
    new-instance v12, Landroid/widget/RelativeLayout;

    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v12, v13}, Landroid/widget/RelativeLayout;-><init>(Landroid/content/Context;)V

    .line 826
    new-instance v13, Landroid/widget/FrameLayout$LayoutParams;

    invoke-direct {v13, v7, v7}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    invoke-virtual {v0, v12, v13}, Landroid/widget/ScrollView;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 832
    new-instance v0, Landroid/widget/LinearLayout;

    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v0, v13}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    .line 833
    invoke-virtual {v0, v5}, Landroid/widget/LinearLayout;->setOrientation(I)V

    .line 834
    invoke-virtual {v0, v5}, Landroid/widget/LinearLayout;->setGravity(I)V

    .line 837
    new-instance v13, Landroid/graphics/drawable/GradientDrawable;

    invoke-direct {v13}, Landroid/graphics/drawable/GradientDrawable;-><init>()V

    .line 838
    invoke-virtual {v13, v6}, Landroid/graphics/drawable/GradientDrawable;->setShape(I)V

    .line 839
    const-string v14, "#E60A0000"

    invoke-static {v14}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v14

    invoke-virtual {v13, v14}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V

    .line 840
    iget-object v14, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v15, 0x41800000    # 16.0f

    invoke-static {v14, v15}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    int-to-float v14, v14

    invoke-virtual {v13, v14}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V

    .line 841
    iget-object v14, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v15, 0x40000000    # 2.0f

    invoke-static {v14, v15}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    invoke-static {v2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v15

    invoke-virtual {v13, v14, v15}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V

    .line 842
    invoke-virtual {v0, v13}, Landroid/widget/LinearLayout;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 844
    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v14, 0x41c00000    # 24.0f

    invoke-static {v13, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v13

    .line 845
    invoke-virtual {v0, v13, v13, v13, v13}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    .line 848
    new-instance v13, Landroid/widget/RelativeLayout$LayoutParams;

    const/4 v15, -0x2

    invoke-direct {v13, v7, v15}, Landroid/widget/RelativeLayout$LayoutParams;-><init>(II)V

    .line 852
    const/16 v7, 0xc

    invoke-virtual {v13, v7}, Landroid/widget/RelativeLayout$LayoutParams;->addRule(I)V

    .line 853
    iget-object v7, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-static {v7, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v7

    iget-object v15, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-static {v15, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v15

    iget-object v14, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v5, 0x42400000    # 48.0f

    invoke-static {v14, v5}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v5

    invoke-virtual {v13, v7, v6, v15, v5}, Landroid/widget/RelativeLayout$LayoutParams;->setMargins(IIII)V

    .line 854
    invoke-virtual {v12, v0, v13}, Landroid/widget/RelativeLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 857
    new-instance v5, Landroid/widget/TextView;

    iget-object v7, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v5, v7}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 858
    const-string v7, "\u2726  ENTER LICENCE KEY  \u2726"

    invoke-virtual {v5, v7}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 859
    const-string v7, "#FF3B30"

    invoke-static {v7}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v7

    invoke-virtual {v5, v7}, Landroid/widget/TextView;->setTextColor(I)V

    .line 860
    const/high16 v7, 0x41600000    # 14.0f

    const/4 v12, 0x2

    invoke-virtual {v5, v12, v7}, Landroid/widget/TextView;->setTextSize(IF)V

    .line 861
    const/4 v7, 0x1

    invoke-static {v1, v7}, Landroid/graphics/Typeface;->create(Ljava/lang/String;I)Landroid/graphics/Typeface;

    move-result-object v13

    invoke-virtual {v5, v13}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V

    .line 862
    const/16 v7, 0x11

    invoke-virtual {v5, v7}, Landroid/widget/TextView;->setGravity(I)V

    .line 863
    invoke-static {v2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v13

    const/high16 v14, 0x41000000    # 8.0f

    const/4 v15, 0x0

    invoke-virtual {v5, v14, v15, v15, v13}, Landroid/widget/TextView;->setShadowLayer(FFFI)V

    .line 864
    sget v13, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v7, 0x15

    if-lt v13, v7, :cond_13b

    .line 865
    const v13, 0x3e19999a    # 0.15f

    invoke-virtual {v5, v13}, Landroid/widget/TextView;->setLetterSpacing(F)V

    .line 867
    :cond_13b
    new-instance v13, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v14, -0x2

    const/4 v15, -0x1

    invoke-direct {v13, v15, v14}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 871
    iget-object v14, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v15, 0x41a00000    # 20.0f

    invoke-static {v14, v15}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    invoke-virtual {v13, v6, v6, v6, v14}, Landroid/widget/LinearLayout$LayoutParams;->setMargins(IIII)V

    .line 872
    invoke-virtual {v0, v5, v13}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 875
    new-instance v5, Landroid/widget/LinearLayout;

    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v5, v13}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    .line 876
    invoke-virtual {v5, v6}, Landroid/widget/LinearLayout;->setOrientation(I)V

    .line 877
    const/16 v13, 0x10

    invoke-virtual {v5, v13}, Landroid/widget/LinearLayout;->setGravity(I)V

    .line 879
    new-instance v13, Landroid/graphics/drawable/GradientDrawable;

    invoke-direct {v13}, Landroid/graphics/drawable/GradientDrawable;-><init>()V

    .line 880
    invoke-virtual {v13, v6}, Landroid/graphics/drawable/GradientDrawable;->setShape(I)V

    .line 881
    const-string v14, "#4D000000"

    invoke-static {v14}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v14

    invoke-virtual {v13, v14}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V

    .line 882
    iget-object v14, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v7, 0x41200000    # 10.0f

    invoke-static {v14, v7}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    int-to-float v14, v14

    invoke-virtual {v13, v14}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V

    .line 883
    iget-object v14, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v15, 0x3fc00000    # 1.5f

    invoke-static {v14, v15}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    invoke-static {v2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v15

    invoke-virtual {v13, v14, v15}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V

    .line 884
    invoke-virtual {v5, v13}, Landroid/widget/LinearLayout;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 885
    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v14, 0x41800000    # 16.0f

    invoke-static {v13, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v13

    iget-object v14, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-static {v14, v7}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    iget-object v15, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v6, 0x41800000    # 16.0f

    invoke-static {v15, v6}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v15

    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-static {v6, v7}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v6

    invoke-virtual {v5, v13, v14, v15, v6}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    .line 888
    new-instance v6, Landroid/widget/ImageView;

    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v6, v13}, Landroid/widget/ImageView;-><init>(Landroid/content/Context;)V

    .line 889
    invoke-virtual {v6, v3}, Landroid/widget/ImageView;->setImageDrawable(Landroid/graphics/drawable/Drawable;)V

    .line 890
    new-instance v3, Landroid/widget/LinearLayout$LayoutParams;

    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    .line 891
    const/high16 v14, 0x41c00000    # 24.0f

    invoke-static {v13, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v13

    iget-object v15, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    .line 892
    invoke-static {v15, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    invoke-direct {v3, v13, v14}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 894
    invoke-virtual {v5, v6, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 897
    new-instance v3, Landroid/widget/EditText;

    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v3, v6}, Landroid/widget/EditText;-><init>(Landroid/content/Context;)V

    .line 898
    const-string v6, "Licence Key"

    invoke-virtual {v3, v6}, Landroid/widget/EditText;->setHint(Ljava/lang/CharSequence;)V

    .line 899
    const-string v6, "#66FFFFFF"

    invoke-static {v6}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v6

    invoke-virtual {v3, v6}, Landroid/widget/EditText;->setHintTextColor(I)V

    .line 900
    const/4 v6, -0x1

    invoke-virtual {v3, v6}, Landroid/widget/EditText;->setTextColor(I)V

    .line 901
    const/high16 v6, 0x41800000    # 16.0f

    invoke-virtual {v3, v12, v6}, Landroid/widget/EditText;->setTextSize(IF)V

    .line 902
    const/4 v6, 0x1

    invoke-virtual {v3, v6}, Landroid/widget/EditText;->setGravity(I)V

    .line 903
    invoke-virtual {v3, v6}, Landroid/widget/EditText;->setSingleLine(Z)V

    .line 904
    const/4 v6, 0x0

    invoke-virtual {v3, v6}, Landroid/widget/EditText;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 907
    sget v6, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v13, 0x1d

    if-lt v6, v13, :cond_217

    .line 908
    new-instance v6, Landroid/graphics/drawable/GradientDrawable;

    invoke-direct {v6}, Landroid/graphics/drawable/GradientDrawable;-><init>()V

    .line 909
    invoke-static {v2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v13

    invoke-virtual {v6, v13}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V

    .line 910
    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v14, 0x40000000    # 2.0f

    invoke-static {v13, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v13

    const/4 v14, 0x0

    invoke-virtual {v6, v13, v14}, Landroid/graphics/drawable/GradientDrawable;->setSize(II)V

    .line 911
    invoke-virtual {v3, v6}, Landroid/widget/EditText;->setTextCursorDrawable(Landroid/graphics/drawable/Drawable;)V

    .line 914
    :cond_217
    new-instance v6, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v13, -0x2

    const/4 v14, -0x1

    invoke-direct {v6, v14, v13}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 918
    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-static {v13, v7}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v13

    const/4 v14, 0x0

    invoke-virtual {v6, v13, v14, v14, v14}, Landroid/widget/LinearLayout$LayoutParams;->setMargins(IIII)V

    .line 919
    invoke-virtual {v5, v3, v6}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 921
    new-instance v6, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v13, -0x2

    const/4 v14, -0x1

    invoke-direct {v6, v14, v13}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 925
    iget-object v13, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v14, 0x41a00000    # 20.0f

    invoke-static {v13, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v13

    const/4 v14, 0x0

    invoke-virtual {v6, v14, v14, v14, v13}, Landroid/widget/LinearLayout$LayoutParams;->setMargins(IIII)V

    .line 926
    invoke-virtual {v0, v5, v6}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 929
    new-instance v13, Landroid/widget/Button;

    iget-object v5, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v13, v5}, Landroid/widget/Button;-><init>(Landroid/content/Context;)V

    .line 930
    const-string v5, "ENTER DOMAIN  \u2794"

    invoke-virtual {v13, v5}, Landroid/widget/Button;->setText(Ljava/lang/CharSequence;)V

    .line 931
    const/4 v5, -0x1

    invoke-virtual {v13, v5}, Landroid/widget/Button;->setTextColor(I)V

    .line 932
    const/high16 v5, 0x41800000    # 16.0f

    invoke-virtual {v13, v12, v5}, Landroid/widget/Button;->setTextSize(IF)V

    .line 933
    const/4 v5, 0x1

    invoke-static {v1, v5}, Landroid/graphics/Typeface;->create(Ljava/lang/String;I)Landroid/graphics/Typeface;

    move-result-object v6

    invoke-virtual {v13, v6}, Landroid/widget/Button;->setTypeface(Landroid/graphics/Typeface;)V

    .line 934
    sget v5, Landroid/os/Build$VERSION;->SDK_INT:I

    const v6, 0x3dcccccd    # 0.1f

    const/16 v14, 0x15

    if-lt v5, v14, :cond_26a

    .line 935
    invoke-virtual {v13, v6}, Landroid/widget/Button;->setLetterSpacing(F)V

    .line 937
    :cond_26a
    invoke-static {v2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v5

    const/high16 v14, 0x41000000    # 8.0f

    const/4 v15, 0x0

    invoke-virtual {v13, v14, v15, v15, v5}, Landroid/widget/Button;->setShadowLayer(FFFI)V

    .line 938
    const/4 v5, 0x1

    invoke-virtual {v13, v5}, Landroid/widget/Button;->setAllCaps(Z)V

    .line 941
    new-instance v5, Landroid/graphics/drawable/GradientDrawable;

    sget-object v14, Landroid/graphics/drawable/GradientDrawable$Orientation;->LEFT_RIGHT:Landroid/graphics/drawable/GradientDrawable$Orientation;

    const-string v15, "#E50914"

    .line 943
    invoke-static {v15}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v15

    const-string v16, "#7F0000"

    invoke-static/range {v16 .. v16}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v6

    filled-new-array {v15, v6}, [I

    move-result-object v6

    invoke-direct {v5, v14, v6}, Landroid/graphics/drawable/GradientDrawable;-><init>(Landroid/graphics/drawable/GradientDrawable$Orientation;[I)V

    .line 945
    const/4 v6, 0x0

    invoke-virtual {v5, v6}, Landroid/graphics/drawable/GradientDrawable;->setShape(I)V

    .line 946
    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-static {v6, v7}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v6

    int-to-float v6, v6

    invoke-virtual {v5, v6}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V

    .line 947
    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v14, 0x40000000    # 2.0f

    invoke-static {v6, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v6

    invoke-static {v2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v14

    invoke-virtual {v5, v6, v14}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V

    .line 948
    invoke-virtual {v13, v5}, Landroid/widget/Button;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 950
    new-instance v5, Landroid/widget/LinearLayout$LayoutParams;

    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    .line 952
    const/high16 v14, 0x42480000    # 50.0f

    invoke-static {v6, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v6

    const/4 v14, -0x1

    invoke-direct {v5, v14, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 954
    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v14, 0x41a00000    # 20.0f

    invoke-static {v6, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v6

    const/4 v14, 0x0

    invoke-virtual {v5, v14, v14, v14, v6}, Landroid/widget/LinearLayout$LayoutParams;->setMargins(IIII)V

    .line 955
    invoke-virtual {v0, v13, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 958
    new-instance v5, Landroid/widget/TextView;

    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v5, v6}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 959
    const-string v6, "\u201c YOU ARE NOT WORTHY.\nPROVE YOURSELF. \u201d"

    invoke-virtual {v5, v6}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 960
    const-string v6, "#FF9999"

    invoke-static {v6}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v6

    invoke-virtual {v5, v6}, Landroid/widget/TextView;->setTextColor(I)V

    .line 961
    const/high16 v6, 0x41300000    # 11.0f

    invoke-virtual {v5, v12, v6}, Landroid/widget/TextView;->setTextSize(IF)V

    .line 962
    invoke-static {v1, v12}, Landroid/graphics/Typeface;->create(Ljava/lang/String;I)Landroid/graphics/Typeface;

    move-result-object v6

    invoke-virtual {v5, v6}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V

    .line 963
    const/16 v6, 0x11

    invoke-virtual {v5, v6}, Landroid/widget/TextView;->setGravity(I)V

    .line 964
    sget v6, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v14, 0x15

    if-lt v6, v14, :cond_2fe

    .line 965
    const v6, 0x3dcccccd    # 0.1f

    invoke-virtual {v5, v6}, Landroid/widget/TextView;->setLetterSpacing(F)V

    .line 967
    :cond_2fe
    new-instance v6, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v14, -0x2

    const/4 v15, -0x1

    invoke-direct {v6, v15, v14}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 971
    iget-object v14, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    const/high16 v15, 0x41400000    # 12.0f

    invoke-static {v14, v15}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    const/4 v15, 0x0

    invoke-virtual {v6, v15, v15, v15, v14}, Landroid/widget/LinearLayout$LayoutParams;->setMargins(IIII)V

    .line 972
    invoke-virtual {v0, v5, v6}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 975
    new-instance v5, Landroid/widget/ImageView;

    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v5, v6}, Landroid/widget/ImageView;-><init>(Landroid/content/Context;)V

    .line 976
    invoke-virtual {v5, v4}, Landroid/widget/ImageView;->setImageDrawable(Landroid/graphics/drawable/Drawable;)V

    .line 977
    new-instance v4, Landroid/widget/LinearLayout$LayoutParams;

    iget-object v6, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    .line 978
    const/high16 v14, 0x42100000    # 36.0f

    invoke-static {v6, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v6

    iget-object v15, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    .line 979
    invoke-static {v15, v14}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v14

    invoke-direct {v4, v6, v14}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 981
    invoke-virtual {v0, v5, v4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 984
    new-instance v6, Landroid/widget/TextView;

    iget-object v4, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-direct {v6, v4}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 985
    const-string v4, "You are not worthy!"

    invoke-virtual {v6, v4}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 986
    invoke-static {v2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v2

    invoke-virtual {v6, v2}, Landroid/widget/TextView;->setTextColor(I)V

    .line 987
    const/high16 v2, 0x41500000    # 13.0f

    invoke-virtual {v6, v12, v2}, Landroid/widget/TextView;->setTextSize(IF)V

    .line 988
    const/4 v2, 0x1

    invoke-static {v1, v2}, Landroid/graphics/Typeface;->create(Ljava/lang/String;I)Landroid/graphics/Typeface;

    move-result-object v1

    invoke-virtual {v6, v1}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V

    .line 989
    const/16 v1, 0x11

    invoke-virtual {v6, v1}, Landroid/widget/TextView;->setGravity(I)V

    .line 990
    const/16 v1, 0x8

    invoke-virtual {v6, v1}, Landroid/widget/TextView;->setVisibility(I)V

    .line 992
    new-instance v1, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v2, -0x2

    const/4 v4, -0x1

    invoke-direct {v1, v4, v2}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    .line 996
    iget-object v2, v8, Lcom/floatingmenu/MenuLoader$6;->val$app:Landroid/app/Application;

    invoke-static {v2, v7}, Lcom/floatingmenu/MenuLoader;->access$1000(Landroid/content/Context;F)I

    move-result v2

    const/4 v4, 0x0

    invoke-virtual {v1, v4, v2, v4, v4}, Landroid/widget/LinearLayout$LayoutParams;->setMargins(IIII)V

    .line 997
    invoke-virtual {v0, v6, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 1000
    new-instance v12, Lcom/floatingmenu/MenuLoader$6$4;

    move-object v1, v12

    move-object/from16 v2, p0

    move-object v4, v10

    move-object v5, v11

    move-object v7, v0

    invoke-direct/range {v1 .. v7}, Lcom/floatingmenu/MenuLoader$6$4;-><init>(Lcom/floatingmenu/MenuLoader$6;Landroid/widget/EditText;Landroid/view/WindowManager;Landroid/widget/FrameLayout;Landroid/widget/TextView;Landroid/widget/LinearLayout;)V

    invoke-virtual {v13, v12}, Landroid/widget/Button;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    .line 1027
    nop

    .line 1028
    new-instance v0, Landroid/view/WindowManager$LayoutParams;

    const v18, 0x80120

    const/16 v19, -0x3

    const/16 v17, 0x7da

    const/4 v15, -0x1

    const/16 v16, -0x1

    move-object v14, v0

    invoke-direct/range {v14 .. v19}, Landroid/view/WindowManager$LayoutParams;-><init>(IIIII)V

    .line 1037
    invoke-interface {v10, v11, v0}, Landroid/view/WindowManager;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 1038
    const-string v0, "License overlay added to WindowManager."

    invoke-static {v9, v0}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_399
    .catch Ljava/lang/Exception; {:try_start_59 .. :try_end_399} :catch_39a

    .line 1042
    goto :goto_3a0

    .line 1040
    :catch_39a
    move-exception v0

    .line 1041
    const-string v1, "Failed to show license overlay: "

    invoke-static {v9, v1, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 1043
    :goto_3a0
    return-void
.end method
