
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;

public class FindCallers {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("scratch/original_extracted/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            for (Method m : cd.getMethods()) {
                if (m.getImplementation() != null) {
                    for (Instruction inst : m.getImplementation().getInstructions()) {
                        if (inst instanceof ReferenceInstruction) {
                            String ref = ((ReferenceInstruction) inst).getReference().toString();
                            if (ref.contains("forwardSmsToTelegram")) {
                                System.out.println("Caller: " + cd.getType() + " -> " + m.getName() + " calls " + ref);
                            }
                        }
                    }
                }
            }
        }
    }
}
