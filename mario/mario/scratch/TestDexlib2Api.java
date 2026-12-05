import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.immutable.instruction.*;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import java.util.Arrays;

public class TestDexlib2Api {
    public static void main(String[] args) {
        // invoke-static {}, Lcom/floatingmenu/FloatingBridgeHelper;->loadConfig()[Ljava/lang/String;
        ImmutableMethodReference methodRef = new ImmutableMethodReference(
            "Lcom/floatingmenu/FloatingBridgeHelper;",
            "loadConfig",
            Arrays.asList(),
            "[Ljava/lang/String;"
        );
        ImmutableInstruction35c inst1 = new ImmutableInstruction35c(
            Opcode.INVOKE_STATIC,
            0, 0, 0, 0, 0, 0,
            methodRef
        );
        // move-result-object v0
        ImmutableInstruction11x inst2 = new ImmutableInstruction11x(
            Opcode.MOVE_RESULT_OBJECT,
            0
        );
        // return-object v0
        ImmutableInstruction11x inst3 = new ImmutableInstruction11x(
            Opcode.RETURN_OBJECT,
            0
        );
        System.out.println("Inst1: " + inst1.getOpcode().name);
        System.out.println("Inst2: " + inst2.getOpcode().name);
        System.out.println("Inst3: " + inst3.getOpcode().name);
    }
}
