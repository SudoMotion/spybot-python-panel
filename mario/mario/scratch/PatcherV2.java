import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.MethodImplementation;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation;
import com.android.tools.smali.dexlib2.immutable.instruction.*;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PatcherV2 {
    public static void main(String[] args) throws Exception {
        File inFile = new File("scratch/merged_out/classes.dex");
        File outFile = new File("scratch/patched.dex");

        DexFile dexFile = DexFileFactory.loadDexFile(inFile.getAbsolutePath(), Opcodes.getDefault());

        DexRewriter rewriter = new DexRewriter(new RewriterModule() {
            @Override
            public Rewriter<Method> getMethodRewriter(Rewriters rewriters) {
                return new MethodRewriter(rewriters) {
                    @Override
                    public Method rewrite(Method method) {
                        String definingClass = method.getDefiningClass();
                        String name = method.getName();

                        // 1. Rewrite FloatingMenu.loadTelegramConfig()[Ljava/lang/String;
                        if (definingClass.equals("Lcom/floatingmenu/FloatingMenu;") && name.equals("loadTelegramConfig")) {
                            System.out.println("Rewriting FloatingMenu.loadTelegramConfig()...");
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
                            System.out.println("Rewriting FloatingMenu$1$10.onClick()...");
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
        });

        DexFile rewritten = rewriter.getDexFileRewriter().rewrite(dexFile);
        DexPool.writeTo(outFile.getAbsolutePath(), rewritten);
        System.out.println("SUCCESS: Recompiled DEX written to " + outFile.getAbsolutePath());
    }
}
