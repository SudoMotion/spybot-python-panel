import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.baksmali.Baksmali;
import com.android.tools.smali.baksmali.BaksmaliOptions;
import java.io.File;

public class DisasmBridgeHelper {
    public static void main(String[] args) throws Exception {
        DexFile dexFile = DexFileFactory.loadDexFile("scratch/bridge_helper.jar", Opcodes.getDefault());
        BaksmaliOptions options = new BaksmaliOptions();
        File outDir = new File("scratch/bridge_smali");
        Baksmali.disassembleDexFile(dexFile, outDir, 4, options);
        System.out.println("Disassembled successfully to " + outDir);
    }
}
