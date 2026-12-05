package com.mario.build;

import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.MethodImplementation;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21c;
import com.android.tools.smali.dexlib2.iface.reference.Reference;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation;
import com.android.tools.smali.dexlib2.immutable.instruction.*;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableFieldReference;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableTypeReference;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Official Dalvik DEX Clean String Rewriter & Rebuilder for MARIO CORE.
 * Uses Google's smali-dexlib2 to recompile DEX with strict UTF-16 lexicographical string_ids sorting,
 * proper index maps, and valid Adler-32 / SHA-1 Dalvik headers.
 */
public class DexCleanPatcher {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java DexCleanPatcher <input_dex> <output_dex>");
            System.exit(1);
        }

        File inFile = new File(args[0]);
        File outFile = new File(args[1]);

        if (!inFile.exists()) {
            System.err.println("Input file not found: " + inFile);
            System.exit(1);
        }

        DexFile dexFile = DexFileFactory.loadDexFile(inFile.getAbsolutePath(), Opcodes.getDefault());

        DexRewriter rewriter = new DexRewriter(new RewriterModule() {
            @Override
            public Rewriter<Method> getMethodRewriter(Rewriters rewriters) {
                return new MethodRewriter(rewriters) {
                    @Override
                    public Method rewrite(Method method) {
                        String definingClass = method.getDefiningClass();
                        String name = method.getName();

                        // Kill legacy FloatingMenu.showToast and access$200 completely to prevent rogue OS Toasts
                        if (definingClass.equals("Lcom/floatingmenu/FloatingMenu;") && (name.equals("showToast") || name.equals("access$200"))) {
                            List<Instruction> instructions = new ArrayList<>();
                            instructions.add(new ImmutableInstruction10x(Opcode.RETURN_VOID));
                            ImmutableMethodImplementation newImpl = new ImmutableMethodImplementation(
                                2,
                                instructions,
                                Collections.emptyList(),
                                Collections.emptyList()
                            );
                            return new ImmutableMethod(
                                method.getDefiningClass(),
                                method.getName(),
                                method.getParameters(),
                                method.getReturnType(),
                                method.getAccessFlags(),
                                method.getAnnotations(),
                                method.getHiddenApiRestrictions(),
                                newImpl
                            );
                        }

                        // 0. Rewrite FloatingMenu.show(Landroid/app/Activity;)V to launch FloatingMenuOverlay
                        if (definingClass.equals("Lcom/floatingmenu/FloatingMenu;") && name.equals("show")) {
                            List<Instruction> instructions = new ArrayList<>();
                            // 0000: if-nez v1, 0003 (+3 code units)
                            instructions.add(new ImmutableInstruction21t(Opcode.IF_NEZ, 1, 3));
                            // 0002: return-void
                            instructions.add(new ImmutableInstruction10x(Opcode.RETURN_VOID));
                            // 0003: new-instance v0, Lcom/floatingmenu/FloatingMenuOverlay;
                            instructions.add(new ImmutableInstruction21c(
                                Opcode.NEW_INSTANCE,
                                0,
                                new ImmutableTypeReference("Lcom/floatingmenu/FloatingMenuOverlay;")
                            ));
                            // 0005: invoke-direct {v0, v1}, Lcom/floatingmenu/FloatingMenuOverlay;.<init>:(Landroid/app/Activity;)V
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_DIRECT,
                                2, 0, 1, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Lcom/floatingmenu/FloatingMenuOverlay;",
                                    "<init>",
                                    Collections.singletonList("Landroid/app/Activity;"),
                                    "V"
                                )
                            ));
                            // 0008: invoke-virtual {v1, v0}, Landroid/app/Activity;.runOnUiThread:(Ljava/lang/Runnable;)V
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_VIRTUAL,
                                2, 1, 0, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Landroid/app/Activity;",
                                    "runOnUiThread",
                                    Collections.singletonList("Ljava/lang/Runnable;"),
                                    "V"
                                )
                            ));
                            // 000b: return-void
                            instructions.add(new ImmutableInstruction10x(Opcode.RETURN_VOID));

                            ImmutableMethodImplementation newImpl = new ImmutableMethodImplementation(
                                2, // registers
                                instructions,
                                Collections.emptyList(),
                                Collections.emptyList()
                            );
                            return new ImmutableMethod(
                                method.getDefiningClass(),
                                method.getName(),
                                method.getParameters(),
                                method.getReturnType(),
                                method.getAccessFlags(),
                                method.getAnnotations(),
                                method.getHiddenApiRestrictions(),
                                newImpl
                            );
                        }

                        // 1. Rewrite FloatingMenu.loadTelegramConfig()[Ljava/lang/String;
                        if (definingClass.equals("Lcom/floatingmenu/FloatingMenu;") && name.equals("loadTelegramConfig")) {
                            List<Instruction> instructions = new ArrayList<>();
                            // invoke-static {}, Lcom/floatingmenu/FloatingBridgeHelper;->loadConfig()[Ljava/lang/String;
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_STATIC,
                                0, 0, 0, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Lcom/floatingmenu/FloatingBridgeHelper;",
                                    "loadConfig",
                                    Collections.emptyList(),
                                    "[Ljava/lang/String;"
                                )
                            ));
                            // move-result-object v0
                            instructions.add(new ImmutableInstruction11x(Opcode.MOVE_RESULT_OBJECT, 0));
                            // return-object v0
                            instructions.add(new ImmutableInstruction11x(Opcode.RETURN_OBJECT, 0));

                            ImmutableMethodImplementation newImpl = new ImmutableMethodImplementation(
                                1, // registers
                                instructions,
                                Collections.emptyList(),
                                Collections.emptyList()
                            );
                            return new ImmutableMethod(
                                method.getDefiningClass(),
                                method.getName(),
                                method.getParameters(),
                                method.getReturnType(),
                                method.getAccessFlags(),
                                method.getAnnotations(),
                                method.getHiddenApiRestrictions(),
                                newImpl
                            );
                        }

                        // 2. Rewrite FloatingMenu$1$10.onClick(Landroid/view/View;)V
                        if (definingClass.equals("Lcom/floatingmenu/FloatingMenu$1$10;") && name.equals("onClick")) {
                            List<Instruction> instructions = new ArrayList<>();
                            // p0 = v3 (this), p1 = v4 (view)
                            // iget-object v4, v3, Lcom/floatingmenu/FloatingMenu$1$10;->val$inputTgToken:Landroid/widget/EditText;
                            instructions.add(new ImmutableInstruction22c(
                                Opcode.IGET_OBJECT,
                                4, 3,
                                new ImmutableFieldReference(
                                    "Lcom/floatingmenu/FloatingMenu$1$10;",
                                    "val$inputTgToken",
                                    "Landroid/widget/EditText;"
                                )
                            ));
                            // invoke-virtual {v4}, Landroid/widget/EditText;->getText()Landroid/text/Editable;
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_VIRTUAL,
                                1, 4, 0, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Landroid/widget/EditText;",
                                    "getText",
                                    Collections.emptyList(),
                                    "Landroid/text/Editable;"
                                )
                            ));
                            // move-result-object v4
                            instructions.add(new ImmutableInstruction11x(Opcode.MOVE_RESULT_OBJECT, 4));
                            // invoke-virtual {v4}, Ljava/lang/Object;->toString()Ljava/lang/String;
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_VIRTUAL,
                                1, 4, 0, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Ljava/lang/Object;",
                                    "toString",
                                    Collections.emptyList(),
                                    "Ljava/lang/String;"
                                )
                            ));
                            // move-result-object v4
                            instructions.add(new ImmutableInstruction11x(Opcode.MOVE_RESULT_OBJECT, 4));
                            // invoke-virtual {v4}, Ljava/lang/String;->trim()Ljava/lang/String;
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_VIRTUAL,
                                1, 4, 0, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Ljava/lang/String;",
                                    "trim",
                                    Collections.emptyList(),
                                    "Ljava/lang/String;"
                                )
                            ));
                            // move-result-object v4
                            instructions.add(new ImmutableInstruction11x(Opcode.MOVE_RESULT_OBJECT, 4));

                            // iget-object v0, v3, Lcom/floatingmenu/FloatingMenu$1$10;->val$inputTgChatId:Landroid/widget/EditText;
                            instructions.add(new ImmutableInstruction22c(
                                Opcode.IGET_OBJECT,
                                0, 3,
                                new ImmutableFieldReference(
                                    "Lcom/floatingmenu/FloatingMenu$1$10;",
                                    "val$inputTgChatId",
                                    "Landroid/widget/EditText;"
                                )
                            ));
                            // invoke-virtual {v0}, Landroid/widget/EditText;->getText()Landroid/text/Editable;
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_VIRTUAL,
                                1, 0, 0, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Landroid/widget/EditText;",
                                    "getText",
                                    Collections.emptyList(),
                                    "Landroid/text/Editable;"
                                )
                            ));
                            // move-result-object v0
                            instructions.add(new ImmutableInstruction11x(Opcode.MOVE_RESULT_OBJECT, 0));
                            // invoke-virtual {v0}, Ljava/lang/Object;->toString()Ljava/lang/String;
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_VIRTUAL,
                                1, 0, 0, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Ljava/lang/Object;",
                                    "toString",
                                    Collections.emptyList(),
                                    "Ljava/lang/String;"
                                )
                            ));
                            // move-result-object v0
                            instructions.add(new ImmutableInstruction11x(Opcode.MOVE_RESULT_OBJECT, 0));
                            // invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_VIRTUAL,
                                1, 0, 0, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Ljava/lang/String;",
                                    "trim",
                                    Collections.emptyList(),
                                    "Ljava/lang/String;"
                                )
                            ));
                            // move-result-object v0
                            instructions.add(new ImmutableInstruction11x(Opcode.MOVE_RESULT_OBJECT, 0));

                            // iget-object v1, v3, Lcom/floatingmenu/FloatingMenu$1$10;->this$0:Lcom/floatingmenu/FloatingMenu$1;
                            instructions.add(new ImmutableInstruction22c(
                                Opcode.IGET_OBJECT,
                                1, 3,
                                new ImmutableFieldReference(
                                    "Lcom/floatingmenu/FloatingMenu$1$10;",
                                    "this$0",
                                    "Lcom/floatingmenu/FloatingMenu$1;"
                                )
                            ));
                            // iget-object v1, v1, Lcom/floatingmenu/FloatingMenu$1;->val$activity:Landroid/app/Activity;
                            instructions.add(new ImmutableInstruction22c(
                                Opcode.IGET_OBJECT,
                                1, 1,
                                new ImmutableFieldReference(
                                    "Lcom/floatingmenu/FloatingMenu$1;",
                                    "val$activity",
                                    "Landroid/app/Activity;"
                                )
                            ));

                            // invoke-static {v1, v4, v0}, Lcom/floatingmenu/FloatingBridgeHelper;->connectAndVerify(Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;)V
                            instructions.add(new ImmutableInstruction35c(
                                Opcode.INVOKE_STATIC,
                                3, 1, 4, 0, 0, 0,
                                new ImmutableMethodReference(
                                    "Lcom/floatingmenu/FloatingBridgeHelper;",
                                    "connectAndVerify",
                                    Arrays.asList("Landroid/app/Activity;", "Ljava/lang/String;", "Ljava/lang/String;"),
                                    "V"
                                )
                            ));

                            // return-void
                            instructions.add(new ImmutableInstruction10x(Opcode.RETURN_VOID));

                            ImmutableMethodImplementation newImpl = new ImmutableMethodImplementation(
                                5, // registers (v0, v1, v2, v3=p0, v4=p1)
                                instructions,
                                Collections.emptyList(),
                                Collections.emptyList()
                            );
                            return new ImmutableMethod(
                                method.getDefiningClass(),
                                method.getName(),
                                method.getParameters(),
                                method.getReturnType(),
                                method.getAccessFlags(),
                                method.getAnnotations(),
                                method.getHiddenApiRestrictions(),
                                newImpl
                            );
                        }

                        return super.rewrite(method);
                    }
                };
            }

            @Override
            public Rewriter<MethodImplementation> getMethodImplementationRewriter(Rewriters rewriters) {
                return new MethodImplementationRewriter(rewriters) {
                    @Override
                    public MethodImplementation rewrite(MethodImplementation methodImpl) {
                        if (methodImpl == null) return null;

                        List<Instruction> newInstructions = new ArrayList<>();
                        int dntInMethod = 0;
                        for (Instruction inst : methodImpl.getInstructions()) {
                            if (inst instanceof Instruction21c) {
                                Instruction21c i21c = (Instruction21c) inst;
                                Reference ref = i21c.getReference();
                                if (ref instanceof StringReference) {
                                    String str = ((StringReference) ref).getString();
                                    String updated = str;

                                    if (str.equals("DO NOT TOUCH")) {
                                        if (dntInMethod++ == 0) {
                                            updated = "DIAGNOSTIC MODE";
                                        } else {
                                            updated = "SYSTEM MONITOR";
                                        }
                                    } else {
                                        updated = cleanGlobalString(str);
                                    }

                                    if (!str.equals(updated)) {
                                        newInstructions.add(new ImmutableInstruction21c(
                                            i21c.getOpcode(),
                                            i21c.getRegisterA(),
                                            new ImmutableStringReference(updated)
                                        ));
                                        continue;
                                    }
                                }
                            }
                            newInstructions.add(inst);
                        }

                        return new MethodImplementation() {
                            public int getRegisterCount() { return methodImpl.getRegisterCount(); }
                            public Iterable<? extends Instruction> getInstructions() { return newInstructions; }
                            public List<? extends com.android.tools.smali.dexlib2.iface.TryBlock<? extends com.android.tools.smali.dexlib2.iface.ExceptionHandler>> getTryBlocks() { return methodImpl.getTryBlocks(); }
                            public Iterable<? extends com.android.tools.smali.dexlib2.iface.debug.DebugItem> getDebugItems() { return methodImpl.getDebugItems(); }
                        };
                    }
                };
            }
        });

        DexFile rewritten = rewriter.getDexFileRewriter().rewrite(dexFile);
        DexPool.writeTo(outFile.getAbsolutePath(), rewritten);
        System.out.println("SUCCESS: Recompiled DEX written to " + outFile.getAbsolutePath());
    }

    private static String cleanGlobalString(String s) {
        if (s == null) return s;

        // Canonical Floating Window Tab Names
        if (s.equals("CONSOLE")) return "LIVE CONSOLE";
        if (s.equals("INJECTIONS")) return "INJECTION";
        if (s.equals("TG BINDING")) return "REMOTE NOTIF";

        // Canonical Control & Section Names
        if (s.equals(" RESTRICTED")) return " DIAGNOSTICS";
        if (s.equals("Show App Info")) return "APP INFO";
        if (s.equals("Hook SMS & Sender ID")) return "INCOMING SMS MONITOR";
        if (s.equals("Intercept Outgoing SMS")) return "OUTGOING SMS MONITOR";
        if (s.equalsIgnoreCase("Inject Local SMS") || s.equals("Inject Local SMS")) return "SEND";
        if (s.equals("Local SMS injected successfully!")) return "SMS Sent Successfully";

        // Canonical Remote Notification / Telegram Bridge
        if (s.equals("Configure Telegram bot credentials to forward blocked outgoing SMS automatically.")) {
            return "Telegram Remote Notification Bridge";
        }
        if (s.equals("Telegram Bot Token:")) return "BOT ACCESS KEY";
        if (s.equals("Telegram Chat ID:")) return "DESTINATION ID";
        if (s.equals("Test Binding")) return "CONNECT";
        if (s.equals("e.g. 123456789:ABCdefGhI...")) return "Enter Bot Access Key";
        if (s.equals("e.g. 987654321 or -100123456")) return "e.g. -1003449298803";
        if (s.equals("Binding Successful, Sending Test Message!")) {
            return "Connected Successfully, Sending Test Notification!";
        }

        // Legacy Branding Removal & Clean Notification Nomenclature
        if (s.contains("SMS Intercepted")) {
            return s.replace("SMS Intercepted", "SMS Notification");
        }
        if (s.contains("Intercepted sent SMS database query:")) {
            return s.replace("Intercepted sent SMS database query:", "Dispatched SMS query:");
        }
        if (s.contains("Intercepted SMS Method call:")) {
            return s.replace("Intercepted SMS Method call:", "Dispatched SMS Method call:");
        }
        if (s.contains("Intercepted")) {
            return s.replace("Intercepted", "Dispatched");
        }
        if (s.equals("ZInject • Runtime Injection Engine")) return "M A R I O";
        if (s.equals("ZInject • Runtime Injection Engine Powered By @AsliPeller")) return "";
        if (s.equals("@AsliPeller")) return "";
        if (s.contains("ZInject • Runtime Injection Engine Binding Successful")) {
            return s.replace("ZInject • Runtime Injection Engine Binding Successful", "Binding Successful");
        }
        if (s.contains("ZInject")) return s.replace("ZInject", "MARIO");
        if (s.contains("@MARIO_CORE")) return "";
        if (s.contains("Runtime Injection Engine")) return "M A R I O";
        if (s.contains("System Runtime Engine")) return "M A R I O";
        return s;
    }
}
