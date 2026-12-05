import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.baksmali.Baksmali;
import com.android.tools.smali.baksmali.BaksmaliOptions;
import java.io.File;

public class DisasmMerged {
    public static void main(String[] args) throws Exception {
        DexFile dexFile = DexFileFactory.loadDexFile("scratch/merged_out/classes.dex", Opcodes.getDefault());
        BaksmaliOptions options = new BaksmaliOptions();
        File outDir = new File("scratch/merged_smali");
        Baksmali.disassembleDexFile(dexFile, outDir, 4, options);
        System.out.println("Disassembled successfully to " + outDir);
    }
}
