
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;

public class DecompileOriginal {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("scratch/original_extracted/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            String cname = cd.getType();
            if (cname.contains("FloatingMenu") && !cname.contains("FloatingMenuOverlay")) {
                for (Method m : cd.getMethods()) {
                    if (m.getName().contains("Telegram") || m.getName().contains("Sms") || m.getName().contains("forward") || m.getName().contains("send")) {
                        System.out.println("=== " + cname + " -> " + m.getName() + " ===");
                        if (m.getImplementation() != null) {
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
}
