
package com.mario.build;
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.MethodImplementation;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21c;
import com.android.tools.smali.dexlib2.iface.reference.Reference;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;

public class DebugDnt {
    public static void main(String[] args) throws Exception {
        DexFile dexFile = DexFileFactory.loadDexFile("original_ref/classes.dex", Opcodes.getDefault());
        for (var clazz : dexFile.getClasses()) {
            for (Method m : clazz.getMethods()) {
                MethodImplementation impl = m.getImplementation();
                if (impl == null) continue;
                for (Instruction inst : impl.getInstructions()) {
                    if (inst instanceof Instruction21c) {
                        Reference ref = ((Instruction21c) inst).getReference();
                        if (ref instanceof StringReference) {
                            String s = ((StringReference) ref).getString();
                            if (s.equals("DO NOT TOUCH")) {
                                System.out.println("Found in: " + clazz.getType() + " -> " + m.getName() + " : " + inst);
                            }
                        }
                    }
                }
            }
        }
    }
}
