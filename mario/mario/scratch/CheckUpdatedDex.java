
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;

public class CheckUpdatedDex {
    public static void main(String[] args) throws Exception {
        DexFile dex = DexFileFactory.loadDexFile("mario_module/classes.dex", Opcodes.getDefault());
        for (ClassDef cd : dex.getClasses()) {
            if (cd.getType().equals("Lcom/floatingmenu/FloatingMenu;")) {
                for (Method m : cd.getMethods()) {
                    if (m.getName().contains("Telegram") || m.getName().contains("forward")) {
                        System.out.println("Method: " + m.getName() + " in " + cd.getType());
                    }
                }
            }
        }
    }
}
