package com.floatingmenu;

import android.app.Activity;

/**
 * Enterprise Dalvik Floating Window Overlay for MARIO CORE.
 * Inherits from and delegates to FloatingWindowController.
 * Preserves exact binary and bytecode compatibility with DexCleanPatcher,
 * classes.dex rewritten entry points, and test suites.
 */
public class FloatingMenuOverlay extends FloatingWindowController {
    public FloatingMenuOverlay(Activity activity) {
        super(activity);
    }
}
