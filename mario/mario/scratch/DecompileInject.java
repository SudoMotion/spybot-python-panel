
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;

public class DecompileInject {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("scratch/original_extracted/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().equals("Lcom/floatingmenu/FloatingMenu;")) {
                for (Method m : cd.getMethods()) {
                    if (m.getName().contains("inject") || m.getName().contains("Broadcast")) {
                        System.out.println("=== " + m.getName() + " ===");
                        for (Instruction inst : m.getImplementation().getInstructions()) {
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
