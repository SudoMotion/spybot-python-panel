
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;

public class DumpMenu {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("original_ref/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().contains("MenuLoader") || cd.getType().equals("Lcom/floatingmenu/FloatingMenu;")) {
                System.out.println("Class: " + cd.getType());
                for (Method m : cd.getMethods()) {
                    System.out.println("  Method: " + m.getName() + m.getReturnType());
                }
            }
        }
    }
}
