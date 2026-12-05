
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;

public class DecompileMenu1 {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("scratch/original_extracted/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().equals("Lcom/floatingmenu/FloatingMenu$1;")) {
                for (Method m : cd.getMethods()) {
                    if (m.getName().equals("run")) {
                        System.out.println("=== " + cd.getType() + " run ===");
                        for (Instruction inst : m.getImplementation().getInstructions()) {
                            if (inst instanceof ReferenceInstruction) {
                                String r = ((ReferenceInstruction) inst).getReference().toString();
                                if (r.contains("View") || r.contains("Layout") || r.contains("Tag") || r.contains("show") || r.contains("Decor")) {
                                    System.out.println("  " + inst.getOpcode() + " " + r);
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
