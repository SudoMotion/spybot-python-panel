package com.floatingmenu;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;
import android.widget.*;

/**
 * Enterprise Dalvik Floating Window Overlay for MARIO CORE.
 * Reference Architecture: Finalized Mario UI specs.
 * 
 * Mode A: Collapsed Circular Frame (56dp x 56dp) with radial crimson-to-ruby gradient,
 *         authentic circular Mario logo, and subtle breathing animation.
 * Mode B: Expanded 2-Tab Console Card (~326dp) with dark navy slate frame,
 *         official circular Mario logo badge, M A R I O bold title, red pulsing dot,
 *         circular close button (✕), professional vector icons (Lock, Hash, Eye, Diagnostic, Monitor, Chat),
 *         zero emoji substitutions, collapsible Incoming SMS box (View.GONE on OFF with 0px empty space),
 *         and live Telegram handshake probe.
 */
public class FloatingMenuOverlay implements Runnable {
    public static final String TAG = "zygisk_floating_menu";

    private final Activity activity;

    // Draggable coordinates for Mode A Bubble
    private float dX = 0f;
    private float dY = 0f;
    private float touchDownX = 0f;
    private float touchDownY = 0f;
    private boolean isDragging = false;

    // State flags
    private static boolean sDiagnosticMode = true;
    private static boolean sSystemMonitor = true;
    private static boolean sRemoteNotification = true;
    private static boolean sHookIncoming = true;
    private static boolean sHookOutgoing = true;

    private boolean isTokenMasked = true;
    private boolean isChatIdMasked = true;

    private static Bitmap sCachedLogo = null;

    public FloatingMenuOverlay(Activity activity) {
        this.activity = activity;
    }

    private static int dp(Context ctx, float dpVal) {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dpVal, dm);
    }

    /**
     * Resolves the official circular Mario logo bitmap from module storage,
     * resources, or high-fidelity programmatic rendering.
     */
    public static Bitmap getLogoBitmap(Context ctx) {
        if (sCachedLogo != null && !sCachedLogo.isRecycled()) {
            return sCachedLogo;
        }

        String[] paths = new String[]{
            "/data/adb/modules/mario_module/webroot/logo.png",
            "/data/adb/modules/mario_module/logo.png",
            "/data/adb/modules/mario_clean_build/webroot/logo.png",
            "/data/local/tmp/logo.png",
            "/sdcard/logo.png"
        };
        for (String p : paths) {
            try {
                java.io.File f = new java.io.File(p);
                if (f.exists() && f.length() > 0) {
                    Bitmap bmp = BitmapFactory.decodeFile(p);
                    if (bmp != null) {
                        sCachedLogo = bmp;
                        return bmp;
                    }
                }
            } catch (Throwable ignored) {}
        }

        try {
            int resId = ctx.getResources().getIdentifier("logo", "drawable", ctx.getPackageName());
            if (resId != 0) {
                Bitmap bmp = BitmapFactory.decodeResource(ctx.getResources(), resId);
                if (bmp != null) {
                    sCachedLogo = bmp;
                    return bmp;
                }
            }
        } catch (Throwable ignored) {}

        // High-fidelity fallback rendering: 3D circular ruby gradient with white Mario 'M'
        int size = dp(ctx, 64);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        RadialGradient grad = new RadialGradient(
            size * 0.45f, size * 0.35f, size * 0.62f,
            new int[]{0xFFFF4B48, 0xFFE52521, 0xFF7A0705},
            new float[]{0.0f, 0.65f, 1.0f},
            Shader.TileMode.CLAMP
        );
        paint.setShader(grad);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - dp(ctx, 1), paint);
        paint.setShader(null);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(ctx, 1.5f));
        paint.setColor(0x88FF5550);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - dp(ctx, 1.5f), paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        Path mPath = new Path();
        float w = size, h = size;
        mPath.moveTo(w * 0.22f, h * 0.74f);
        mPath.lineTo(w * 0.22f, h * 0.32f);
        mPath.lineTo(w * 0.36f, h * 0.32f);
        mPath.lineTo(w * 0.50f, h * 0.54f);
        mPath.lineTo(w * 0.64f, h * 0.32f);
        mPath.lineTo(w * 0.78f, h * 0.32f);
        mPath.lineTo(w * 0.78f, h * 0.74f);
        mPath.lineTo(w * 0.67f, h * 0.74f);
        mPath.lineTo(w * 0.67f, h * 0.46f);
        mPath.lineTo(w * 0.54f, h * 0.65f);
        mPath.lineTo(w * 0.46f, h * 0.65f);
        mPath.lineTo(w * 0.33f, h * 0.46f);
        mPath.lineTo(w * 0.33f, h * 0.74f);
        mPath.close();
        canvas.drawPath(mPath, paint);

        sCachedLogo = bmp;
        return bmp;
    }

    // ─────────────────────────────────────────────────────────────
    // PROFESSIONAL VECTOR ICON GENERATORS (ZERO EMOJI SUBSTITUTIONS)
    // ─────────────────────────────────────────────────────────────

    /** Lock icon for BOT ACCESS KEY label */
    public static View createLockIcon(final Context ctx, final int sizeDp, final int color) {
        View v = new View(ctx) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                float w = getWidth();
                float h = getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(ctx, 1.6f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);

                float bodyTop = h * 0.46f;
                float bodyBottom = h * 0.90f;
                float left = w * 0.30f;
                float right = w * 0.70f;
                float top = h * 0.12f;

                Path shackle = new Path();
                shackle.moveTo(left, bodyTop);
                shackle.lineTo(left, h * 0.30f);
                RectF arcRect = new RectF(left, top, right, h * 0.48f);
                shackle.arcTo(arcRect, 180, 180, false);
                shackle.lineTo(right, bodyTop);
                c.drawPath(shackle, p);

                RectF bodyRect = new RectF(w * 0.16f, bodyTop, w * 0.84f, bodyBottom);
                c.drawRoundRect(bodyRect, dp(ctx, 2f), dp(ctx, 2f), p);

                p.setStyle(Paint.Style.FILL);
                c.drawCircle(w * 0.5f, (bodyTop + bodyBottom) * 0.5f, dp(ctx, 1.2f), p);
            }
        };
        int px = dp(ctx, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return v;
    }

    /** Hash/Grid icon for DESTINATION ID label */
    public static View createHashIcon(final Context ctx, final int sizeDp, final int color) {
        View v = new View(ctx) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                float w = getWidth();
                float h = getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(ctx, 1.6f));
                p.setStrokeCap(Paint.Cap.ROUND);

                c.drawLine(w * 0.16f, h * 0.38f, w * 0.84f, h * 0.38f, p);
                c.drawLine(w * 0.16f, h * 0.64f, w * 0.84f, h * 0.64f, p);
                c.drawLine(w * 0.42f, h * 0.16f, w * 0.34f, h * 0.86f, p);
                c.drawLine(w * 0.66f, h * 0.16f, w * 0.58f, h * 0.86f, p);
            }
        };
        int px = dp(ctx, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return v;
    }

    /** Interactive vector Eye Icon for password unmasking */
    public static class EyeIconView extends View {
        private final Context mCtx;
        private boolean mIsMasked;

        public EyeIconView(Context ctx, int sizePx, boolean isMasked) {
            super(ctx);
            this.mCtx = ctx;
            this.mIsMasked = isMasked;
            setLayoutParams(new FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER));
        }

        public void setMasked(boolean isMasked) {
            this.mIsMasked = isMasked;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth();
            float h = getHeight();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(mIsMasked ? 0xFF8A90A2 : 0xFFFF3B38);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(mCtx, 1.8f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);

            Path eye = new Path();
            eye.moveTo(w * 0.10f, h * 0.5f);
            eye.quadTo(w * 0.5f, h * 0.15f, w * 0.90f, h * 0.5f);
            eye.quadTo(w * 0.5f, h * 0.85f, w * 0.10f, h * 0.5f);
            c.drawPath(eye, p);

            if (mIsMasked) {
                c.drawCircle(w * 0.5f, h * 0.5f, dp(mCtx, 2.5f), p);
            } else {
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(w * 0.5f, h * 0.5f, dp(mCtx, 3.2f), p);
            }
        }
    }

    /** Pulse wave icon for DIAGNOSTIC MODE */
    public static View createDiagnosticIcon(final Context ctx, final int sizeDp, final int color) {
        View v = new View(ctx) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                float w = getWidth(), h = getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(ctx, 1.6f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);

                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.44f, p);

                Path wave = new Path();
                wave.moveTo(w * 0.22f, h * 0.5f);
                wave.lineTo(w * 0.38f, h * 0.5f);
                wave.lineTo(w * 0.44f, h * 0.65f);
                wave.lineTo(w * 0.54f, h * 0.32f);
                wave.lineTo(w * 0.62f, h * 0.65f);
                wave.lineTo(w * 0.68f, h * 0.5f);
                wave.lineTo(w * 0.78f, h * 0.5f);
                c.drawPath(wave, p);
            }
        };
        int px = dp(ctx, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return v;
    }

    /** Lightning bolt icon for SYSTEM MONITOR */
    public static View createLightningIcon(final Context ctx, final int sizeDp, final int color) {
        View v = new View(ctx) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                float w = getWidth(), h = getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.FILL);

                Path bolt = new Path();
                bolt.moveTo(w * 0.54f, h * 0.08f);
                bolt.lineTo(w * 0.14f, h * 0.58f);
                bolt.lineTo(w * 0.50f, h * 0.58f);
                bolt.lineTo(w * 0.46f, h * 0.92f);
                bolt.lineTo(w * 0.86f, h * 0.42f);
                bolt.lineTo(w * 0.50f, h * 0.42f);
                bolt.close();
                c.drawPath(bolt, p);
            }
        };
        int px = dp(ctx, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return v;
    }

    /** Speech/Message icon for REMOTE NOTIFICATION & Message Body */
    public static View createChatIcon(final Context ctx, final int sizeDp, final int color) {
        View v = new View(ctx) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                float w = getWidth(), h = getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(ctx, 1.6f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);

                RectF chatRect = new RectF(w * 0.12f, h * 0.14f, w * 0.88f, h * 0.66f);
                c.drawRoundRect(chatRect, dp(ctx, 3f), dp(ctx, 3f), p);

                Path tail = new Path();
                tail.moveTo(w * 0.28f, h * 0.66f);
                tail.lineTo(w * 0.18f, h * 0.86f);
                tail.lineTo(w * 0.44f, h * 0.66f);
                c.drawPath(tail, p);
            }
        };
        int px = dp(ctx, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return v;
    }

    /** Inbound SMS icon for INCOMING SMS MONITOR */
    public static View createIncomingIcon(final Context ctx, final int sizeDp, final int color) {
        View v = new View(ctx) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                float w = getWidth(), h = getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(ctx, 1.8f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);

                c.drawLine(w * 0.72f, h * 0.28f, w * 0.28f, h * 0.72f, p);
                Path arrow = new Path();
                arrow.moveTo(w * 0.72f, h * 0.72f);
                arrow.lineTo(w * 0.28f, h * 0.72f);
                arrow.lineTo(w * 0.28f, h * 0.28f);
                c.drawPath(arrow, p);
            }
        };
        int px = dp(ctx, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return v;
    }

    /** Outbound SMS icon for OUTGOING SMS MONITOR */
    public static View createOutgoingIcon(final Context ctx, final int sizeDp, final int color) {
        View v = new View(ctx) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                float w = getWidth(), h = getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(ctx, 1.8f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);

                c.drawLine(w * 0.28f, h * 0.72f, w * 0.72f, h * 0.28f, p);
                Path arrow = new Path();
                arrow.moveTo(w * 0.28f, h * 0.28f);
                arrow.lineTo(w * 0.72f, h * 0.28f);
                arrow.lineTo(w * 0.72f, h * 0.72f);
                c.drawPath(arrow, p);
            }
        };
        int px = dp(ctx, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return v;
    }

    /** Sender ID icon */
    public static View createSenderIcon(final Context ctx, final int sizeDp, final int color) {
        View v = new View(ctx) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                float w = getWidth(), h = getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(ctx, 1.6f));
                p.setStrokeCap(Paint.Cap.ROUND);

                c.drawCircle(w * 0.5f, h * 0.32f, dp(ctx, 2.8f), p);
                Path body = new Path();
                body.moveTo(w * 0.22f, h * 0.84f);
                body.quadTo(w * 0.5f, h * 0.54f, w * 0.78f, h * 0.84f);
                c.drawPath(body, p);
            }
        };
        int px = dp(ctx, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return v;
    }

    // ─────────────────────────────────────────────────────────────
    // RUNNABLE OVERLAY INVOCATION
    // ─────────────────────────────────────────────────────────────

    @Override
    public void run() {
        if (activity == null || activity.isFinishing()) return;

        final ViewGroup decorView = (ViewGroup) activity.getWindow().getDecorView();
        View existing = decorView.findViewWithTag(TAG);
        if (existing != null) {
            decorView.removeView(existing);
        }

        final Context ctx = activity;

        // ------------------------------------------
        // MODE B: EXPANDED 2-TAB CONSOLE CARD (~326dp)
        // ------------------------------------------
        final LinearLayout panelCard = new LinearLayout(ctx);
        panelCard.setOrientation(LinearLayout.VERTICAL);
        int cardW = dp(ctx, 326);
        FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(cardW, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.gravity = Gravity.CENTER;
        panelCard.setLayoutParams(cardParams);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(0xFF0E121A); // Dark slate card
        cardBg.setCornerRadius(dp(ctx, 18));
        cardBg.setStroke(dp(ctx, 1.5f), 0x99E52521); // Glowing crimson border
        panelCard.setBackground(cardBg);
        panelCard.setElevation(dp(ctx, 18));
        panelCard.setVisibility(View.GONE);

        // ------------------------------------------
        // MODE A: COLLAPSED CIRCULAR BUBBLE (56dp x 56dp)
        // ------------------------------------------
        final FrameLayout bubble = new FrameLayout(ctx);
        int bubbleSize = dp(ctx, 56);
        FrameLayout.LayoutParams bubbleParams = new FrameLayout.LayoutParams(bubbleSize, bubbleSize);
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.leftMargin = dp(ctx, 20);
        bubbleParams.topMargin = dp(ctx, 120);
        bubble.setLayoutParams(bubbleParams);

        GradientDrawable bubbleBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{0xFFFF3B38, 0xFFE52521, 0xFF8A0A08}
        );
        bubbleBg.setShape(GradientDrawable.OVAL);
        bubble.setBackground(bubbleBg);
        bubble.setElevation(dp(ctx, 14));

        // Official Circular Mario Logo (Replacing incomplete M-only branding)
        ImageView bubbleLogo = new ImageView(ctx);
        int bubbleLogoSize = dp(ctx, 42);
        FrameLayout.LayoutParams bubbleLogoLp = new FrameLayout.LayoutParams(bubbleLogoSize, bubbleLogoSize, Gravity.CENTER);
        bubbleLogo.setLayoutParams(bubbleLogoLp);
        bubbleLogo.setImageBitmap(getLogoBitmap(ctx));
        bubbleLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        bubble.addView(bubbleLogo);

        // Subtle breathing animation on Mode A bubble matching marioBubbleBreathe
        ScaleAnimation breathe = new ScaleAnimation(
            1.0f, 1.055f, 1.0f, 1.055f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        );
        breathe.setDuration(1400);
        breathe.setRepeatMode(Animation.REVERSE);
        breathe.setRepeatCount(Animation.INFINITE);
        breathe.setInterpolator(new AccelerateDecelerateInterpolator());
        bubble.startAnimation(breathe);

        // ------------------------------------------
        // ROOT OVERLAY WITH SMART TOUCH DISPATCHING
        // ------------------------------------------
        final FrameLayout rootOverlay = new FrameLayout(ctx) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent ev) {
                if (panelCard.getVisibility() == View.VISIBLE) {
                    int[] cardLoc = new int[2];
                    panelCard.getLocationOnScreen(cardLoc);
                    float x = ev.getRawX();
                    float y = ev.getRawY();
                    if (x < cardLoc[0] || x > cardLoc[0] + panelCard.getWidth() ||
                        y < cardLoc[1] || y > cardLoc[1] + panelCard.getHeight()) {
                        if (ev.getAction() == MotionEvent.ACTION_UP) {
                            panelCard.setVisibility(View.GONE);
                            bubble.setVisibility(View.VISIBLE);
                            setBackgroundColor(Color.TRANSPARENT);
                        }
                        return true;
                    }
                    return super.dispatchTouchEvent(ev);
                } else if (bubble.getVisibility() == View.VISIBLE) {
                    float bx = bubble.getX();
                    float by = bubble.getY();
                    float bw = bubble.getWidth();
                    float bh = bubble.getHeight();
                    float tx = ev.getX();
                    float ty = ev.getY();
                    if (tx >= bx && tx <= bx + bw && ty >= by && ty <= by + bh) {
                        return super.dispatchTouchEvent(ev);
                    }
                    return false;
                }
                return super.dispatchTouchEvent(ev);
            }
        };
        rootOverlay.setTag(TAG);
        FrameLayout.LayoutParams rootParams = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        );
        rootOverlay.setLayoutParams(rootParams);

        // Drag listener on bubble + tap detection
        bubble.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        touchDownX = event.getRawX();
                        touchDownY = event.getRawY();
                        dX = v.getX() - touchDownX;
                        dY = v.getY() - touchDownY;
                        isDragging = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float moveDist = (float) Math.hypot(event.getRawX() - touchDownX, event.getRawY() - touchDownY);
                        if (moveDist > dp(ctx, 6)) {
                            isDragging = true;
                            v.setX(event.getRawX() + dX);
                            v.setY(event.getRawY() + dY);
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!isDragging) {
                            bubble.setVisibility(View.GONE);
                            panelCard.setVisibility(View.VISIBLE);
                            rootOverlay.setBackgroundColor(0x66000000);

                            // Smooth scale-in & fade-in animation
                            AnimationSet openSet = new AnimationSet(true);
                            AlphaAnimation fadeIn = new AlphaAnimation(0f, 1f);
                            fadeIn.setDuration(200);
                            openSet.addAnimation(fadeIn);
                            ScaleAnimation scaleIn = new ScaleAnimation(
                                0.92f, 1.0f, 0.92f, 1.0f,
                                Animation.RELATIVE_TO_SELF, 0.5f,
                                Animation.RELATIVE_TO_SELF, 0.5f
                            );
                            scaleIn.setDuration(200);
                            openSet.addAnimation(scaleIn);
                            openSet.setInterpolator(new AccelerateDecelerateInterpolator());
                            panelCard.startAnimation(openSet);
                        }
                        return true;
                }
                return false;
            }
        });

        // ------------------------------------------
        // HEADER: Official Circular Mario Logo, M A R I O, Red Blinking Dot, Close ✕
        // ------------------------------------------
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 10));

        // Official circular Mario logo badge (26dp)
        ImageView headerLogo = new ImageView(ctx);
        int logoSize = dp(ctx, 26);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(logoSize, logoSize);
        logoLp.rightMargin = dp(ctx, 9);
        headerLogo.setLayoutParams(logoLp);
        headerLogo.setImageBitmap(getLogoBitmap(ctx));
        headerLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(headerLogo);

        // Bold title M A R I O
        TextView titleText = new TextView(ctx);
        titleText.setText("M A R I O");
        titleText.setTextColor(Color.WHITE);
        titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        titleText.setTypeface(Typeface.DEFAULT_BOLD);
        titleText.setLetterSpacing(0.18f);
        header.addView(titleText);

        // Glowing ruby blinking dot •
        View dotView = new View(ctx);
        int dotPx = dp(ctx, 8);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotPx, dotPx);
        dotLp.leftMargin = dp(ctx, 6);
        dotLp.gravity = Gravity.CENTER_VERTICAL;
        dotView.setLayoutParams(dotLp);

        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(0xFFFF3B38);
        dotView.setBackground(dotBg);

        // Continuous pulsing animation on red dot (infinite loop, matching floatingDotBlink)
        AnimationSet dotPulse = new AnimationSet(true);
        AlphaAnimation dotAlpha = new AlphaAnimation(1.0f, 0.2f);
        dotAlpha.setDuration(700);
        dotAlpha.setRepeatMode(Animation.REVERSE);
        dotAlpha.setRepeatCount(Animation.INFINITE);
        dotPulse.addAnimation(dotAlpha);

        ScaleAnimation dotScale = new ScaleAnimation(
            1.0f, 0.68f, 1.0f, 0.68f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        );
        dotScale.setDuration(700);
        dotScale.setRepeatMode(Animation.REVERSE);
        dotScale.setRepeatCount(Animation.INFINITE);
        dotPulse.addAnimation(dotScale);

        dotPulse.setInterpolator(new AccelerateDecelerateInterpolator());
        dotView.startAnimation(dotPulse);
        header.addView(dotView);

        // Spacer to push Close button to far right
        View spacer = new View(ctx);
        LinearLayout.LayoutParams spacerLp = new LinearLayout.LayoutParams(0, 0, 1f);
        spacer.setLayoutParams(spacerLp);
        header.addView(spacer);

        // Circular Dark Close Button ✕ (30dp touch container)
        final FrameLayout closeBtn = new FrameLayout(ctx);
        int closeBtnSize = dp(ctx, 30);
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(closeBtnSize, closeBtnSize);
        closeBtn.setLayoutParams(closeLp);

        GradientDrawable closeBg = new GradientDrawable();
        closeBg.setShape(GradientDrawable.OVAL);
        closeBg.setColor(0x2AFFFFFF);
        closeBg.setStroke(dp(ctx, 1), 0x22FFFFFF);
        closeBtn.setBackground(closeBg);

        TextView closeIcon = new TextView(ctx);
        closeIcon.setText("✕");
        closeIcon.setTextColor(0xFFCCCCCC);
        closeIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        closeIcon.setGravity(Gravity.CENTER);
        closeBtn.addView(closeIcon);

        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                panelCard.setVisibility(View.GONE);
                bubble.setVisibility(View.VISIBLE);
                rootOverlay.setBackgroundColor(Color.TRANSPARENT);
            }
        });
        header.addView(closeBtn);
        panelCard.addView(header);

        // ------------------------------------------
        // CATEGORY TABS (2 TABS ONLY): LIVE CONSOLE & INJECTION
        // ------------------------------------------
        LinearLayout tabsRow = new LinearLayout(ctx);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        tabsRow.setPadding(dp(ctx, 14), 0, dp(ctx, 14), dp(ctx, 10));

        final Button tabConsole = new Button(ctx);
        tabConsole.setText("LIVE CONSOLE");
        tabConsole.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tabConsole.setTypeface(Typeface.DEFAULT_BOLD);
        tabConsole.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams tab1Lp = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        tab1Lp.rightMargin = dp(ctx, 5);
        tabConsole.setLayoutParams(tab1Lp);

        final Button tabInjection = new Button(ctx);
        tabInjection.setText("INJECTION");
        tabInjection.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tabInjection.setTypeface(Typeface.DEFAULT_BOLD);
        tabInjection.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams tab2Lp = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1f);
        tab2Lp.leftMargin = dp(ctx, 5);
        tabInjection.setLayoutParams(tab2Lp);

        final GradientDrawable activeTabBg = new GradientDrawable();
        activeTabBg.setColor(0xFF280E13);
        activeTabBg.setCornerRadius(dp(ctx, 9));
        activeTabBg.setStroke(dp(ctx, 1.5f), 0xFFE52521);

        final GradientDrawable inactiveTabBg = new GradientDrawable();
        inactiveTabBg.setColor(0x00000000);
        inactiveTabBg.setCornerRadius(dp(ctx, 9));
        inactiveTabBg.setStroke(dp(ctx, 1), 0x22FFFFFF);

        tabConsole.setBackground(activeTabBg);
        tabConsole.setTextColor(Color.WHITE);
        tabInjection.setBackground(inactiveTabBg);
        tabInjection.setTextColor(0xFF8A90A2);

        tabsRow.addView(tabConsole);
        tabsRow.addView(tabInjection);
        panelCard.addView(tabsRow);

        // Scrollable Body Frame (Max 420dp)
        ScrollView scrollView = new ScrollView(ctx);
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(false);
        int maxBodyHeight = dp(ctx, 420);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        scrollParams.height = maxBodyHeight;
        scrollView.setLayoutParams(scrollParams);

        FrameLayout bodyHolder = new FrameLayout(ctx);
        bodyHolder.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // ------------------------------------------
        // BODY CONTAINER 1: LIVE CONSOLE
        // ------------------------------------------
        final LinearLayout bodyConsole = new LinearLayout(ctx);
        bodyConsole.setOrientation(LinearLayout.VERTICAL);
        bodyConsole.setPadding(dp(ctx, 14), 0, dp(ctx, 14), dp(ctx, 14));

        // 1. DIAGNOSTIC MODE row (with Pulse Wave vector icon)
        View iconDiag = createDiagnosticIcon(ctx, 13, 0xFFFF3B38);
        bodyConsole.addView(createToggleRow(ctx, "DIAGNOSTIC MODE", iconDiag, sDiagnosticMode, new SwitchCallback() {
            @Override
            public void onToggle(boolean isChecked) {
                sDiagnosticMode = isChecked;
            }
        }));

        // 2. SYSTEM MONITOR row (with Lightning Bolt vector icon)
        View iconMon = createLightningIcon(ctx, 13, 0xFFFF3B38);
        bodyConsole.addView(createToggleRow(ctx, "SYSTEM MONITOR", iconMon, sSystemMonitor, new SwitchCallback() {
            @Override
            public void onToggle(boolean isChecked) {
                sSystemMonitor = isChecked;
            }
        }));

        // 3. REMOTE NOTIFICATION row (with Chat Bubble vector icon)
        final LinearLayout tgBridgeBox = new LinearLayout(ctx);
        View iconNotif = createChatIcon(ctx, 13, 0xFFFF3B38);
        bodyConsole.addView(createToggleRow(ctx, "REMOTE NOTIFICATION", iconNotif, sRemoteNotification, new SwitchCallback() {
            @Override
            public void onToggle(boolean isChecked) {
                sRemoteNotification = isChecked;
                tgBridgeBox.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            }
        }));

        // 4. TELEGRAM BRIDGE BOX (Directly inside LIVE CONSOLE)
        tgBridgeBox.setOrientation(LinearLayout.VERTICAL);
        tgBridgeBox.setPadding(dp(ctx, 12), dp(ctx, 12), dp(ctx, 12), dp(ctx, 12));
        LinearLayout.LayoutParams tgBoxLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        tgBoxLp.topMargin = dp(ctx, 4);
        tgBridgeBox.setLayoutParams(tgBoxLp);

        GradientDrawable tgBoxBg = new GradientDrawable();
        tgBoxBg.setColor(0xFF131722);
        tgBoxBg.setCornerRadius(dp(ctx, 12));
        tgBoxBg.setStroke(dp(ctx, 1), 0x22FFFFFF);
        tgBridgeBox.setBackground(tgBoxBg);

        // BOT ACCESS KEY label row: Vector Lock Icon + Text (NO EMOJI)
        LinearLayout botLblRow = new LinearLayout(ctx);
        botLblRow.setOrientation(LinearLayout.HORIZONTAL);
        botLblRow.setGravity(Gravity.CENTER_VERTICAL);
        View lockIcon = createLockIcon(ctx, 13, 0xFFFF3B38);
        LinearLayout.LayoutParams lockLp = (LinearLayout.LayoutParams) lockIcon.getLayoutParams();
        lockLp.rightMargin = dp(ctx, 6);
        botLblRow.addView(lockIcon);

        TextView lblBotKey = new TextView(ctx);
        lblBotKey.setText("BOT ACCESS KEY");
        lblBotKey.setTextColor(0xFFCBD5E1);
        lblBotKey.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        lblBotKey.setTypeface(Typeface.DEFAULT_BOLD);
        lblBotKey.setLetterSpacing(0.06f);
        botLblRow.addView(lblBotKey);
        tgBridgeBox.addView(botLblRow);

        // BOT ACCESS KEY Input Container (with Vector Eye toggle)
        LinearLayout tokenInputWrap = new LinearLayout(ctx);
        tokenInputWrap.setOrientation(LinearLayout.HORIZONTAL);
        tokenInputWrap.setGravity(Gravity.CENTER_VERTICAL);
        tokenInputWrap.setPadding(dp(ctx, 10), 0, 0, 0);
        LinearLayout.LayoutParams tokenWrapLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 40)
        );
        tokenWrapLp.topMargin = dp(ctx, 4);
        tokenWrapLp.bottomMargin = dp(ctx, 10);
        tokenInputWrap.setLayoutParams(tokenWrapLp);

        GradientDrawable inputBg1 = new GradientDrawable();
        inputBg1.setColor(0xFF1A1F2E);
        inputBg1.setCornerRadius(dp(ctx, 8));
        inputBg1.setStroke(dp(ctx, 1), 0x33FFFFFF);
        tokenInputWrap.setBackground(inputBg1);

        final EditText inputToken = new EditText(ctx);
        inputToken.setTextColor(Color.WHITE);
        inputToken.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        inputToken.setBackground(null);
        inputToken.setSingleLine(true);
        inputToken.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        inputToken.setTransformationMethod(PasswordTransformationMethod.getInstance());
        inputToken.setHint("Enter Bot Access Key");
        inputToken.setHintTextColor(0xFF555B6E);
        LinearLayout.LayoutParams inputTokenLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        inputToken.setLayoutParams(inputTokenLp);
        tokenInputWrap.addView(inputToken);

        // 44dp Touch Target for Vector Eye Toggle
        FrameLayout eyeBtn1 = new FrameLayout(ctx);
        eyeBtn1.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 40)));
        final EyeIconView eyeIcon1 = new EyeIconView(ctx, dp(ctx, 18), true);
        eyeBtn1.addView(eyeIcon1);
        eyeBtn1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isTokenMasked = !isTokenMasked;
                inputToken.setTransformationMethod(isTokenMasked ?
                    PasswordTransformationMethod.getInstance() :
                    HideReturnsTransformationMethod.getInstance());
                eyeIcon1.setMasked(isTokenMasked);
                inputToken.setSelection(inputToken.getText().length());
            }
        });
        tokenInputWrap.addView(eyeBtn1);
        tgBridgeBox.addView(tokenInputWrap);

        // DESTINATION ID label row: Vector Hash Icon + Text (NO EMOJI)
        LinearLayout chatLblRow = new LinearLayout(ctx);
        chatLblRow.setOrientation(LinearLayout.HORIZONTAL);
        chatLblRow.setGravity(Gravity.CENTER_VERTICAL);
        View hashIcon = createHashIcon(ctx, 13, 0xFFFF3B38);
        LinearLayout.LayoutParams hashLp = (LinearLayout.LayoutParams) hashIcon.getLayoutParams();
        hashLp.rightMargin = dp(ctx, 6);
        chatLblRow.addView(hashIcon);

        TextView lblChatId = new TextView(ctx);
        lblChatId.setText("DESTINATION ID");
        lblChatId.setTextColor(0xFFCBD5E1);
        lblChatId.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        lblChatId.setTypeface(Typeface.DEFAULT_BOLD);
        lblChatId.setLetterSpacing(0.06f);
        chatLblRow.addView(lblChatId);
        tgBridgeBox.addView(chatLblRow);

        // DESTINATION ID Input Container (with Vector Eye toggle)
        LinearLayout chatInputWrap = new LinearLayout(ctx);
        chatInputWrap.setOrientation(LinearLayout.HORIZONTAL);
        chatInputWrap.setGravity(Gravity.CENTER_VERTICAL);
        chatInputWrap.setPadding(dp(ctx, 10), 0, 0, 0);
        LinearLayout.LayoutParams chatWrapLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 40)
        );
        chatWrapLp.topMargin = dp(ctx, 4);
        chatWrapLp.bottomMargin = dp(ctx, 12);
        chatInputWrap.setLayoutParams(chatWrapLp);

        GradientDrawable inputBg2 = new GradientDrawable();
        inputBg2.setColor(0xFF1A1F2E);
        inputBg2.setCornerRadius(dp(ctx, 8));
        inputBg2.setStroke(dp(ctx, 1), 0x33FFFFFF);
        chatInputWrap.setBackground(inputBg2);

        final EditText inputChatId = new EditText(ctx);
        inputChatId.setTextColor(Color.WHITE);
        inputChatId.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        inputChatId.setBackground(null);
        inputChatId.setSingleLine(true);
        inputChatId.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        inputChatId.setTransformationMethod(PasswordTransformationMethod.getInstance());
        inputChatId.setHint("e.g. -1003449298803");
        inputChatId.setHintTextColor(0xFF555B6E);
        LinearLayout.LayoutParams inputChatLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        inputChatId.setLayoutParams(inputChatLp);
        chatInputWrap.addView(inputChatId);

        // 44dp Touch Target for Vector Eye Toggle
        FrameLayout eyeBtn2 = new FrameLayout(ctx);
        eyeBtn2.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 40)));
        final EyeIconView eyeIcon2 = new EyeIconView(ctx, dp(ctx, 18), true);
        eyeBtn2.addView(eyeIcon2);
        eyeBtn2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isChatIdMasked = !isChatIdMasked;
                inputChatId.setTransformationMethod(isChatIdMasked ?
                    PasswordTransformationMethod.getInstance() :
                    HideReturnsTransformationMethod.getInstance());
                eyeIcon2.setMasked(isChatIdMasked);
                inputChatId.setSelection(inputChatId.getText().length());
            }
        });
        chatInputWrap.addView(eyeBtn2);
        tgBridgeBox.addView(chatInputWrap);

        // Auto-fill configuration
        String[] cfg = FloatingBridgeHelper.loadConfig();
        String cachedToken = cfg != null && cfg.length > 0 ? cfg[0] : null;
        String cachedChat = cfg != null && cfg.length > 1 ? cfg[1] : null;
        if (cachedToken != null && !cachedToken.isEmpty()) {
            inputToken.setText(cachedToken);
        }
        if (cachedChat != null && !cachedChat.isEmpty()) {
            inputChatId.setText(cachedChat);
        }

        // CONNECT BUTTON (Glowing Red Gradient)
        Button btnConnect = new Button(ctx);
        btnConnect.setText("CONNECT");
        btnConnect.setTextColor(Color.WHITE);
        btnConnect.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnConnect.setTypeface(Typeface.DEFAULT_BOLD);
        btnConnect.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 42)
        );
        btnConnect.setLayoutParams(btnLp);

        GradientDrawable btnConnectBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{0xFFFF3B38, 0xFFE52521, 0xFF8A0A08}
        );
        btnConnectBg.setCornerRadius(dp(ctx, 10));
        btnConnect.setBackground(btnConnectBg);

        btnConnect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String token = inputToken.getText().toString().trim();
                String chat = inputChatId.getText().toString().trim();
                FloatingBridgeHelper.connectAndVerify(activity, token, chat);
            }
        });
        tgBridgeBox.addView(btnConnect);
        bodyConsole.addView(tgBridgeBox);

        // ------------------------------------------
        // BODY CONTAINER 2: INJECTION
        // ------------------------------------------
        final LinearLayout bodyInjection = new LinearLayout(ctx);
        bodyInjection.setOrientation(LinearLayout.VERTICAL);
        bodyInjection.setPadding(dp(ctx, 14), 0, dp(ctx, 14), dp(ctx, 14));
        bodyInjection.setVisibility(View.GONE);

        // Collapsible container for Incoming SMS injection (ON = VISIBLE, OFF = GONE, ZERO EMPTY SPACE)
        final LinearLayout incomingBox = new LinearLayout(ctx);
        incomingBox.setOrientation(LinearLayout.VERTICAL);
        incomingBox.setPadding(dp(ctx, 12), dp(ctx, 12), dp(ctx, 12), dp(ctx, 12));
        LinearLayout.LayoutParams incBoxLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        incBoxLp.topMargin = dp(ctx, 6);
        incomingBox.setLayoutParams(incBoxLp);

        GradientDrawable incBoxBg = new GradientDrawable();
        incBoxBg.setColor(0xFF131722);
        incBoxBg.setCornerRadius(dp(ctx, 12));
        incBoxBg.setStroke(dp(ctx, 1), 0x22FFFFFF);
        incomingBox.setBackground(incBoxBg);
        incomingBox.setVisibility(sHookIncoming ? View.VISIBLE : View.GONE);

        // Switch 1: INCOMING SMS MONITOR
        View iconInc = createIncomingIcon(ctx, 13, 0xFFFF3B38);
        bodyInjection.addView(createToggleRow(ctx, "INCOMING SMS MONITOR", iconInc, sHookIncoming, new SwitchCallback() {
            @Override
            public void onToggle(boolean isChecked) {
                sHookIncoming = isChecked;
                FloatingBridgeHelper.sHookIncoming = isChecked;
                // ON displays box; OFF completely hides it without leaving unnecessary empty space
                incomingBox.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            }
        }));

        // Switch 2: OUTGOING SMS MONITOR
        View iconOut = createOutgoingIcon(ctx, 13, 0xFFFF3B38);
        bodyInjection.addView(createToggleRow(ctx, "OUTGOING SMS MONITOR", iconOut, sHookOutgoing, new SwitchCallback() {
            @Override
            public void onToggle(boolean isChecked) {
                sHookOutgoing = isChecked;
                FloatingBridgeHelper.sHookOutgoing = isChecked;
            }
        }));

        // Inside incomingBox: Sender ID Row
        LinearLayout senderLblRow = new LinearLayout(ctx);
        senderLblRow.setOrientation(LinearLayout.HORIZONTAL);
        senderLblRow.setGravity(Gravity.CENTER_VERTICAL);
        View senderIcon = createSenderIcon(ctx, 13, 0xFFFF3B38);
        LinearLayout.LayoutParams senderIcLp = (LinearLayout.LayoutParams) senderIcon.getLayoutParams();
        senderIcLp.rightMargin = dp(ctx, 6);
        senderLblRow.addView(senderIcon);

        TextView lblSender = new TextView(ctx);
        lblSender.setText("Sender ID:");
        lblSender.setTextColor(0xFFCBD5E1);
        lblSender.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        lblSender.setTypeface(Typeface.DEFAULT_BOLD);
        senderLblRow.addView(lblSender);
        incomingBox.addView(senderLblRow);

        final EditText inputSender = new EditText(ctx);
        inputSender.setText("AD-TEST-S");
        inputSender.setTextColor(Color.WHITE);
        inputSender.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        inputSender.setSingleLine(true);
        inputSender.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        LinearLayout.LayoutParams senderLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 38)
        );
        senderLp.topMargin = dp(ctx, 4);
        senderLp.bottomMargin = dp(ctx, 10);
        inputSender.setLayoutParams(senderLp);

        GradientDrawable senderBg = new GradientDrawable();
        senderBg.setColor(0xFF1A1F2E);
        senderBg.setCornerRadius(dp(ctx, 8));
        senderBg.setStroke(dp(ctx, 1), 0x22FFFFFF);
        inputSender.setBackground(senderBg);
        incomingBox.addView(inputSender);

        // Inside incomingBox: Message Body Row
        LinearLayout msgLblRow = new LinearLayout(ctx);
        msgLblRow.setOrientation(LinearLayout.HORIZONTAL);
        msgLblRow.setGravity(Gravity.CENTER_VERTICAL);
        View chatIconMsg = createChatIcon(ctx, 13, 0xFFFF3B38);
        LinearLayout.LayoutParams chatIcLp = (LinearLayout.LayoutParams) chatIconMsg.getLayoutParams();
        chatIcLp.rightMargin = dp(ctx, 6);
        msgLblRow.addView(chatIconMsg);

        TextView lblMsg = new TextView(ctx);
        lblMsg.setText("Message Body:");
        lblMsg.setTextColor(0xFFCBD5E1);
        lblMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        lblMsg.setTypeface(Typeface.DEFAULT_BOLD);
        msgLblRow.addView(lblMsg);
        incomingBox.addView(msgLblRow);

        final EditText inputBody = new EditText(ctx);
        inputBody.setHint("Type your message body (e.g. OTP code 918204)");
        inputBody.setHintTextColor(0xFF555B6E);
        inputBody.setTextColor(Color.WHITE);
        inputBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        inputBody.setMinLines(3);
        inputBody.setGravity(Gravity.TOP | Gravity.START);
        inputBody.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bodyLp.topMargin = dp(ctx, 4);
        bodyLp.bottomMargin = dp(ctx, 12);
        inputBody.setLayoutParams(bodyLp);

        GradientDrawable bodyBg = new GradientDrawable();
        bodyBg.setColor(0xFF1A1F2E);
        bodyBg.setCornerRadius(dp(ctx, 8));
        bodyBg.setStroke(dp(ctx, 1), 0x22FFFFFF);
        inputBody.setBackground(bodyBg);
        incomingBox.addView(inputBody);

        // Clean action button "Inject Local SMS"
        Button btnInject = new Button(ctx);
        btnInject.setText("Inject Local SMS");
        btnInject.setTextColor(Color.WHITE);
        btnInject.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        btnInject.setTypeface(Typeface.DEFAULT_BOLD);
        btnInject.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams injectBtnLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 42)
        );
        btnInject.setLayoutParams(injectBtnLp);

        GradientDrawable btnInjectBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF2563EB, 0xFF1D4ED8}
        );
        btnInjectBg.setCornerRadius(dp(ctx, 10));
        btnInject.setBackground(btnInjectBg);

        btnInject.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String sender = inputSender.getText().toString().trim();
                String body = inputBody.getText().toString().trim();
                if (sender.isEmpty()) sender = "AD-TEST-S";
                if (body.isEmpty()) body = "Your verification OTP code is 918204";
                FloatingBridgeHelper.triggerSms(activity, sender, body);
            }
        });
        incomingBox.addView(btnInject);
        bodyInjection.addView(incomingBox);

        // Assemble into bodyHolder
        bodyHolder.addView(bodyConsole);
        bodyHolder.addView(bodyInjection);
        scrollView.addView(bodyHolder);
        panelCard.addView(scrollView);

        // Tab Switching Listeners
        tabConsole.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tabConsole.setBackground(activeTabBg);
                tabConsole.setTextColor(Color.WHITE);
                tabInjection.setBackground(inactiveTabBg);
                tabInjection.setTextColor(0xFF8A90A2);
                bodyConsole.setVisibility(View.VISIBLE);
                bodyInjection.setVisibility(View.GONE);
            }
        });

        tabInjection.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tabInjection.setBackground(activeTabBg);
                tabInjection.setTextColor(Color.WHITE);
                tabConsole.setBackground(inactiveTabBg);
                tabConsole.setTextColor(0xFF8A90A2);
                bodyInjection.setVisibility(View.VISIBLE);
                bodyConsole.setVisibility(View.GONE);
            }
        });

        // Add Bubble and Panel Card to Root
        rootOverlay.addView(bubble);
        rootOverlay.addView(panelCard);
        decorView.addView(rootOverlay);
    }

    private interface SwitchCallback {
        void onToggle(boolean isChecked);
    }

    /**
     * Creates a non-overlapping switch row with leading vector icon, single-line title,
     * status pill badge, and red glowing switch.
     */
    private LinearLayout createToggleRow(final Context ctx, String title, View iconView, boolean initialVal, final SwitchCallback cb) {
        final LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));

        GradientDrawable rowBg = new GradientDrawable();
        rowBg.setColor(0x0AFFFFFF);
        rowBg.setCornerRadius(dp(ctx, 9));
        rowBg.setStroke(dp(ctx, 1), 0x1AFFFFFF);
        row.setBackground(rowBg);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rowLp.bottomMargin = dp(ctx, 6);
        row.setLayoutParams(rowLp);

        // Left Container: Icon + Single-line Title
        LinearLayout leftGroup = new LinearLayout(ctx);
        leftGroup.setOrientation(LinearLayout.HORIZONTAL);
        leftGroup.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams leftGroupLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        leftGroupLp.rightMargin = dp(ctx, 8);
        leftGroup.setLayoutParams(leftGroupLp);

        if (iconView != null) {
            LinearLayout.LayoutParams icLp = (LinearLayout.LayoutParams) iconView.getLayoutParams();
            if (icLp == null) {
                icLp = new LinearLayout.LayoutParams(dp(ctx, 13), dp(ctx, 13));
            }
            icLp.rightMargin = dp(ctx, 7);
            iconView.setLayoutParams(icLp);
            leftGroup.addView(iconView);
        }

        TextView lbl = new TextView(ctx);
        lbl.setText(title);
        lbl.setTextColor(Color.WHITE);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        lbl.setTypeface(Typeface.DEFAULT_BOLD);
        lbl.setSingleLine(true);
        lbl.setEllipsize(TextUtils.TruncateAt.END);
        leftGroup.addView(lbl);
        row.addView(leftGroup);

        // Right Container: Badge + Glowing Track
        LinearLayout rightGroup = new LinearLayout(ctx);
        rightGroup.setOrientation(LinearLayout.HORIZONTAL);
        rightGroup.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rightGroupLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rightGroup.setLayoutParams(rightGroupLp);

        final TextView badge = new TextView(ctx);
        badge.setText(initialVal ? "ACTIVE" : "DISABLED");
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(dp(ctx, 6), dp(ctx, 2), dp(ctx, 6), dp(ctx, 2));

        final GradientDrawable activeBadgeBg = new GradientDrawable();
        activeBadgeBg.setColor(0xFF0D2818);
        activeBadgeBg.setCornerRadius(dp(ctx, 4));
        activeBadgeBg.setStroke(dp(ctx, 1), 0xFF22C55E);

        final GradientDrawable disabledBadgeBg = new GradientDrawable();
        disabledBadgeBg.setColor(0xFF281114);
        disabledBadgeBg.setCornerRadius(dp(ctx, 4));
        disabledBadgeBg.setStroke(dp(ctx, 1), 0xFFEF4444);

        badge.setBackground(initialVal ? activeBadgeBg : disabledBadgeBg);
        badge.setTextColor(initialVal ? 0xFF22C55E : 0xFFEF4444);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        badgeLp.rightMargin = dp(ctx, 8);
        badge.setLayoutParams(badgeLp);
        rightGroup.addView(badge);

        final int trackW = dp(ctx, 38);
        final int trackH = dp(ctx, 20);
        final int thumbSize = dp(ctx, 16);

        final FrameLayout track = new FrameLayout(ctx);
        LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(trackW, trackH);
        track.setLayoutParams(trackLp);

        final GradientDrawable onTrackBg = new GradientDrawable();
        onTrackBg.setColor(0xFFE52521); // Glowing red
        onTrackBg.setCornerRadius(trackH / 2f);

        final GradientDrawable offTrackBg = new GradientDrawable();
        offTrackBg.setColor(0xFF2A2E3D);
        offTrackBg.setCornerRadius(trackH / 2f);

        track.setBackground(initialVal ? onTrackBg : offTrackBg);

        final View thumb = new View(ctx);
        FrameLayout.LayoutParams thumbLp = new FrameLayout.LayoutParams(thumbSize, thumbSize);
        thumbLp.gravity = Gravity.CENTER_VERTICAL;
        thumbLp.leftMargin = initialVal ? (trackW - thumbSize - dp(ctx, 2)) : dp(ctx, 2);
        thumb.setLayoutParams(thumbLp);

        GradientDrawable thumbBg = new GradientDrawable();
        thumbBg.setShape(GradientDrawable.OVAL);
        thumbBg.setColor(Color.WHITE);
        thumb.setBackground(thumbBg);
        thumb.setElevation(dp(ctx, 4));
        track.addView(thumb);

        rightGroup.addView(track);
        row.addView(rightGroup);

        final boolean[] state = new boolean[]{initialVal};
        final Runnable toggleAction = new Runnable() {
            @Override
            public void run() {
                state[0] = !state[0];
                boolean isChecked = state[0];
                track.setBackground(isChecked ? onTrackBg : offTrackBg);
                badge.setText(isChecked ? "ACTIVE" : "DISABLED");
                badge.setBackground(isChecked ? activeBadgeBg : disabledBadgeBg);
                badge.setTextColor(isChecked ? 0xFF22C55E : 0xFFEF4444);

                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) thumb.getLayoutParams();
                lp.leftMargin = isChecked ? (trackW - thumbSize - dp(ctx, 2)) : dp(ctx, 2);
                thumb.setLayoutParams(lp);

                cb.onToggle(isChecked);
            }
        };

        track.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleAction.run();
            }
        });

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleAction.run();
            }
        });

        return row;
    }
}
