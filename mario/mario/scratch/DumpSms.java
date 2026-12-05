
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import java.io.File;

public class DumpSms {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("original_ref/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().contains("SmsBroadcaster")) {
                System.out.println("Class: " + cd.getType());
                for (Method m : cd.getMethods()) {
                    System.out.println("  Method: " + m.getName() + m.getReturnType());
                    if (m.getImplementation() != null) {
                        for (Instruction inst : m.getImplementation().getInstructions()) {
                            System.out.println("    " + inst.getOpcode());
                        }
                    }
                }
            }
        }
    }
}
