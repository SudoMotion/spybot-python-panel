package com.mario.build;

import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.MethodImplementation;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21c;
import com.android.tools.smali.dexlib2.iface.reference.Reference;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction21c;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class TestPatcher {
    public static void main(String[] args) throws Exception {
        DexFile dexFile = DexFileFactory.loadDexFile("backups/backup_phase02/original_ref/classes.dex", Opcodes.getDefault());

        DexRewriter rewriter = new DexRewriter(new RewriterModule() {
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
        DexPool.writeTo("scratch/test_dnt.dex", rewritten);
        System.out.println("SUCCESS: Wrote scratch/test_dnt.dex");
    }

    private static String cleanGlobalString(String s) {
        if (s == null) return s;
        if (s.equals("CONSOLE")) return "LIVE CONSOLE";
        if (s.equals("INJECTIONS")) return "INJECTION";
        if (s.equals("TG BINDING")) return "REMOTE NOTIF";
        if (s.equals(" RESTRICTED")) return " DIAGNOSTICS";
        if (s.equals("Show App Info")) return "APP INFO";
        if (s.equals("Hook SMS & Sender ID")) return "INCOMING SMS MONITOR";
        if (s.equals("Intercept Outgoing SMS")) return "OUTGOING SMS MONITOR";
        if (s.equals("Configure Telegram bot credentials to forward blocked outgoing SMS automatically.")) return "Telegram Remote Notification Bridge";
        if (s.equals("Telegram Bot Token:")) return "BOT ACCESS KEY";
        if (s.equals("Telegram Chat ID:")) return "DESTINATION ID";
        if (s.equals("Test Binding")) return "CONNECT";
        if (s.equals("e.g. 123456789:ABCdefGhI...")) return "Enter Bot Access Key";
        if (s.equals("e.g. 987654321 or -100123456")) return "e.g. -1003449298803";
        if (s.equals("Binding Successful, Sending Test Message!")) return "Connected Successfully, Sending Test Notification!";
        if (s.equals("ZInject • Runtime Injection Engine")) return "M A R I O";
        if (s.equals("ZInject • Runtime Injection Engine Powered By @AsliPeller")) return "";
        if (s.equals("@AsliPeller")) return "";
        if (s.contains("ZInject • Runtime Injection Engine Binding Successful")) return s.replace("ZInject • Runtime Injection Engine Binding Successful", "Binding Successful");
        if (s.contains("ZInject")) return s.replace("ZInject", "MARIO");
        if (s.contains("@MARIO_CORE")) return "";
        if (s.contains("Runtime Injection Engine")) return "M A R I O";
        if (s.contains("System Runtime Engine")) return "M A R I O";
        return s;
    }
}
