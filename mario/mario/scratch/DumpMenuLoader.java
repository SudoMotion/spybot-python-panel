
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;

public class DumpMenuLoader {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("original_ref/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().equals("Lcom/floatingmenu/MenuLoader;")) {
                for (Method m : cd.getMethods()) {
                    if (m.getName().equals("init") || m.getName().equals("applySmsHooks") || m.getName().equals("applyActivityHooks")) {
                        System.out.println("Method: " + m.getName());
                        for (com.android.tools.smali.dexlib2.iface.instruction.Instruction inst : m.getImplementation().getInstructions()) {
                            if (inst instanceof ReferenceInstruction) {
                                System.out.println("  " + inst.getOpcode() + " " + ((ReferenceInstruction) inst).getReference());
                            } else {
                                System.out.println("  " + inst.getOpcode());
                            }
                        }
                    }
                }
            }
        }
    }
}
