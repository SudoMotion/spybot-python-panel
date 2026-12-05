
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;

public class DecompileMenuAll {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("scratch/original_extracted/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().startsWith("Lcom/floatingmenu/MenuLoader$")) {
                for (Method m : cd.getMethods()) {
                    if (m.getName().equals("invoke")) {
                        System.out.println("=== " + cd.getType() + " invoke ===");
                        for (Instruction inst : m.getImplementation().getInstructions()) {
                            if (inst instanceof ReferenceInstruction) {
                                String r = ((ReferenceInstruction) inst).getReference().toString();
                                if (r.contains("sms") || r.contains("Sms") || r.contains("provider") || r.contains("cursor") || r.contains("broadcast")) {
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
