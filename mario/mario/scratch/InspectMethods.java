import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;

public class InspectMethods {
    public static void main(String[] args) throws Exception {
        DexFile dexFile = DexFileFactory.loadDexFile("mario_module/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dexFile.getClasses()) {
            if (cd.getType().contains("FloatingMenu")) {
                System.out.println("CLASS: " + cd.getType());
                for (Method m : cd.getMethods()) {
                    System.out.println("  METHOD: " + m.getName() + m.getReturnType());
                }
            }
        }
    }
}
