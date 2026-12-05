
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;

public class DecompileMenu3 {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("scratch/original_extracted/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().equals("Lcom/floatingmenu/MenuLoader$3;")) {
                System.out.println("=== " + cd.getType() + " ===");
                for (Method m : cd.getMethods()) {
                    System.out.println("  Method: " + m.getName());
                    if (m.getImplementation() != null) {
                        for (Instruction inst : m.getImplementation().getInstructions()) {
                            if (inst instanceof ReferenceInstruction) {
                                System.out.println("    " + inst.getOpcode() + " " + ((ReferenceInstruction) inst).getReference());
                            } else {
                                System.out.println("    " + inst.getOpcode());
                            }
                        }
                    }
                }
            }
        }
    }
}
