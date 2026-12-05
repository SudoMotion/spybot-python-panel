
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;

public class DumpSms2 {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("original_ref/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().contains("SmsBroadcaster")) {
                for (Method m : cd.getMethods()) {
                    if (m.getName().equals("main")) {
                        System.out.println("Method: " + m.getName() + " params: " + m.getParameters());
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
